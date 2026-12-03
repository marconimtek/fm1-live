package com.fm1live.app

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Parla con l'FM-1 (SLOOP) sul collegamento USB-MIDI:
 *  - una richiesta alla volta, come chiede EDITOR_PROTOCOL.md ("One request at a time");
 *  - lo schermo Big Screen: un "ci sono" circa ogni secondo, le righe arrivano da sole;
 *  - lo stato LIVE letto circa 3 volte al secondo (play, mute, sezione).
 */
class Fm1Client(
    private val link: UsbMidiLink,
    private val screen: ScreenView,
    private val onState: (SloopProtocol.LiveState?) -> Unit,
) {
    private val replies = LinkedBlockingQueue<Pair<Int, IntArray>>()
    private val worker = Executors.newSingleThreadScheduledExecutor()
    private val helloTimer = Executors.newSingleThreadScheduledExecutor()
    private val lock = Object()

    @Volatile
    var busy = false              // durante un backup / ripristino: niente lettura dello stato
        private set

    @Volatile
    var screenOn = true

    @Volatile
    var firmware: String = ""
        private set

    private var helloCount = 0

    val linkDeviceId: Int get() = link.device.deviceId

    fun start() {
        link.startReading { m ->
            if (SloopProtocol.isScreenRow(m)) {
                screen.applyRow(m)
            } else {
                val e = SloopProtocol.parseEditor(m)
                if (e != null) replies.offer(e)
            }
        }
        helloTimer.scheduleWithFixedDelay({
            if (screenOn) {
                try {
                    link.send(if (helloCount % 10 == 0) SloopProtocol.SCREEN_HELLO_ALL else SloopProtocol.SCREEN_HELLO)
                    helloCount++
                } catch (_: IOException) {
                }
            }
        }, 0, 900, TimeUnit.MILLISECONDS)
        worker.execute {
            try {
                firmware = SloopProtocol.parseInfoVersion(request(SloopProtocol.CMD_INFO, intArrayOf(), 1500))
            } catch (_: IOException) {
                firmware = ""
            }
        }
        worker.scheduleWithFixedDelay({ poll() }, 300, 300, TimeUnit.MILLISECONDS)
    }

    fun stop() {
        worker.shutdownNow()
        helloTimer.shutdownNow()
        link.close()
    }

    /** Esegue un lavoro sul thread dell'FM-1 (in ordine, mai due insieme). */
    fun run(job: () -> Unit) {
        try {
            worker.execute(job)
        } catch (_: Exception) {
        }
    }

    private fun poll() {
        if (busy) return
        try {
            val a = request(SloopProtocol.CMD_LIVE, intArrayOf(0, 0), 800)
            onState(SloopProtocol.parseLive(a))
        } catch (_: IOException) {
            onState(null)
        }
    }

    /** Invia una richiesta e aspetta la risposta con lo stesso comando. */
    @Throws(IOException::class)
    fun request(cmd: Int, args: IntArray, timeoutMs: Long, match: (IntArray) -> Boolean = { true }): IntArray {
        synchronized(lock) {
            replies.clear()
            link.send(SloopProtocol.request(cmd, *args))
            val deadline = System.currentTimeMillis() + timeoutMs
            while (true) {
                val left = deadline - System.currentTimeMillis()
                if (left <= 0) throw IOException("Nessuna risposta dall'FM-1 (comando $cmd)")
                val r = replies.poll(left, TimeUnit.MILLISECONDS) ?: continue
                if (r.first == cmd && match(r.second)) return r.second
            }
        }
    }

    // ---------------------------------------------------------------- controlli LIVE (comando 77)

    /** Play / Stop (op 1: 0 stop, 1 play). */
    fun setPlaying(play: Boolean) = run { liveOp(1, if (play) 1 else 0) }

    /** Mute / unmute della traccia 0..3: GLO + tasto bianco 1..4 (op 2). */
    fun toggleMute(track: Int) = run { tapKey(SloopProtocol.LAYER_GLO, track) }

    /** Sezione A..D alla prossima battuta (da fermo la carica): SAVE + tasto bianco 1..4 (op 2). */
    fun playSection(section: Int) = run { tapKey(SloopProtocol.LAYER_SAVE, section) }

    private fun tapKey(layer: Int, whiteKey: Int) {
        liveOp(2, layer, whiteKey, 1)
        liveOp(2, layer, whiteKey, 0)
    }

    private fun liveOp(vararg args: Int) {
        try {
            val a = request(SloopProtocol.CMD_LIVE, args, 1000) { it.isNotEmpty() && it[0] == args[0] }
            onState(SloopProtocol.parseLive(a))
        } catch (_: IOException) {
            onState(null)
        }
    }

    // ---------------------------------------------------------------- backup dei brani (comandi 34-36)

    /**
     * Legge dall'FM-1 progetto, sezioni A-D, impostazioni e suoni utente (non i campioni) e li restituisce
     * nel formato "sloop-backup" dell'editor web di SLOOP (lo stesso file si apre anche li').
     */
    @Throws(IOException::class)
    fun captureSong(progress: (Int) -> Unit): JSONObject {
        busy = true
        try {
            val list = request(SloopProtocol.CMD_BK_LIST, intArrayOf(), 5000)
            if (list.size < 2) throw IOException("Risposta non valida")
            if (list[0] != 0) throw IOException("L'FM-1 non puo' fare il backup (codice ${list[0]})")
            val count = list[1]
            data class Item(val id: Int, val len: Int, val crc: Long)
            val items = ArrayList<Item>()
            var p = 2
            for (k in 0 until count) {
                if (p + 11 > list.size) break
                val id = list[p]
                val len = SloopProtocol.readU35(list, p + 1).toInt()
                val crc = SloopProtocol.readU35(list, p + 6)
                p += 11
                if (!SloopProtocol.isSample(id)) items.add(Item(id, len, crc))
            }
            val total = maxOf(1, items.sumOf { it.len })
            var done = 0
            val objects = JSONArray()
            for (it in items) {
                val data = ByteArray(it.len)
                var off = 0
                while (off < it.len) {
                    val n = minOf(256, it.len - off)
                    val args = intArrayOf(it.id) + SloopProtocol.u35(off.toLong()) + intArrayOf(n and 127, n shr 7)
                    var r: IntArray? = null
                    for (attempt in 0 until 3) {
                        try {
                            r = request(SloopProtocol.CMD_BK_GET, args, 1500) { a -> a.isNotEmpty() && a[0] == it.id }
                            break
                        } catch (e: IOException) {
                            if (attempt == 2) throw e
                        }
                    }
                    val g = r!!
                    if (g.size < 9 || g[1] != 0) throw IOException("Lettura fallita (oggetto ${it.id}, codice ${g.getOrNull(1)})")
                    val chunk = SloopProtocol.unpack7(g, 9, n)
                    if (chunk.size != n) throw IOException("Lettura incompleta (oggetto ${it.id})")
                    System.arraycopy(chunk, 0, data, off, n)
                    off += n
                    done += n
                    progress(done * 100 / total)
                }
                if (SloopProtocol.crc32(data) != it.crc) throw IOException("Controllo CRC fallito (oggetto ${it.id})")
                objects.put(JSONObject().apply {
                    put("id", it.id)
                    put("len", it.len)
                    put("crc", it.crc)
                    put("data", Base64.encodeToString(data, Base64.NO_WRAP))
                })
            }
            val date = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date())
            return JSONObject().apply {
                put("format", "sloop-backup")
                put("version", 1)
                put("firmware", firmware)
                put("date", date)
                put("objects", objects)
            }
        } finally {
            busy = false
        }
    }

    /** Riscrive sull'FM-1 un brano salvato. Ferma prima la musica (l'FM-1 scrive la flash solo da fermo). */
    @Throws(IOException::class)
    fun restoreSong(file: JSONObject, progress: (Int) -> Unit) {
        if (file.optString("format") != "sloop-backup") throw IOException("Non e' un backup SLOOP")
        val objs = HashMap<Int, ByteArray>()
        val arr = file.getJSONArray("objects")
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.getInt("id")
            if (SloopProtocol.isSample(id)) continue
            val d = Base64.decode(o.optString("data", ""), Base64.DEFAULT)
            if (d.size != o.getInt("len") || SloopProtocol.crc32(d) != (o.getLong("crc") and 0xffffffffL))
                throw IOException("File danneggiato (oggetto $id)")
            objs[id] = d
        }
        if (!objs.containsKey(0) || !objs.containsKey(1)) throw IOException("Backup incompleto")
        // Come l'editor web: un backup senza l'oggetto 10 aveva le impostazioni MIDI di fabbrica.
        if (!objs.containsKey(10) && firmwareAtLeast(file.optString("firmware"), 2, 5, 1)) {
            val d = ByteArray(40)
            d[32] = 1; d[33] = 2; d[34] = 3; d[35] = 10; d[36] = 2
            objs[10] = d
        }
        busy = true
        try {
            // ferma la musica e aspetta che sia ferma
            request(SloopProtocol.CMD_LIVE, intArrayOf(1, 0), 1000) { it.isNotEmpty() && it[0] == 1 }
            for (k in 0 until 20) {
                val s = SloopProtocol.parseLive(request(SloopProtocol.CMD_LIVE, intArrayOf(0, 0), 800))
                if (s == null || !s.playing) break
                Thread.sleep(150)
            }
            val total = maxOf(1, objs.values.sumOf { it.size })
            var done = 0
            for (id in SloopProtocol.RESTORE_ORDER) {
                val d = objs[id] ?: continue
                val matchId: (IntArray) -> Boolean = { a -> a.size >= 3 && a[1] == id }
                var r = request(SloopProtocol.CMD_BK_PUT, intArrayOf(0, id) + SloopProtocol.u35(d.size.toLong()) +
                        SloopProtocol.u35(SloopProtocol.crc32(d)), 3000) { a -> matchId(a) && a[0] == 0 }
                if ((r[2] == 1 || r[2] == 5) && id in SloopProtocol.OPTIONAL_OBJECTS) continue
                if (r[2] != 0) throw IOException("Scrittura rifiutata (oggetto $id, codice ${r[2]})")
                var off = 0
                while (off < d.size) {
                    val n = minOf(256, d.size - off)
                    val args = intArrayOf(1, id) + SloopProtocol.u35(off.toLong()) +
                            SloopProtocol.pack7(d.copyOfRange(off, off + n))
                    r = request(SloopProtocol.CMD_BK_PUT, args, 3000) { a -> matchId(a) && a[0] == 1 }
                    if (r[2] != 0) throw IOException("Scrittura fallita (oggetto $id, codice ${r[2]})")
                    off += n
                    done += n
                    progress(done * 100 / total)
                }
                r = request(SloopProtocol.CMD_BK_PUT, intArrayOf(2, id), 6000) { a -> matchId(a) && a[0] == 2 }
                if (r[2] == 3) throw IOException("Ferma la musica e riprova")
                if (r[2] != 0) throw IOException("Conferma rifiutata (oggetto $id, codice ${r[2]})")
            }
        } finally {
            busy = false
        }
    }

    /** Riavvia l'FM-1 nel bootloader (per il backup completo da 1 MB). */
    @Throws(IOException::class)
    fun enterBootloader() {
        busy = true
        screenOn = false
        link.send(SloopProtocol.ENTER_BOOTLOADER)
    }

    private fun firmwareAtLeast(v: String, a: Int, b: Int, c: Int): Boolean {
        val m = Regex("(\\d+)\\.(\\d+)(?:\\.(\\d+))?").find(v) ?: return false
        val have = intArrayOf(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].ifEmpty { "0" }.toInt())
        val want = intArrayOf(a, b, c)
        for (i in 0 until 3) if (have[i] != want[i]) return have[i] > want[i]
        return true
    }
}
