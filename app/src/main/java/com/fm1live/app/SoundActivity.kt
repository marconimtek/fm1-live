package com.fm1live.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pagina "Suono e Luci": l'audio che l'FM-1 manda sul cavo USB (Android lo vede come un ingresso audio USB),
 * mostrato come forma d'onda, spettro, oscilloscopio, oppure come spettacolo di luci a tempo di musica.
 * Stesso modo di ascoltare di Scope.java dell'app fm1-mirror-spyglass-android (pfkellogg, GPL-3.0).
 */
class SoundActivity : Activity() {

    private lateinit var view: SoundView
    private lateinit var info: TextView
    private lateinit var bar: LinearLayout
    private val buttons = ArrayList<Button>()
    private var listener: Listener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or WindowManager.LayoutParams.FLAG_FULLSCREEN)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.BLACK)

        bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        val h = (44 * resources.displayMetrics.density).toInt()
        root.addView(bar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, h))

        info = TextView(this)
        info.setTextColor(Color.rgb(154, 154, 154))
        info.textSize = 15f
        info.gravity = Gravity.CENTER

        view = SoundView(this)
        root.addView(view, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)

        addButton("◀ Indietro") { finish() }
        SoundView.Mode.values().forEach { m -> addButton(m.label) { setMode(m) } }
        bar.addView(info, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))

        // Nelle Luci un tocco sullo schermo fa ricomparire i pulsanti
        view.setOnClickListener { if (view.mode == SoundView.Mode.LIGHTS) bar.visibility = if (bar.visibility == View.VISIBLE) View.GONE else View.VISIBLE }

        val prefs = getSharedPreferences("fm1live", MODE_PRIVATE)
        setMode(SoundView.Mode.values()[prefs.getInt("soundMode", 0).coerceIn(0, SoundView.Mode.values().size - 1)])
    }

    private fun addButton(text: String, action: () -> Unit) {
        val b = Button(this)
        b.text = text
        b.isAllCaps = false
        b.textSize = 15f
        b.setTextColor(Color.WHITE)
        b.setBackgroundColor(Color.rgb(38, 38, 38))
        b.setPadding(24, 0, 24, 0)
        b.minWidth = 0
        b.minimumWidth = 0
        b.setOnClickListener { action() }
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT)
        lp.setMargins(4, 4, 4, 4)
        bar.addView(b, lp)
        buttons.add(b)
    }

    private fun setMode(m: SoundView.Mode) {
        view.mode = m
        getSharedPreferences("fm1live", MODE_PRIVATE).edit().putInt("soundMode", m.ordinal).apply()
        buttons.forEachIndexed { i, b ->
            val on = i - 1 == m.ordinal
            b.setBackgroundColor(if (on) Color.rgb(255, 176, 0) else Color.rgb(38, 38, 38))
            b.setTextColor(if (on) Color.BLACK else Color.WHITE)
        }
        if (m == SoundView.Mode.LIGHTS) {
            bar.visibility = View.GONE
            toastHint()
        } else bar.visibility = View.VISIBLE
    }

    private fun toastHint() {
        android.widget.Toast.makeText(this, "Tocca lo schermo per i pulsanti", android.widget.Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            info.text = "Serve il permesso di ascoltare l'audio dell'FM-1"
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            return
        }
        start()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) start()
        else info.text = "Senza il permesso l'app non può sentire l'FM-1"
    }

    override fun onPause() {
        listener?.finish()
        listener = null
        super.onPause()
    }

    private fun start() {
        if (listener != null) return
        val dev = if (Build.VERSION.SDK_INT >= 23) findDevice(this) else null
        info.text = when {
            Build.VERSION.SDK_INT < 23 -> "Audio dall'ingresso USB"
            dev != null -> "Audio: " + dev.productName
            else -> "Audio FM-1 non trovato: collega l'FM-1"
        }
        if (Build.VERSION.SDK_INT >= 23 && dev == null) return
        val l = Listener(view.samples, dev)
        listener = l
        l.start()
    }

    /** Legge l'audio a 48 kHz mono, a blocchi, in un anello di campioni che la vista disegna. */
    private class Listener(val ring: Ring, val dev: Any?) : Thread("FM-1 audio") {
        @Volatile
        var stopped = false

        override fun run() {
            var rec: AudioRecord? = null
            try {
                val min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                val size = max(min, 8192)
                rec = try {
                    val src = if (Build.VERSION.SDK_INT >= 24) MediaRecorder.AudioSource.UNPROCESSED else MediaRecorder.AudioSource.MIC
                    AudioRecord(src, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size)
                } catch (_: RuntimeException) {
                    null
                }
                if (rec == null || rec.state != AudioRecord.STATE_INITIALIZED) {
                    rec?.release()
                    rec = AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size)
                }
                if (Build.VERSION.SDK_INT >= 23 && dev is AudioDeviceInfo) rec.setPreferredDevice(dev)
                rec.startRecording()
                val buf = ShortArray(1024)
                while (!stopped) {
                    val n = rec.read(buf, 0, buf.size)
                    if (n < 0) break
                    ring.add(buf, n)
                }
            } catch (_: RuntimeException) {
            } finally {
                try {
                    rec?.stop()
                } catch (_: RuntimeException) {
                }
                rec?.release()
            }
        }

        fun finish() {
            stopped = true
        }
    }

    /** Gli ultimi campioni, dal piu' vecchio al piu' nuovo. */
    class Ring(val size: Int) {
        private val data = FloatArray(size)
        private var head = 0
        @Volatile
        var lastAt = 0L

        @Synchronized
        fun add(b: ShortArray, n: Int) {
            for (i in 0 until n) {
                data[head] = b[i] / 32768f
                head = (head + 1) % size
            }
            if (n > 0) lastAt = System.currentTimeMillis()
        }

        @Synchronized
        fun copyLast(out: FloatArray) {
            val n = out.size
            var j = (head - n + size) % size
            for (i in 0 until n) {
                out[i] = data[j]
                j = (j + 1) % size
            }
        }
    }

    companion object {
        const val RATE = 48000

        /** I nomi che l'audio USB dell'FM-1 puo' avere (da Scope.java di fm1-mirror-spyglass-android). */
        private val HINTS = listOf("fm-1", "fm1", "jieli", "usb-audio", "usb composite", "felucca", "sloop", "melodee", "jiant", "erik37", "skiff", "loom")

        fun findDevice(ctx: Context): AudioDeviceInfo? {
            if (Build.VERSION.SDK_INT < 23) return null
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val usb = am.getDevices(AudioManager.GET_DEVICES_INPUTS).filter {
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
            }
            return usb.firstOrNull { d -> val n = d.productName.toString().lowercase(Locale.US); HINTS.any { n.contains(it) } }
                ?: usb.firstOrNull()
        }
    }
}

/** Disegna l'audio: forma d'onda, spettro, oscilloscopio o luci. */
class SoundView(context: Context) : View(context) {

    enum class Mode(val label: String) { WAVE("Forma d'onda"), SPECTRUM("Spettro"), SCOPE("Oscilloscopio"), LIGHTS("Luci") }

    var mode = Mode.WAVE
        set(value) {
            field = value
            invalidate()
        }

    val samples = SoundActivity.Ring(16384)

    private val amber = Color.rgb(255, 176, 0)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = amber; strokeWidth = 3f; style = Paint.Style.STROKE }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grid = Paint().apply { color = Color.rgb(40, 40, 40); strokeWidth = 1f }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(154, 154, 154); textAlign = Paint.Align.CENTER }

    // forma d'onda: storia dei picchi (una colonna ogni ~20 ms)
    private val hist = FloatArray(600)
    private var histHead = 0
    private var lastHist = 0L

    // spettro
    private val N = 2048
    private val re = FloatArray(N)
    private val im = FloatArray(N)
    private val win = FloatArray(N) { (0.5 - 0.5 * cos(2 * PI * it / (N - 1))).toFloat() }
    private val bands = 40
    private val level = FloatArray(bands)
    private val peak = FloatArray(bands)

    private val scope = FloatArray(4096)

    // luci
    private var hue = 0f
    private var bassAvg = 0f
    private var flash = 0f
    private var bass = 0f
    private var mid = 0f
    private var high = 0f

    private fun silent() = System.currentTimeMillis() - samples.lastAt > 800

    override fun onDraw(c: Canvas) {
        c.drawColor(Color.BLACK)
        val w = width.toFloat()
        val h = height.toFloat()
        text.textSize = h / 14f
        when (mode) {
            Mode.WAVE -> drawWave(c, w, h)
            Mode.SPECTRUM -> drawSpectrum(c, w, h)
            Mode.SCOPE -> drawScope(c, w, h)
            Mode.LIGHTS -> drawLights(c, w, h)
        }
        if (silent() && mode != Mode.LIGHTS) c.drawText("Suona qualcosa sull'FM-1", w / 2, h / 2, text)
        postInvalidateOnAnimation()
    }

    /** Forma d'onda che scorre: l'altezza e' quanto e' forte il suono. */
    private fun drawWave(c: Canvas, w: Float, h: Float) {
        val now = System.currentTimeMillis()
        if (now - lastHist >= 20) {
            lastHist = now
            val s = FloatArray(960)
            samples.copyLast(s)
            var p = 0f
            for (v in s) p = max(p, abs(v))
            hist[histHead] = if (silent()) 0f else p
            histHead = (histHead + 1) % hist.size
        }
        c.drawLine(0f, h / 2, w, h / 2, grid)
        val cols = hist.size
        val step = w / cols
        fill.color = amber
        for (i in 0 until cols) {
            val v = min(1f, hist[(histHead + i) % cols] * 1.4f)
            val x = i * step
            c.drawRect(x, h / 2 - v * h * 0.45f, x + step + 0.5f, h / 2 + v * h * 0.45f, fill)
        }
    }

    /** Oscilloscopio: l'onda ferma, agganciata a quando passa per lo zero salendo. */
    private fun drawScope(c: Canvas, w: Float, h: Float) {
        for (k in 1..3) c.drawLine(0f, h * k / 4, w, h * k / 4, grid)
        for (k in 1..7) c.drawLine(w * k / 8, 0f, w * k / 8, h, grid)
        samples.copyLast(scope)
        val span = (0.02f * SoundActivity.RATE).toInt()   // 20 ms
        var start = scope.size - span
        val first = max(1, start - 1200)
        for (i in start downTo first) if (scope[i - 1] < 0 && scope[i] >= 0) { start = i; break }
        var pk = 0.02f
        for (i in 0 until span) pk = max(pk, abs(scope[start + i]))
        var px = 0f
        var py = h / 2
        for (i in 0 until span) {
            val x = w * i / (span - 1)
            val y = h / 2 - scope[start + i] / pk * h * 0.42f
            if (i > 0) c.drawLine(px, py, x, y, line)
            px = x; py = y
        }
    }

    private fun analyse() {
        val s = FloatArray(N)
        samples.copyLast(s)
        for (i in 0 until N) { re[i] = s[i] * win[i]; im[i] = 0f }
        fft(re, im)
        val nyq = SoundActivity.RATE / 2f
        val fLo = 40f
        val fHi = 16000f
        var b = 0f; var m = 0f; var hgh = 0f
        for (k in 0 until bands) {
            val a = fLo * (fHi / fLo).pow(k / bands.toFloat())
            val z = fLo * (fHi / fLo).pow((k + 1) / bands.toFloat())
            val i0 = max(1, (a / nyq * N / 2).toInt())
            val i1 = max(i0 + 1, (z / nyq * N / 2).toInt())
            var e = 0f
            for (i in i0 until min(i1, N / 2)) e = max(e, sqrt(re[i] * re[i] + im[i] * im[i]))
            val db = 20f * (ln(e + 1e-6f) / ln(10f))         // circa da -60 a +30
            val v = ((db + 20f) / 50f).coerceIn(0f, 1f)
            level[k] = max(v, level[k] * 0.85f)
            peak[k] = max(level[k], peak[k] - 0.008f)
            when {
                a < 250f -> b = max(b, v)
                a < 2500f -> m = max(m, v)
                else -> hgh = max(hgh, v)
            }
        }
        bass = b; mid = m; high = hgh
    }

    /** Spettro: barre dalle note basse (sinistra) alle alte (destra). */
    private fun drawSpectrum(c: Canvas, w: Float, h: Float) {
        analyse()
        val bw = w / bands
        for (k in 0 until bands) {
            val x = k * bw
            val top = h - level[k] * h * 0.95f
            fill.color = Color.HSVToColor(floatArrayOf(40f - 40f * level[k], 1f, 1f))   // dall'ambra al rosso
            c.drawRect(x + 2, top, x + bw - 2, h, fill)
            fill.color = Color.WHITE
            val py = h - peak[k] * h * 0.95f
            c.drawRect(x + 2, py - 3, x + bw - 2, py, fill)
        }
    }

    /** Luci: colori che respirano col suono e lampi sui colpi di cassa. */
    private fun drawLights(c: Canvas, w: Float, h: Float) {
        analyse()
        if (silent()) { bass = 0f; mid = 0f; high = 0f }
        bassAvg = bassAvg * 0.95f + bass * 0.05f
        if (bass > 0.35f && bass > bassAvg * 1.35f && flash < 0.3f) { flash = 1f; hue = (hue + 47f) % 360f }
        flash *= 0.88f
        hue = (hue + 0.3f + high * 2f) % 360f
        val bg = Color.HSVToColor(floatArrayOf(hue, 1f, 0.15f + 0.5f * mid))
        c.drawColor(bg)
        val r = max(w, h) * (0.25f + 0.6f * bass)
        val glow = Color.HSVToColor(floatArrayOf((hue + 180f) % 360f, 0.8f, 1f))
        fill.shader = RadialGradient(w / 2, h / 2, max(r, 1f), glow, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(w / 2, h / 2, r, fill)
        fill.shader = null
        // tante piccole luci per i suoni acuti
        val n = (high * 24).toInt()
        val t = System.currentTimeMillis() / 1000.0
        for (i in 0 until n) {
            val ang = t * (0.6 + i * 0.07) + i * 2.4
            val x = (w / 2 + cos(ang) * w * 0.42 * ((i % 5 + 1) / 5.0)).toFloat()
            val y = (h / 2 + sin(ang * 1.3) * h * 0.42 * ((i % 3 + 1) / 3.0)).toFloat()
            fill.color = Color.HSVToColor(floatArrayOf((hue + i * 15f) % 360f, 0.6f, 1f))
            c.drawCircle(x, y, 6f + 10f * high, fill)
        }
        if (flash > 0.02f) {
            fill.color = Color.argb((flash * 200).toInt(), 255, 255, 255)
            c.drawRect(0f, 0f, w, h, fill)
        }
    }

    /** FFT radix-2 sul posto. */
    private fun fft(x: FloatArray, y: FloatArray) {
        val n = x.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) {
                var t = x[i]; x[i] = x[j]; x[j] = t
                t = y[i]; y[i] = y[j]; y[j] = t
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2 * PI / len
            val wr = cos(ang).toFloat()
            val wi = sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var cr = 1f
                var ci = 0f
                for (k in 0 until len / 2) {
                    val a = i + k
                    val b = a + len / 2
                    val tr = x[b] * cr - y[b] * ci
                    val ti = x[b] * ci + y[b] * cr
                    x[b] = x[a] - tr; y[b] = y[a] - ti
                    x[a] += tr; y[a] += ti
                    val ncr = cr * wr - ci * wi
                    ci = cr * wi + ci * wr
                    cr = ncr
                }
                i += len
            }
            len = len shl 1
        }
    }
}
