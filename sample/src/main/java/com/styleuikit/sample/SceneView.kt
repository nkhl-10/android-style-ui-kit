package com.styleuikit.sample

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import kotlin.random.Random

/**
 * A stand-in for a camera frame: sky, a sun or a moon, two ridges.
 *
 * GlassIconButton and StrokedTextView are camera-screen components, and both only make sense over
 * a picture whose brightness the app does not control. This paints one, in three moods: dusk and
 * night for the controls demo (flip swaps them), and a blown-out bright frame - `android:tag="bright"`
 * - for showing why white text needs an outline.
 */
class SceneView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val bright = tag == "bright"

    var isNight: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            rebuild()
            invalidate()
        }

    /** Rule-of-thirds guides, as a camera app draws them. */
    var showGrid: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private val sky = Paint()
    private val disc = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val far = Paint(Paint.ANTI_ALIAS_FLAG)
    private val near = Paint(Paint.ANTI_ALIAS_FLAG)
    private val star = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFFFFFF.toInt() }
    private val guide = Paint().apply {
        color = 0x99FFFFFF.toInt()
        strokeWidth = density
    }
    private val farRidge = Path()
    private val nearRidge = Path()
    private val stars = Random(7).let { r -> List(28) { floatArrayOf(r.nextFloat(), r.nextFloat() * 0.55f, 0.6f + r.nextFloat()) } }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuild()
    }

    private fun rebuild() {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val skyColors = when {
            bright -> intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFF7D6.toInt(), 0xFFFFE9A8.toInt())
            isNight -> intArrayOf(0xFF0F172A.toInt(), 0xFF1E3A8A.toInt(), 0xFF4338CA.toInt())
            else -> intArrayOf(0xFF6D28D9.toInt(), 0xFFF0508B.toInt(), 0xFFFF9A62.toInt())
        }
        sky.shader = LinearGradient(0f, 0f, 0f, h, skyColors, null, Shader.TileMode.CLAMP)
        disc.color = when {
            bright -> 0xFFFFFFFF.toInt()
            isNight -> 0xFFE2E8F0.toInt()
            else -> 0xFFFFD166.toInt()
        }
        glow.color = (disc.color and 0x00FFFFFF) or 0x40000000
        far.color = when {
            bright -> 0xFFFDE68A.toInt()
            isNight -> 0xFF1E1B4B.toInt()
            else -> 0xFF7C2D74.toInt()
        }
        near.color = when {
            bright -> 0xFFFCD34D.toInt()
            isNight -> 0xFF0B1022.toInt()
            else -> 0xFF2E1065.toInt()
        }

        farRidge.reset()
        farRidge.moveTo(0f, h * 0.70f)
        farRidge.lineTo(w * 0.18f, h * 0.56f)
        farRidge.lineTo(w * 0.34f, h * 0.66f)
        farRidge.lineTo(w * 0.55f, h * 0.48f)
        farRidge.lineTo(w * 0.78f, h * 0.64f)
        farRidge.lineTo(w, h * 0.54f)
        farRidge.lineTo(w, h)
        farRidge.lineTo(0f, h)
        farRidge.close()

        nearRidge.reset()
        nearRidge.moveTo(0f, h * 0.82f)
        nearRidge.lineTo(w * 0.25f, h * 0.72f)
        nearRidge.lineTo(w * 0.48f, h * 0.84f)
        nearRidge.lineTo(w * 0.70f, h * 0.74f)
        nearRidge.lineTo(w, h * 0.86f)
        nearRidge.lineTo(w, h)
        nearRidge.lineTo(0f, h)
        nearRidge.close()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawRect(0f, 0f, w, h, sky)

        if (isNight && !bright) {
            stars.forEach { (x, y, r) -> canvas.drawCircle(x * w, y * h, r * density, star) }
        }
        val cx = if (isNight && !bright) w * 0.26f else w * 0.68f
        val cy = h * if (bright) 0.30f else 0.38f
        val r = h * 0.13f
        canvas.drawCircle(cx, cy, r * 2.2f, glow)
        canvas.drawCircle(cx, cy, r, disc)

        canvas.drawPath(farRidge, far)
        canvas.drawPath(nearRidge, near)

        if (showGrid) {
            for (i in 1..2) {
                canvas.drawLine(w * i / 3f, 0f, w * i / 3f, h, guide)
                canvas.drawLine(0f, h * i / 3f, w, h * i / 3f, guide)
            }
        }
    }
}
