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

    // da INFO: quanti parametri per traccia, quanti globali, e dove iniziano quelli del motore (0 = non letti)
    @Volatile
    var pCount = 0
        private set
    @Volatile
    var gCount = 0
        private set
    @Volatile
    var pE0 = 0
        private set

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
                val info = request(SloopProtocol.CMD_INFO, intArrayOf(), 1500)
                firmware = SloopProtocol.parseInfoVersion(info)
                SloopProtocol.parseInfoCounts(info)?.let { pCount = it[0]; gCount = it[1]; pE0 = it[2] }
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

    /** Con lo schermo grande (pulsanti live nascosti) lo stato si legge meno spesso: l'FM-1 manda lo schermo piu' veloce. */
    @Volatile
    var quiet = false
    private var pollTick = 0

    private fun poll() {
        if (busy) return
        if (quiet && pollTick++ % 4 != 0) return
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

    /** Un tasto di un livello premuto (down) o lasciato (op 2): per fill tenuto e simili. */
    fun layerKey(layer: Int, whiteKey: Int, down: Boolean) = run { liveOp(2, layer, whiteKey, if (down) 1 else 0) }

    /** Un tasto di un livello premuto e lasciato subito (solo, fill alla battuta, tap tempo, loop/song). */
    fun layerTap(layer: Int, whiteKey: Int) = run { tapKey(layer, whiteKey) }

    /** Effetto punch-in 0..26 acceso / spento (op 3). */
    fun punchFx(fx: Int, on: Boolean) = run { liveOp(3, fx, if (on) 1 else 0) }

    /** REC, come il tasto REC (op 4). */
    fun rec() = run { liveOp(4) }

    /** Annulla (false) / ripeti (true) (op 5). */
    fun undoRedo(redo: Boolean) = run { liveOp(5, if (redo) 1 else 0) }

    /** Lancio di riverbero (bit 1) ed eco (bit 2); 0 = lascia (op 10). */
    fun throwFx(bits: Int) = run { liveOp(10, bits) }

    /** Volume generale 0..126, oppure 127 = torna alla manopola MASTER (op 11). */
    fun master(level: Int) = run { liveOp(11, level) }

    /** Volume (0..127) e mute di una traccia 0..3 (comando 28 TRACK_MIX). */
    fun trackLevel(track: Int, level: Int, mute: Boolean) = run {
        val v = level + 8192
        try {
            request(SloopProtocol.CMD_TRACK_MIX, intArrayOf(track, v and 0x7f, (v shr 7) and 0x7f, if (mute) 1 else 0), 800) {
                it.isNotEmpty() && it[0] == track
            }
        } catch (_: IOException) {
        }
    }

    /** Legge i volumi delle 4 tracce (0..127); -1 se non risponde. */
    fun readLevels(done: (IntArray) -> Unit) = run {
        val out = IntArray(4) { -1 }
        for (t in 0 until 4) {
            try {
                val a = request(SloopProtocol.CMD_TRACK_MIX, intArrayOf(t), 800) { it.isNotEmpty() && it[0] == t }
                if (a.size >= 3) out[t] = (a[1] or (a[2] shl 7)) - 8192
            } catch (_: IOException) {
            }
        }
        done(out)
    }

    // ---------------------------------------------------------------- suoni: parametri (comandi 3, 4, 5, 27)
    // Da usare dentro run { }: aspettano la risposta.

    /** Seleziona la traccia 0..3 sull'FM-1 (comando 27 TRACK), come scegliere la traccia sull'FM-1. */
    @Throws(IOException::class)
    fun selectTrackNow(track: Int) {
        request(SloopProtocol.CMD_TRACK, intArrayOf(track), 800)
    }

    /** Tutti i valori: prima i parametri della traccia scelta, poi i globali (comando 4 DUMP). */
    @Throws(IOException::class)
    fun dumpNow(): Pair<IntArray, IntArray>? {
        if (pCount == 0) return null
        val a = request(SloopProtocol.CMD_DUMP, intArrayOf(), 1000)
        if (a.size < 2 + 2 * (pCount + gCount)) return null
        val p = IntArray(pCount) { SloopProtocol.v14(a, 2 + 2 * it) }
        val g = IntArray(gCount) { SloopProtocol.v14(a, 2 + 2 * (pCount + it)) }
        return Pair(p, g)
    }

    /** Nome, limiti e scelte di un parametro (comando 5 DESC); scope 0 traccia, 1 globale. */
    @Throws(IOException::class)
    fun descNow(scope: Int, id: Int): SloopProtocol.Desc? =
        SloopProtocol.parseDesc(request(SloopProtocol.CMD_DESC, intArrayOf(scope, id), 800) {
            it.size >= 2 && it[0] == scope && it[1] == id
        })

    /** Cambia un parametro (comando 3 SET); restituisce il valore che l'FM-1 ha tenuto. */
    fun setParam(scope: Int, id: Int, value: Int) = run {
        val v = value + 8192
        try {
            request(SloopProtocol.CMD_SET, intArrayOf(scope, id, v and 0x7f, (v shr 7) and 0x7f), 800) {
                it.size >= 2 && it[0] == scope && it[1] == id
            }
        } catch (_: IOException) {
        }
    }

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
