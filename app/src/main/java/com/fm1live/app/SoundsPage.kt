package com.fm1live.app

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import java.io.IOException

/**
 * Pagina 4 "Suoni": tutti i comandi del suono che SLOOP lascia cambiare dal telefono, divisi per gruppi
 * (suono del motore, filtro, inviluppo, LFO, effetti, arpeggiatore...), per ogni traccia, piu' il master.
 * Nomi, limiti e scelte li dice l'FM-1 stesso (DESC, comando 5); i valori arrivano con DUMP (comando 4)
 * e si cambiano con SET (comando 3), come fa l'editor web di SLOOP. Nessun comando inventato.
 * I numeri dei parametri sono quelli di firmware/src/core.h di SLOOP (enum P_* e G_*).
 */
class SoundsPage(
    private val ctx: Context,
    private val box: LinearLayout,
    private val client: () -> Fm1Client?,
) {
    private val amber = Color.rgb(255, 176, 0)
    private val gray = Color.rgb(38, 38, 38)
    private val dim = Color.rgb(140, 140, 140)
    private val dp = ctx.resources.displayMetrics.density

    private var track = 0                    // 0..3 tracce, 4 = generale
    private val tabs = ArrayList<Button>()
    private lateinit var list: LinearLayout
    private lateinit var note: TextView
    private val rows = HashMap<Long, Row>()  // (scope, id) -> riga
    private var alive = false
    private var loading = false

    private class Row(val desc: SloopProtocol.Desc, val value: TextView, val bar: SeekBar?, var current: Int)

    fun build() {
        alive = true
        val top = LinearLayout(ctx)
        top.orientation = LinearLayout.HORIZONTAL
        box.addView(top, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (44 * dp).toInt()))
        listOf("T1", "T2", "T3", "DRUM", "GENERALE").forEachIndexed { i, n ->
            val b = Button(ctx)
            b.text = n
            b.isAllCaps = false
            b.textSize = 15f
            b.minWidth = 0; b.minimumWidth = 0; b.minHeight = 0; b.minimumHeight = 0
            b.setPadding(2, 0, 2, 0)
            b.setOnClickListener { choose(i) }
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            val m = (3 * dp).toInt()
            lp.setMargins(m, m, m, m)
            top.addView(b, lp)
            tabs.add(b)
        }
        note = TextView(ctx)
        note.setTextColor(dim)
        note.textSize = 13f
        note.setPadding((6 * dp).toInt(), 0, 0, 0)
        box.addView(note)
        val scroll = ScrollView(ctx)
        list = LinearLayout(ctx)
        list.orientation = LinearLayout.VERTICAL
        scroll.addView(list)
        box.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        choose(track)
        refreshLoop()
    }

    fun close() {
        alive = false
    }

    private fun choose(t: Int) {
        track = t
        tabs.forEachIndexed { i, b ->
            b.setBackgroundColor(if (i == t) amber else gray)
            b.setTextColor(if (i == t) Color.BLACK else Color.WHITE)
        }
        list.removeAllViews()
        rows.clear()
        val c = client()
        if (c == null) {
            note.text = "FM-1 non collegato"
            return
        }
        note.text = "Carico i comandi dall'FM-1…"
        loading = true
        c.run {
            val built = ArrayList<Pair<String, List<Triple<Int, Int, SloopProtocol.Desc>>>>()
            var values: Pair<IntArray, IntArray>? = null
            var err: String? = null
            try {
                if (c.pCount == 0) throw IOException("serve SLOOP 2.6 o più recente")
                if (t < 4) c.selectTrackNow(t)
                for ((title, scope, ids) in groups(c, t)) {
                    val items = ArrayList<Triple<Int, Int, SloopProtocol.Desc>>()
                    for (id in ids) {
                        val d = c.descNow(scope, id) ?: continue
                        if (d.min == d.max) continue                       // parametro fisso: niente da cambiare
                        if (d.label.isEmpty() || d.label == "-") continue
                        items.add(Triple(scope, id, d))
                    }
                    if (items.isNotEmpty()) built.add(Pair(title, items))
                }
                values = c.dumpNow()
            } catch (e: IOException) {
                err = e.message
            }
            box.post {
                loading = false
                if (!alive || track != t) return@post
                if (err != null) {
                    note.text = "Non riesco a leggere i comandi: $err"
                    return@post
                }
                note.text = if (t < 4) "Traccia ${t + 1} scelta anche sull'FM-1. Muovi le barre: il suono cambia subito."
                else "Effetti e master di tutto il brano."
                for ((title, items) in built) {
                    header(title)
                    for ((scope, id, d) in items) {
                        val v = values?.let { if (scope == 0) it.first.getOrNull(id) else it.second.getOrNull(id) } ?: d.def
                        addRow(scope, id, d, v)
                    }
                }
            }
        }
    }

    /** I gruppi da mostrare: (titolo, scope, numeri dei parametri). */
    private fun groups(c: Fm1Client, t: Int): List<Triple<String, Int, List<Int>>> {
        val e = (c.pE0 until c.pCount).toList()
        if (t == 4) return listOf(
            Triple("Master", 1, listOf(29, 27, 28)),                 // FILT, DUST, DUCK
            Triple("Tempo", 1, listOf(0, 1)),                        // BPM, SWING
            Triple("Eco (delay)", 1, listOf(4, 5, 6, 7)),            // TIME, FDBK, COLR, MIX
            Triple("Riverbero", 1, listOf(8, 9)),                    // SIZE, DAMP
            Triple("Chorus", 1, listOf(10, 11)),                     // RATE, DEPTH
            Triple("Tappeto sonoro (texture)", 1, listOf(37, 38, 39, 40, 41, 42, 43)),
        )
        if (t == 3) return listOf(
            Triple("Batteria", 0, e.take(1)),                         // KIT
            Triple("Volume ed effetti batteria", 1, listOf(25, 26, 32)), // LVL, REV, DLY
            Triple("Pattern", 0, listOf(29, 30, 31, 32, 39)),         // LEN, DIV, SWG, GATE, PAN
        )
        // SLOOP 2.6+ (core.h): se l'FM-1 ha un altro numero di parametri, si mostra tutto in fila
        if (c.pE0 != 63) return listOf(Triple("Tutti i comandi", 0, (0 until c.pCount).toList()))
        return listOf(
            Triple("Suono (motore)", 0, e),
            Triple("Filtro della traccia", 0, listOf(50, 58)),        // FILT, TYPE
            Triple("Inviluppo (attacco, decadimento, sostegno, rilascio)", 0, listOf(1, 2, 3, 4, 5, 6, 7, 59)),
            Triple("LFO (movimento)", 0, listOf(9, 10, 11, 12, 13, 14, 15, 16, 60, 61, 62)),
            Triple("Effetti della traccia", 0, listOf(33, 34, 35, 36)), // DST, CHO, DLY, REV
            Triple("Insert", 0, listOf(53, 54, 55, 56, 57)),
            Triple("Volume e posizione", 0, listOf(0, 39, 8)),         // LVL, PAN, TRIM
            Triple("Voci e glide", 0, listOf(37, 38, 41, 44, 42, 43)),
            Triple("Arpeggiatore", 0, listOf(17, 18, 19, 20, 21, 22, 23, 24)),
            Triple("Accordi", 0, listOf(49, 51, 52)),
            Triple("Scala e trasposizione", 0, listOf(25, 26, 27, 28)),
            Triple("Slicer", 0, listOf(45, 46, 47, 48)),
            Triple("Pattern", 0, listOf(29, 30, 31, 32)),
        )
    }

    private fun header(title: String) {
        val t = TextView(ctx)
        t.text = title
        t.setTextColor(amber)
        t.textSize = 16f
        t.setPadding((6 * dp).toInt(), (10 * dp).toInt(), 0, (2 * dp).toInt())
        list.addView(t)
    }

    private fun addRow(scope: Int, id: Int, d: SloopProtocol.Desc, v0: Int) {
        val r = LinearLayout(ctx)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        list.addView(r, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (40 * dp).toInt()))
        val name = TextView(ctx)
        name.text = d.label
        name.setTextColor(Color.WHITE)
        name.textSize = 14f
        name.setPadding((6 * dp).toInt(), 0, 0, 0)
        r.addView(name, LinearLayout.LayoutParams((84 * dp).toInt(), LinearLayout.LayoutParams.MATCH_PARENT).apply { gravity = Gravity.CENTER_VERTICAL })
        name.gravity = Gravity.CENTER_VERTICAL
        val value = TextView(ctx)
        value.setTextColor(amber)
        value.textSize = 14f
        value.gravity = Gravity.CENTER
        var bar: SeekBar? = null
        if (d.isEnum) {
            val minus = small("◀")
            r.addView(minus, LinearLayout.LayoutParams((56 * dp).toInt(), LinearLayout.LayoutParams.MATCH_PARENT))
            r.addView(value, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
            val plus = small("▶")
            r.addView(plus, LinearLayout.LayoutParams((56 * dp).toInt(), LinearLayout.LayoutParams.MATCH_PARENT))
            minus.setOnClickListener { step(scope, id, -1) }
            plus.setOnClickListener { step(scope, id, 1) }
        } else {
            val b = SeekBar(ctx)
            b.max = d.max - d.min
            b.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    val row = rows[key(scope, id)] ?: return
                    row.current = p + d.min
                    show(row)
                    client()?.setParam(scope, id, row.current)
                }

                override fun onStartTrackingTouch(s: SeekBar) {}
                override fun onStopTrackingTouch(s: SeekBar) {}
            })
            r.addView(b, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
            r.addView(value, LinearLayout.LayoutParams((72 * dp).toInt(), LinearLayout.LayoutParams.MATCH_PARENT))
            bar = b
        }
        val row = Row(d, value, bar, v0)
        rows[key(scope, id)] = row
        show(row)
    }

    private fun small(t: String): Button {
        val b = Button(ctx)
        b.text = t
        b.textSize = 16f
        b.setTextColor(Color.WHITE)
        b.setBackgroundColor(gray)
        b.minWidth = 0; b.minimumWidth = 0; b.minHeight = 0; b.minimumHeight = 0
        return b
    }

    private fun step(scope: Int, id: Int, delta: Int) {
        val row = rows[key(scope, id)] ?: return
        val d = row.desc
        val n = (row.current + delta).coerceIn(d.min, d.max)
        if (n == row.current) return
        row.current = n
        show(row)
        client()?.setParam(scope, id, n)
    }

    private fun show(row: Row) {
        val d = row.desc
        row.value.text = when {
            d.isEnum -> d.names.getOrNull(row.current - d.min) ?: row.current.toString()
            d.min < 0 && row.current > 0 -> "+" + row.current + unit(d)
            else -> row.current.toString() + unit(d)
        }
        row.bar?.let { if (!it.isPressed) it.progress = row.current - d.min }
    }

    private fun unit(d: SloopProtocol.Desc) = if (d.unit.isEmpty()) "" else " " + d.unit

    /** Ogni 1,5 secondi rilegge i valori: cosi' segue anche le manopole girate sull'FM-1. */
    private fun refreshLoop() {
        box.postDelayed({
            if (!alive) return@postDelayed
            val c = client()
            if (c != null && !loading && rows.isNotEmpty()) {
                val t = track
                c.run {
                    val v = try {
                        c.dumpNow()
                    } catch (_: IOException) {
                        null
                    }
                    if (v != null) box.post {
                        if (!alive || track != t) return@post
                        for ((k, row) in rows) {
                            val scope = (k shr 16).toInt()
                            val id = (k and 0xffff).toInt()
                            val nv = if (scope == 0) v.first.getOrNull(id) else v.second.getOrNull(id)
                            if (nv != null && nv != row.current && row.bar?.isPressed != true) {
                                row.current = nv
                                show(row)
                            }
                        }
                    }
                }
            }
            refreshLoop()
        }, 1500)
    }

    private fun key(scope: Int, id: Int) = (scope.toLong() shl 16) or id.toLong()
}
