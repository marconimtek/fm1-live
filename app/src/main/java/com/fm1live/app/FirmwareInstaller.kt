package com.fm1live.app

import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import java.io.IOException
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Installa un pacchetto firmware SLOOP (.fwsc) sull'FM-1 via USB-MIDI.
 * E' lo stesso aggiornamento dell'installer di SLOOP (tools/fm1_install.py e web/fm1ota.js di
 * isod89/sloop-fm1, GPL-3.0), passo per passo:
 *  1. il firmware che gira legge parti del pacchetto e avvia il "loader" di aggiornamento;
 *  2. il loader (si presenta come "ota-FM-1_9xx") legge tutto il pacchetto e lo scrive;
 *  3. l'FM-1 si riavvia e si controlla che riporti l'identita' del pacchetto.
 * In tutti i passi e' l'FM-1 a chiedere i blocchi (richieste SysEx) e l'app risponde.
 * Se l'FM-1 e' gia' nel loader di SLOOP (installazione interrotta), si riprende dalla scrittura.
 */
class FirmwareInstaller(
    private val um: UsbManager,
    /** Chiede il permesso USB se serve (bloccante, dal thread di lavoro). */
    private val permit: (UsbDevice) -> Boolean,
    private val say: (String) -> Unit,
) {
    class Package(val product: String, val image: ByteArray)

    class Identity(val text: String, val model: String, val version: Int) {
        val loader get() = model.lowercase().startsWith("ota-")
    }

    private class Link(val usb: UsbMidiLink) {
        val q = LinkedBlockingQueue<ByteArray>()

        init {
            usb.startReading { q.add(it) }
        }

        fun read(ms: Long): ByteArray? = q.poll(maxOf(ms, 0), TimeUnit.MILLISECONDS)
        fun send(m: ByteArray): Boolean = try {
            usb.send(m); true
        } catch (_: IOException) {
            false
        }
        fun close() = usb.close()
    }

    private class Found(val link: Link, val id: Identity)

    /** Installa; restituisce l'identita' che l'FM-1 riporta alla fine. */
    fun install(pkg: Package): String {
        say("Cerco l'FM-1…")
        val dev = waitFor({ true }, 8000) ?: throw IOException("FM-1 non trovato. Controlla cavo e accensione.")
        if (modelOf(dev.id.text) != modelOf(pkg.product)) {
            dev.link.close()
            throw IOException("Questo apparecchio è ${dev.id.text}, il firmware è per ${pkg.product}.")
        }
        if (dev.id.loader && !OUR_LOADER.matches(dev.id.text)) {
            dev.link.close()
            throw IOException("L'FM-1 è fermo nell'aggiornamento di un altro firmware (${dev.id.text}). Finiscilo con l'aggiornatore M-VAVE (M-UPGRADE), poi riprova.")
        }
        val ota = if (dev.id.loader) dev else check(dev, pkg.image)
        write(ota, pkg.image)
        say("Riavvio dell'FM-1…")
        Thread.sleep(3000)
        val back = waitFor({ !it.loader }, 60000)
            ?: throw IOException("L'FM-1 non è tornato: spegnilo e riaccendilo.")
        back.link.close()
        if (back.id.text != pkg.product)
            throw IOException("Scritto, ma l'FM-1 riporta ${back.id.text} invece di ${pkg.product}.")
        return back.id.text
    }

    /** Passo 1: il firmware che gira controlla il pacchetto e avvia il loader. */
    private fun check(dev: Found, image: ByteArray): Found {
        say("Avvio dell'aggiornamento su ${dev.id.text}…")
        dev.link.send(UPGRADE)
        Thread.sleep(2000)
        val r = serve(dev.link, image, FINISH_CHECK, 8000) { n, _ -> say("Controllo del firmware ($n)…") }
        dev.link.close()
        if (!r.finished) throw IOException(
            (if (r.lost) "L'FM-1 si è scollegato" else "L'FM-1 ha smesso di rispondere") +
                " dopo ${r.served} richieste. Non è stato scritto niente: riprova."
        )
        say("Passaggio alla modalità aggiornamento…")
        Thread.sleep(3000)
        return waitFor({ it.loader }, 60000) ?: throw IOException(
            "Il loader di aggiornamento non è comparso. Stacca e riattacca il cavo e premi di nuovo Installa: l'FM-1 resta in attesa finché non hai finito."
        )
    }

    /** Passo 2: il loader legge e scrive tutto il pacchetto. */
    private fun write(ota: Found, image: ByteArray) {
        say("Scrittura del firmware… 0%")
        ota.link.send(UPGRADE)
        Thread.sleep(2000)
        val r = serve(ota.link, image, FINISH_WRITE, 180000) { _, end ->
            say("Scrittura del firmware… ${minOf(99L, end * 100L / image.size)}%\nNon staccare il cavo.")
        }
        ota.link.close()
        if (!r.finished) throw IOException(
            (if (r.lost) "Il collegamento si è interrotto" else "Il loader ha smesso di rispondere") +
                " durante la scrittura. Stacca e riattacca il cavo e premi di nuovo Installa per finire."
        )
        say("Scrittura del firmware… 100%")
    }

    private class Served(val served: Int, val finished: Boolean, val lost: Boolean)

    /** Risponde alle richieste di lettura finche' l'FM-1 chiede [finish]. */
    private fun serve(link: Link, image: ByteArray, finish: Long, idleMs: Long, progress: (Int, Long) -> Unit): Served {
        var served = 0
        var last = System.currentTimeMillis()
        while (true) {
            val pkt = link.read(1000)
            if (pkt == null) {
                if (!link.usb.isPresent(um)) return Served(served, false, true)
                if (System.currentTimeMillis() - last > idleMs) return Served(served, false, false)
                continue
            }
            val r = parseRequest(pkt) ?: continue
            last = System.currentTimeMillis()
            if (r.addr == FINISH_CHECK || r.addr == FINISH_WRITE) {
                link.send(response(r.addr, "success\u0000".toByteArray(Charsets.ISO_8859_1), 0))
                if (r.addr == finish) return Served(served, true, false)
                continue
            }
            if (r.len > MAXDATA || r.addr + r.len > image.size)
                throw IOException("L'FM-1 ha chiesto dati fuori dal pacchetto: installazione fermata.")
            Thread.sleep(10)
            val a = r.addr.toInt()
            if (!link.send(response(r.addr, image.copyOfRange(a, a + r.len), r.fl))) return Served(served, false, true)
            served++
            progress(served, r.addr + r.len)
        }
    }

    /** Il primo FM-1 che risponde all'handshake con un'identita' che va bene. */
    private fun waitFor(want: (Identity) -> Boolean, ms: Long): Found? {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end) {
            for (d in UsbMidiLink.findDevices(um)) {
                if (!permit(d)) continue
                val usb = UsbMidiLink.open(um, d) ?: continue
                Thread.sleep(300)
                val link = Link(usb)
                val id = handshake(link)
                if (id != null && want(id)) return Found(link, id)
                link.close()
            }
            Thread.sleep(1000)
        }
        return null
    }

    private fun handshake(link: Link): Identity? {
        link.q.clear()
        repeat(2) {
            if (!link.send(HS_QUERY)) return null
            val end = System.currentTimeMillis() + 1000
            while (true) {
                val left = end - System.currentTimeMillis()
                if (left <= 0) break
                val p = link.read(left) ?: break
                parseIdentity(p)?.let { return it }
            }
        }
        return null
    }

    companion object {
        val HS_QUERY = bytes(0xF0, 0x00, 0x32, 0x45, 0x00, 0x00, 0x00, 0x40, 0x7F, 0xF7)
        val UPGRADE = bytes(0xF0, 0x22, 0x24, 0x35, 0x7F, 0xF7)
        const val FINISH_CHECK = 0xE0000000L
        const val FINISH_WRITE = 0xF0000000L
        const val MAXDATA = 512
        private const val BLOCKS = 20
        private const val BLK = 0x30
        private const val KEEP = 0x2F
        private val LOADER_MARK = "FELUCCA-LOADER-1".toByteArray(Charsets.ISO_8859_1)
        private val OUR_LOADER = Regex("ota-FM-1_9\\d\\d", RegexOption.IGNORE_CASE)
        private val PRODUCT = Regex("[^_]+_\\d+")

        private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

        fun modelOf(text: String) = text.split("_")[0].removePrefix("ota-")

        /** Controlla il file .fwsc: identita', loader SLOOP/Felucca, CRC di ogni parte. */
        fun loadPackage(raw: ByteArray): Package {
            if (raw.size < BLOCKS * BLK) throw IOException("Non è un firmware FM-1 (file troppo corto).")
            val sb = StringBuilder()
            for (i in 0 until BLOCKS) {
                val m = raw[i * BLK + KEEP].toInt() and 0xff
                if (m != 0x7D) sb.append(((m - i - 1) and 0xff).toChar())
            }
            val product = sb.toString()
            if (!PRODUCT.matches(product)) throw IOException("Non è un firmware FM-1.")
            if (indexOf(raw, LOADER_MARK) < 0) throw IOException("Questo file non è un pacchetto SLOOP: l'app installa solo firmware SLOOP.")
            val img = java.io.ByteArrayOutputStream()
            for (i in 0 until BLOCKS) img.write(raw, i * BLK, KEEP)
            img.write(raw, BLOCKS * BLK, raw.size - BLOCKS * BLK)
            val image = img.toByteArray()
            damage(image)?.let { throw IOException("Il file del firmware è danneggiato ($it). Non è stato scritto niente.") }
            return Package(product, image)
        }

        private fun indexOf(h: ByteArray, n: ByteArray): Int {
            outer@ for (i in 0..h.size - n.size) {
                for (j in n.indices) if (h[i + j] != n[j]) continue@outer
                return i
            }
            return -1
        }

        fun crc16(d: ByteArray, from: Int = 0, to: Int = d.size): Int {
            var crc = 0
            for (k in from until to) {
                crc = crc xor ((d[k].toInt() and 0xff) shl 8)
                repeat(8) { crc = if (crc and 0x8000 != 0) ((crc shl 1) xor 0x1021) and 0xffff else (crc shl 1) and 0xffff }
            }
            return crc
        }

        /** Cifratura JieLi ENC (e' l'inversa di se stessa). */
        private fun dec(b: ByteArray): ByteArray {
            val out = b.copyOf()
            var key = 0xffff
            for (i in out.indices) {
                out[i] = (out[i].toInt() xor (key and 0xff)).toByte()
                key = ((key shl 1) xor (if (key and 0x8000 != 0) 0x1021 else 0)) and 0xffff
            }
            return out
        }

        private fun le(b: ByteArray, off: Int, n: Int): Long {
            var v = 0L
            for (i in 0 until n) v = v or ((b[off + i].toLong() and 0xff) shl (8 * i))
            return v
        }

        /** Cosa c'e' di rotto nell'immagine, oppure null (come package_damage di fm1_install.py). */
        fun damage(image: ByteArray): String? {
            if (image.size < 0x40) return "troppo corto"
            val hdr = dec(image.copyOfRange(0, 0x40))
            if (crc16(hdr, 2, 0x40).toLong() != le(hdr, 0, 2)) return "intestazione"
            val count = le(hdr, 8, 2).toInt()
            if (count !in 1..8 || image.size < 0x40 + 0x50 * count) return "elenco file"
            val lst = image.copyOfRange(0x40, 0x40 + 0x50 * count)
            if (crc16(lst).toLong() != le(hdr, 2, 2)) return "elenco file"
            for (i in 0 until count) {
                val e = dec(lst.copyOfRange(i * 0x50, (i + 1) * 0x50))
                val dcrc = le(e, 4, 2)
                val off = le(e, 8, 4)
                val size = le(e, 12, 4)
                if (off + size > image.size) return "parte $i incompleta"
                if (crc16(image, off.toInt(), (off + size).toInt()).toLong() != dcrc) return "parte $i"
            }
            return null
        }

        // ------------------------------------------------------------ formato sul cavo

        fun pack7(data: ByteArray): ByteArray {
            val out = java.io.ByteArrayOutputStream()
            var acc = 0L
            var nb = 0
            for (x in data) {
                acc = acc or ((x.toLong() and 0xff) shl nb)
                nb += 8
                while (nb >= 7) {
                    out.write((acc and 0x7f).toInt()); acc = acc ushr 7; nb -= 7
                }
            }
            if (nb > 0) out.write((acc and 0x7f).toInt())
            return out.toByteArray()
        }

        fun unpack7(s: ByteArray, from: Int, to: Int): ByteArray {
            val out = java.io.ByteArrayOutputStream()
            var acc = 0L
            var nb = 0
            for (k in from until to) {
                acc = acc or ((s[k].toLong() and 0x7f) shl nb)
                nb += 7
                while (nb >= 8) {
                    out.write((acc and 0xff).toInt()); acc = acc ushr 8; nb -= 8
                }
            }
            return out.toByteArray()
        }

        fun response(addr: Long, data: ByteArray, fl: Int): ByteArray {
            val n = data.size
            val body = java.io.ByteArrayOutputStream()
            body.write(0x00); body.write(0x59); body.write(0x30)
            body.write((n + 8) and 0xff); body.write(((n + 8) shr 8) and 0xff); body.write(0); body.write(fl)
            for (i in 0 until 4) body.write(((addr shr (8 * i)) and 0xff).toInt())
            body.write(n and 0xff); body.write((n shr 8) and 0xff); body.write(0)
            body.write(data)
            val b = body.toByteArray()
            var sum = 0
            for (i in 6 until b.size) sum += b[i].toInt() and 0xff
            val full = b + byteArrayOf((sum.inv() and 0xff).toByte())
            return byteArrayOf(0xF0.toByte()) + pack7(full) + byteArrayOf(0xF7.toByte())
        }

        class Request(val fl: Int, val addr: Long, val len: Int)

        fun parseRequest(p: ByteArray): Request? {
            if (p.size < 2 || p[0] != 0xF0.toByte() || p[p.size - 1] != 0xF7.toByte()) return null
            val u = unpack7(p, 1, p.size - 1)
            if (u.size != 15 || u[0].toInt() != 0x00 || u[1].toInt() != 0x59 || u[2].toInt() != 0x30) return null
            var sum = 0
            for (i in 6 until 14) sum += u[i].toInt() and 0xff
            if ((sum.inv() and 0xff) != (u[14].toInt() and 0xff)) return null
            return Request(u[6].toInt() and 0xff, le(u, 7, 4), le(u, 11, 3).toInt())
        }

        fun parseIdentity(p: ByteArray): Identity? {
            if (p.size < 2 || p[0] != 0xF0.toByte() || p[p.size - 1] != 0xF7.toByte()) return null
            val d = unpack7(p, 1, p.size - 1)
            if (d.size != 34 || d[0].toInt() != 0x00 || d[1].toInt() != 0x59 || d[2].toInt() != 0x11) return null
            val txt = String(d, 6, 27, Charsets.ISO_8859_1).trimEnd('\u0000')
            val m = Regex("([^_]+)_(\\d+)").matchEntire(txt) ?: return null
            return Identity(txt, m.groupValues[1], m.groupValues[2].toInt())
        }
    }
}
