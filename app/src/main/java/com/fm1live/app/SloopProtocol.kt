package com.fm1live.app

import java.io.ByteArrayOutputStream
import java.util.zip.CRC32

/**
 * I messaggi SysEx dell'FM-1, presi dalle fonti (nessun comando inventato):
 *  - editor SLOOP:  F0 7D 46 4C <cmd> <arg...> F7   (sloop-fm1/web/EDITOR_PROTOCOL.md, firmware/src/editor.c)
 *  - schermo Big Screen v1: F0 7D 46 53 ...          (fm1-mirror-spyglass-android, Codec.java)
 */
object SloopProtocol {
    // ---- comandi dell'editor SLOOP
    const val CMD_INFO = 1
    const val CMD_BK_LIST = 34
    const val CMD_BK_GET = 35
    const val CMD_BK_PUT = 36
    const val CMD_LIVE = 77          // SLOOP 2.7 e successivi (protocollo v12, editor_live.c)

    // ---- LIVE: livelli dei tasti (firmware seq.c: enum LY_*)
    const val LAYER_GLO = 6          // GLO + tasto bianco 1..4 = mute tracce 1..4
    const val LAYER_SAVE = 7         // SAVE + tasto bianco 1..4 = sezione A..D alla prossima battuta

    /** Ordine di scrittura degli oggetti in un ripristino (come l'editor web: banchi, sezioni, progetto, impostazioni). */
    val RESTORE_ORDER = intArrayOf(6, 7, 8, 9, 10, 11, 2, 3, 4, 5, 0, 1)

    /** Oggetti che un firmware piu' vecchio puo' non conoscere: se li rifiuta si saltano (come l'editor web). */
    val OPTIONAL_OBJECTS = setOf(8, 9, 10, 11)

    /** Campioni utente (32..35): 80 KB ciascuno, troppo lenti per il palco: non vengono salvati nella scaletta. */
    fun isSample(id: Int) = id in 32..35

    fun request(cmd: Int, vararg args: Int): ByteArray {
        val out = ByteArray(6 + args.size)
        out[0] = 0xf0.toByte(); out[1] = 0x7d; out[2] = 0x46; out[3] = 0x4c
        out[4] = cmd.toByte()
        for (i in args.indices) out[5 + i] = (args[i] and 0x7f).toByte()
        out[out.size - 1] = 0xf7.toByte()
        return out
    }

    /** Un messaggio dell'editor: restituisce (cmd, argomenti) oppure null. */
    fun parseEditor(m: ByteArray): Pair<Int, IntArray>? {
        if (m.size < 6 || m[1].toInt() != 0x7d || m[2].toInt() != 0x46 || m[3].toInt() != 0x4c) return null
        val args = IntArray(m.size - 6) { m[5 + it].toInt() and 0x7f }
        return Pair(m[4].toInt() and 0x7f, args)
    }

    // ---- codifiche
    fun u35(v: Long): IntArray = IntArray(5) { ((v shr (7 * it)) and 0x7f).toInt() }

    fun readU35(a: IntArray, at: Int): Long {
        var v = 0L
        for (k in 0 until 5) v = v or ((a[at + k].toLong() and 0x7f) shl (7 * k))
        return v and 0xffffffffL
    }

    /** pack7: un byte con i bit alti, poi fino a 7 byte. */
    fun pack7(p: ByteArray): IntArray {
        val out = ArrayList<Int>()
        var i = 0
        while (i < p.size) {
            val k = minOf(7, p.size - i)
            var m = 0
            for (j in 0 until k) m = m or (((p[i + j].toInt() and 0xff) shr 7) shl j)
            out.add(m)
            for (j in 0 until k) out.add(p[i + j].toInt() and 0x7f)
            i += k
        }
        return out.toIntArray()
    }

    fun unpack7(a: IntArray, from: Int, max: Int): ByteArray {
        val out = ByteArrayOutputStream()
        var i = from
        while (i < a.size && out.size() < max) {
            val m = a[i++]
            var j = 0
            while (j < 7 && i < a.size && out.size() < max) {
                out.write(a[i++] or (((m shr j) and 1) shl 7))
                j++
            }
        }
        return out.toByteArray()
    }

    fun crc32(d: ByteArray): Long = CRC32().also { it.update(d) }.value

    // ---- stato LIVE (risposta al comando 77)
    class LiveState(
        val playing: Boolean,
        val songMode: Boolean,
        val bpm: Int,
        val section: Int,        // -1 nessuna, 0..3 = A..D
        val asked: Int,          // sezione richiesta per la prossima battuta, -1 nessuna
        val mutes: Int,          // bit per traccia
        val stored: Int,         // sezioni salvate, bit per sezione
    )

    fun parseLive(a: IntArray): LiveState? {
        if (a.size < 20) return null
        val bpm = (a[3] or (a[4] shl 7)) - 8192
        return LiveState(
            playing = (a[1] and 1) != 0,
            songMode = (a[1] and 4) != 0,
            bpm = bpm,
            section = a[5] - 1,
            asked = a[6] - 1,
            mutes = a[9],
            stored = a[19],
        )
    }

    /** INFO: la stringa di versione, per esempio "FELUCCA SLOOP 2.8.5". */
    fun parseInfoVersion(a: IntArray): String {
        val sb = StringBuilder()
        for (v in a) {
            if (v == 0) break
            if (v in 32..126) sb.append(v.toChar())
        }
        return sb.toString().trim()
    }

    // ---- schermo Big Screen v1
    val SCREEN_HELLO = byteArrayOf(0xf0.toByte(), 0x7d, 0x46, 0x53, 0, 0xf7.toByte())
    val SCREEN_HELLO_ALL = byteArrayOf(0xf0.toByte(), 0x7d, 0x46, 0x53, 1, 0xf7.toByte())

    fun isScreenRow(m: ByteArray) = m.size >= 10 && m[1].toInt() == 0x7d && m[2].toInt() == 0x46 &&
            m[3].toInt() == 0x53 && m[4].toInt() == 1

    // ---- passaggio al bootloader (fm1-backup-restore, Fm1BootloaderMidi.kt)
    val ENTER_BOOTLOADER = byteArrayOf(0xf0.toByte(), 0x22, 0x24, 0x35, 0x7d, 0xf7.toByte())
}
