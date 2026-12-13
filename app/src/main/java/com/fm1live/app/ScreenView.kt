package com.fm1live.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.util.AttributeSet
import android.view.View

/**
 * Lo schermo dell'FM-1 (240 x 240 pixel, colori RGB565) ricevuto riga per riga via USB.
 * Decodifica come Codec.apply() di fm1-mirror-spyglass-android (Big Screen v1).
 */
class ScreenView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    enum class Tint(val label: String) { AMBER("Ambra"), WHITE("Bianco"), GREEN("Verde"), ORIGINAL("Colori") }

    private val size = 240
    private val pixels = IntArray(size * size)          // RGB565 come arriva
    private val argb = IntArray(size * size)            // gia' colorati, pronti per la bitmap
    /** Tabella dei 65536 colori RGB565 gia' convertiti nella tinta scelta: niente calcoli per ogni pixel. */
    private val lut = IntArray(65536)
    private val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    private val paint = Paint().apply { isFilterBitmap = false }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(154, 154, 154)
        textAlign = Paint.Align.CENTER
    }
    private val dst = Rect()
    private var dirty = true
    private var invalidatePending = false

    @Volatile
    var hasPicture = false
        private set

    var message: String = "Collega l'FM-1 con il cavo USB-OTG"
        set(value) {
            field = value
            postInvalidate()
        }

    var tint: Tint = Tint.AMBER
        set(value) {
            field = value
            synchronized(pixels) {
                buildLut()
                for (i in pixels.indices) argb[i] = lut[pixels[i]]
                dirty = true
            }
            postInvalidate()
        }

    init {
        buildLut()
        java.util.Arrays.fill(argb, lut[0])
    }

    private fun buildLut() {
        for (c in 0 until 65536) lut[c] = paintPixel(c)
    }

    /** Applica una riga ricevuta (thread USB). False se il messaggio non e' una riga dello schermo. */
    fun applyRow(m: ByteArray): Boolean {
        val n = m.size
        if (n < 10) return false
        val y = (m[5].toInt() and 127) or ((m[6].toInt() and 127) shl 7)
        var x = (m[7].toInt() and 127) or ((m[8].toInt() and 127) shl 7)
        if (y >= size) return false
        synchronized(pixels) {
            var i = 9
            while (i + 4 <= n - 1) {
                val c = (m[i + 1].toInt() and 127) or ((m[i + 2].toInt() and 127) shl 7) or ((m[i + 3].toInt() and 127) shl 14)
                val count = m[i].toInt() and 127
                val c16 = c and 0xffff
                val col = lut[c16]
                for (k in 0 until count) {
                    if (x < size) { val p = y * size + x; pixels[p] = c16; argb[p] = col }
                    x++
                }
                i += 4
            }
            dirty = true
            hasPicture = true
            if (invalidatePending) return true
            invalidatePending = true
        }
        postInvalidateOnAnimation()
        return true
    }

    fun clear() {
        synchronized(pixels) {
            pixels.fill(0)
            java.util.Arrays.fill(argb, lut[0])
            hasPicture = false
            dirty = true
        }
        postInvalidate()
    }

    private fun paintPixel(c: Int): Int {
        val r5 = (c shr 11) and 31
        val g6 = (c shr 5) and 63
        val b5 = c and 31
        val r = (r5 shl 3) or (r5 shr 2)
        val g = (g6 shl 2) or (g6 shr 4)
        val b = (b5 shl 3) or (b5 shr 2)
        if (tint == Tint.ORIGINAL) return Color.rgb(r, g, b)
        val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        val lit = (minOf(1f, luma * 1.6f) * 255f).toInt()
        return when (tint) {
            Tint.WHITE -> Color.rgb(lit, lit, lit)
            Tint.GREEN -> Color.rgb(lit * 20 / 100, lit, lit * 40 / 100)
            else -> Color.rgb(lit, lit * 69 / 100, 0)       // ambra
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) {
            // in orizzontale: occupa tutta la colonna di sinistra, il quadrato si centra in onDraw
            setMeasuredDimension(w, MeasureSpec.getSize(heightMeasureSpec))
            return
        }
        val maxH = (resources.displayMetrics.heightPixels * 0.36f).toInt()
        setMeasuredDimension(w, minOf(w, maxH))
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Color.BLACK)
        val side = minOf(width, height)
        val left = (width - side) / 2
        val top = (height - side) / 2
        dst.set(left, top, left + side, top + side)
        if (!hasPicture) {
            // il messaggio va a capo su "\n" e si rimpicciolisce finche' entra nel quadrato
            val lines = message.split("\n")
            textPaint.textSize = side / 14f
            val widest = lines.maxOf { textPaint.measureText(it) }
            if (widest > side * 0.92f) textPaint.textSize *= side * 0.92f / widest
            val step = textPaint.textSize * 1.35f
            var y = top + side / 2f - step * (lines.size - 1) / 2f
            for (l in lines) {
                canvas.drawText(l, width / 2f, y, textPaint)
                y += step
            }
            synchronized(pixels) { invalidatePending = false }
            return
        }
        synchronized(pixels) {
            if (dirty) {
                // solo una copia veloce: i colori sono gia' pronti (cosi' la lettura USB non aspetta)
                bitmap.setPixels(argb, 0, size, 0, 0, size, size)
                dirty = false
            }
            invalidatePending = false
        }
        canvas.drawBitmap(bitmap, null, dst, paint)
    }
}
