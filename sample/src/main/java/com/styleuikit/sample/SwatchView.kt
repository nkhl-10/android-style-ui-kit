package com.styleuikit.sample

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.styleuikit.liquidglass.GlassTokens
import com.styleuikit.liquidglass.R as LgR

/**
 * A colour token, drawn over a checkerboard.
 *
 * Most glass tokens are translucent - the surface is 60% white, the stroke 20% black - and a
 * translucent colour on a plain swatch is indistinguishable from an opaque, paler one. The
 * checkerboard shows how much of what is behind survives.
 */
class SwatchView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    var color: Int = Color.TRANSPARENT
        set(value) {
            field = value
            fill.color = value
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private val radius = 8 * density
    private val cell = 4 * density
    private val rect = RectF()
    private val clip = Path()
    private val light = Paint().apply { color = 0xFFFFFFFF.toInt() }
    private val dark = Paint().apply { color = 0xFFC9CED8.toInt() }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
        color = GlassTokens.color(context, LgR.attr.lgColorGlassStroke)
    }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) {
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        clip.reset()
        clip.addRoundRect(rect, radius, radius, Path.Direction.CW)

        val save = canvas.save()
        canvas.clipPath(clip)
        canvas.drawRect(rect, light)
        var row = 0
        var y = 0f
        while (y < height) {
            var x = if (row % 2 == 0) 0f else cell
            while (x < width) {
                canvas.drawRect(x, y, x + cell, y + cell, dark)
                x += 2 * cell
            }
            y += cell
            row++
        }
        canvas.drawRect(rect, fill)
        canvas.restoreToCount(save)

        val half = rim.strokeWidth / 2f
        rect.inset(half, half)
        canvas.drawRoundRect(rect, radius - half, radius - half, rim)
    }
}
