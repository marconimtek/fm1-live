package com.fm1live.app

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

/**
 * Le pagine 2 e 3 dei comandi live, costruite nel codice.
 * Pagina 2: solo, fill, tap tempo, loop/song, riverbero ed eco lanciati, REC, annulla/ripeti.
 * Pagina 3: i 27 effetti punch-in (tieni premuto) e i volumi (generale e delle 4 tracce).
 * Pagina 4: i comandi del suono (filtro, inviluppo, LFO, effetti...), vedi SoundsPage.kt.
 * Tutti i comandi sono quelli della pagina LIVE dell'editor di SLOOP (comando 77 e TRACK_MIX).
 */
class LivePages(
    private val ctx: Context,
    private val box: LinearLayout,
    private val client: () -> Fm1Client?,
    private val notConnected: () -> Unit,
) {
    private val amber = Color.rgb(255, 176, 0)
    private val red = Color.rgb(255, 59, 48)
    private val gray = Color.rgb(38, 38, 38)
    private val dim = Color.rgb(110, 110, 110)
    private val dp = ctx.resources.displayMetrics.density

    var page = 1
        private set

    private var state: SloopProtocol.LiveState? = null
    private val soloButtons = ArrayList<Button>()
    private var fillButton: Button? = null
    private var fillBarButton: Button? = null
    private var songButton: Button? = null
    private var recButton: Button? = null
    private var undoButton: Button? = null
    private var redoButton: Button? = null
    private var reverbButton: Button? = null
    private var echoButton: Button? = null
    private val fxButtons = ArrayList<Button>()
    private val levelBars = ArrayList<SeekBar>()
    private var throwBits = 0
    private var sounds: SoundsPage? = null
    private var holdUntil = 0L

    /** Mostra la pagina 2 o 3 nel riquadro (la pagina 1 e' quella del layout). */
    fun show(p: Int) {
        page = p
        sounds?.close()
        sounds = null
        box.removeAllViews()
        soloButtons.clear(); fxButtons.clear(); levelBars.clear()
        fillButton = null; fillBarButton = null; songButton = null; recButton = null
        undoButton = null; redoButton = null; reverbButton = null; echoButton = null
        when (p) {
            2 -> buildPerformance()
            3 -> buildFxAndLevels()
            4 -> sounds = SoundsPage(ctx, box, client).also { it.build() }
        }
        update(state)
    }

    // ---------------------------------------------------------------- pagina 2

    private fun buildPerformance() {
        val names = listOf("T1", "T2", "T3", "DRUM")
        val r1 = row(1f)
        label(r1, "SOLO")
        for (t in 0 until 4) soloButtons.add(button(r1, names[t]) { c -> c.layerTap(SloopProtocol.LAYER_GLO, SloopProtocol.KEY_SOLO + t) })

        val r2 = row(1f)
        fillButton = holdButton(r2, "FILL\n(tieni)") { c, down -> c.layerKey(SloopProtocol.LAYER_GLO, SloopProtocol.KEY_FILL, down) }
        fillBarButton = button(r2, "FILL\nprossima battuta") { c -> c.layerTap(SloopProtocol.LAYER_GLO, SloopProtocol.KEY_FILL_BAR) }
        button(r2, "TAP\nTEMPO") { c -> c.layerTap(SloopProtocol.LAYER_GLO, SloopProtocol.KEY_TAP) }
        songButton = button(r2, "LOOP") { c -> c.layerTap(SloopProtocol.LAYER_SAVE, SloopProtocol.KEY_SONG) }

        val r3 = row(1f)
        reverbButton = holdButton(r3, "RIVERBERO\n(tieni)") { c, down -> throwBit(c, 1, down) }
        echoButton = holdButton(r3, "ECO\n(tieni)") { c, down -> throwBit(c, 2, down) }
        recButton = button(r3, "● REC") { c -> c.rec() }
        undoButton = button(r3, "↶ Annulla") { c -> c.undoRedo(false) }
        redoButton = button(r3, "↷ Ripeti") { c -> c.undoRedo(true) }
    }

    private fun throwBit(c: Fm1Client, bit: Int, down: Boolean) {
        throwBits = if (down) throwBits or bit else throwBits and bit.inv()
        c.throwFx(throwBits)
    }

    // ---------------------------------------------------------------- pagina 3

    private fun buildFxAndLevels() {
        val perRow = 9
        var r: LinearLayout? = null
        SloopProtocol.FX_NAMES.forEachIndexed { i, name ->
            if (i % perRow == 0) r = row(1f)
            fxButtons.add(holdButton(r!!, name, small = true) { c, down -> c.punchFx(i, down) })
        }
        val names = listOf("GENERALE", "T1", "T2", "T3", "DRUM")
        for (k in names.indices) {
            val rr = row(0.8f)
            val t = TextView(ctx)
            t.text = names[k]
            t.setTextColor(Color.WHITE)
            t.textSize = 14f
            t.gravity = Gravity.CENTER_VERTICAL
            rr.addView(t, LinearLayout.LayoutParams((90 * dp).toInt(), LinearLayout.LayoutParams.MATCH_PARENT))
            val bar = SeekBar(ctx)
            bar.max = if (k == 0) 126 else 127
            bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, v: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    val c = client() ?: return
                    if (k == 0) c.master(v)
                    else c.trackLevel(k - 1, v, state?.let { (it.mutes shr (k - 1)) and 1 == 1 } ?: false)
                }

                override fun onStartTrackingTouch(s: SeekBar) {}
                override fun onStopTrackingTouch(s: SeekBar) {}
            })
            rr.addView(bar, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
            if (k == 0) button(rr, "Manopola", weight = 0f, width = 96) { c -> c.master(127) }
            levelBars.add(bar)
        }
        client()?.readLevels { lv -> box.post { for (t in 0 until 4) if (lv[t] >= 0) levelBars.getOrNull(t + 1)?.progress = lv[t] } }
    }

    // ---------------------------------------------------------------- stato

    fun update(s: SloopProtocol.LiveState?) {
        state = s
        if (SystemClock.uptimeMillis() < holdUntil) return
        soloButtons.forEachIndexed { t, b -> paint(b, s != null && (s.solos shr t) and 1 == 1, amber) }
        fillButton?.let { paint(it, s?.fillNow == true, amber) }
        fillBarButton?.let { paint(it, s?.fillNext == true, amber) }
        songButton?.let { it.text = if (s?.songMode == true) "SONG\n(tocca per LOOP)" else "LOOP\n(tocca per SONG)" }
        recButton?.let { paint(it, s?.recArmed == true, red) }
        undoButton?.setTextColor(if (s?.canUndo == true) Color.WHITE else dim)
        redoButton?.setTextColor(if (s?.canRedo == true) Color.WHITE else dim)
        reverbButton?.let { paint(it, s != null && s.throws and 1 != 0, amber) }
        echoButton?.let { paint(it, s != null && s.throws and 2 != 0, amber) }
        fxButtons.forEachIndexed { i, b -> paint(b, s?.fx == i, amber) }
        if (levelBars.isNotEmpty() && s != null && s.master > 0 && !levelBars[0].isPressed) levelBars[0].progress = s.master - 1
    }

    private fun paint(b: Button, on: Boolean, color: Int) {
        b.setBackgroundColor(if (on) color else gray)
        b.setTextColor(if (on) Color.BLACK else Color.WHITE)
    }

    // ---------------------------------------------------------------- mattoncini

    private fun row(weight: Float): LinearLayout {
        val r = LinearLayout(ctx)
        r.orientation = LinearLayout.HORIZONTAL
        box.addView(r, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, weight))
        return r
    }

    private fun label(r: LinearLayout, text: String) {
        val t = TextView(ctx)
        t.text = text
        t.setTextColor(dim)
        t.textSize = 14f
        t.gravity = Gravity.CENTER
        r.addView(t, LinearLayout.LayoutParams((56 * dp).toInt(), LinearLayout.LayoutParams.MATCH_PARENT))
    }

    private fun base(r: LinearLayout, text: String, small: Boolean, weight: Float, width: Int): Button {
        val b = Button(ctx)
        b.text = text
        b.isAllCaps = false
        b.textSize = if (small) 11f else 15f
        b.setTextColor(Color.WHITE)
        b.setBackgroundColor(gray)
        b.setPadding(2, 0, 2, 0)
        b.minWidth = 0; b.minimumWidth = 0; b.minHeight = 0; b.minimumHeight = 0
        val m = (3 * dp).toInt()
        val lp = if (weight > 0f) LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight)
        else LinearLayout.LayoutParams((width * dp).toInt(), LinearLayout.LayoutParams.MATCH_PARENT)
        lp.setMargins(m, m, m, m)
        r.addView(b, lp)
        return b
    }

    /** Pulsante che parte appena il dito tocca e si colora subito, senza aspettare l'FM-1. */
    @SuppressLint("ClickableViewAccessibility")
    private fun button(r: LinearLayout, text: String, weight: Float = 1f, width: Int = 0, action: (Fm1Client) -> Unit): Button {
        val b = base(r, text, false, weight, width)
        b.setOnTouchListener { v, e ->
            if (e.actionMasked == MotionEvent.ACTION_DOWN) {
                v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                val c = client()
                if (c == null) notConnected() else {
                    action(c)
                    val t = soloButtons.indexOf(b)
                    if (t >= 0) {
                        val on = state?.let { (it.solos shr t) and 1 == 1 } ?: false
                        paint(b, !on, amber)
                        holdUntil = SystemClock.uptimeMillis() + 600
                        b.postDelayed({ update(state) }, 650)
                    } else {
                        paint(b, true, amber)
                        b.postDelayed({ paint(b, false, amber); update(state) }, 150)
                    }
                }
            }
            true
        }
        return b
    }

    /** Pulsante che funziona finche' lo tieni premuto. */
    @SuppressLint("ClickableViewAccessibility")
    private fun holdButton(r: LinearLayout, text: String, small: Boolean = false, action: (Fm1Client, Boolean) -> Unit): Button {
        val b = base(r, text, small, 1f, 0)
        var held = false
        b.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                    val c = client()
                    if (c == null) notConnected() else { held = true; action(c, true); paint(b, true, amber) }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (held) { held = false; client()?.let { action(it, false) } }
                    paint(b, false, amber)
                }
            }
            true
        }
        return b
    }

    @Suppress("unused")
    private fun spacer(r: LinearLayout) = r.addView(View(ctx), LinearLayout.LayoutParams(0, 0, 1f))
}
