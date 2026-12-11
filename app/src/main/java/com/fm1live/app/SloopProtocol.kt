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
    const val CMD_SET = 3
    const val CMD_DUMP = 4
    const val CMD_DESC = 5
    const val CMD_TRACK = 27
    const val CMD_BK_LIST = 34
    const val CMD_BK_GET = 35
    const val CMD_BK_PUT = 36
    const val CMD_LIVE = 77          // SLOOP 2.7 e successivi (protocollo v12, editor_live.c)

    // ---- LIVE: livelli dei tasti (firmware seq.c: enum LY_*)
    const val LAYER_GLO = 6          // GLO + tasto bianco 1..4 = mute tracce 1..4
    const val LAYER_SAVE = 7         // SAVE + tasto bianco 1..4 = sezione A..D alla prossima battuta
    const val CMD_TRACK_MIX = 28     // volume e mute di una traccia (protocollo v3)

    // Tasti bianchi (da 0) dei livelli, come LIVE in web/editor.html di SLOOP:
    // GLO: 0..3 mute, 4..7 solo, 8 fill finche' premuto, 9 fill alla prossima battuta, 15 tap tempo
    // SAVE: 0..3 sezioni A..D, 12 loop / song
    const val KEY_SOLO = 4
    const val KEY_FILL = 8
    const val KEY_FILL_BAR = 9
    const val KEY_TAP = 15
    const val KEY_SONG = 12

    /** I 27 effetti "punch-in" (LIVE op 3), nell'ordine di SLOOP (web/editor.html, LIVE.FX_NAMES). */
    val FX_NAMES = listOf(
        "LOOP 4", "LOOP 8", "LOOP 16", "LOOP 32", "STUTTER", "REVERSE", "STOP", "HALF", "LOW", "HIGH", "PHONE", "CRUSH",
        "ALIAS", "GATE", "ECHO", "WOBBLE", "KILL LOW", "KILL MID", "KILL HIGH", "REWIND", "OCT UP", "FLANGER", "AUTO-PAN", "FREEZE",
        "LOOP 8T", "MONO", "FADE OUT"
    )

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
        val solos: Int = 0,      // bit per traccia
        val fillNow: Boolean = false,
        val fillNext: Boolean = false,
        val recArmed: Boolean = false,
        val canUndo: Boolean = false,
        val canRedo: Boolean = false,
        val fx: Int = -1,        // effetto punch-in attivo, -1 nessuno
        val master: Int = 0,     // 0 = manopola MASTER, altrimenti livello dalla app + 1
        val throws: Int = 0,     // bit 1 riverbero, bit 2 eco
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
            solos = a[10],
            fillNow = (a[1] and 16) != 0,
            fillNext = (a[1] and 32) != 0,
            recArmed = (a[2] and 1) != 0,
            canUndo = (a[2] and 2) != 0,
            canRedo = (a[2] and 4) != 0,
            fx = a[13] - 1,
            master = if (a.size > 32) a[32] else 0,
            throws = if (a.size > 33) a[33] else 0,
        )
    }

    /** Un valore v14: 2 byte, il basso prima, valore + 8192. */
    fun v14(a: IntArray, at: Int): Int = (a[at] or (a[at + 1] shl 7)) - 8192

    /** INFO: P_COUNT, G_COUNT, P_E0 (dopo la stringa di versione e NENGINES). */
    fun parseInfoCounts(a: IntArray): IntArray? {
        var i = 0
        while (i < a.size && a[i] != 0) i++
        i++                                     // lo 0 finale della stringa
        if (i + 5 > a.size) return null
        val pCount = a[i + 1]
        val gCount = a[i + 2]
        val pE0 = a[i + 4]
        if (pCount <= 0 || gCount <= 0 || pE0 >= pCount) return null
        return intArrayOf(pCount, gCount, pE0)
    }

    /** DESC di un parametro: fmt 8 = scelta da un elenco di nomi. */
    class Desc(val fmt: Int, val min: Int, val max: Int, val def: Int, val label: String, val unit: String, val names: List<String>) {
        val isEnum get() = fmt == 8 && names.isNotEmpty()
    }

    fun parseDesc(a: IntArray): Desc? {
        if (a.size < 9) return null
        val fmt = a[2]
        val min = v14(a, 3)
        val max = v14(a, 5)
        val def = v14(a, 7)
        var i = 9
        fun str(): String {
            val sb = StringBuilder()
            while (i < a.size && a[i] != 0) { sb.append(a[i].toChar()); i++ }
            i++
            return sb.toString().trim()
        }
        val label = str()
        val unit = if (i <= a.size) str() else ""
        val names = ArrayList<String>()
        if (fmt == 8) while (i < a.size) names.add(str())
        return Desc(fmt, min, max, def, label, unit, names)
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
