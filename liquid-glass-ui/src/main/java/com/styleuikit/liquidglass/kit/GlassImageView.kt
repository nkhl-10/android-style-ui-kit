package com.styleuikit.liquidglass.kit

import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.ViewOutlineProvider
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.res.use
import com.styleuikit.liquidglass.R

/**
 * An image clipped to the kit's corner radius (or a circle, for avatars) with a hairline glass rim,
 * so a photo sits on glass the way a card does instead of as a hard-edged rectangle.
 * Crops to fill by default.
 */
open class GlassImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private var isCircle = false
    private var radius = Kit.radiusSmall(context)

    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = Kit.strokeWidth(context).toFloat()
        color = Kit.stroke(context)
    }

    var circle: Boolean
        get() = isCircle
        set(value) {
            isCircle = value
            invalidateOutline()
            invalidate()
        }

    var cornerRadius: Float
        get() = radius
        set(value) {
            radius = value
            invalidateOutline()
            invalidate()
        }

    init {
        context.obtainStyledAttributes(attrs, R.styleable.GlassImageView).use { a ->
            isCircle = a.getBoolean(R.styleable.GlassImageView_lgCircle, false)
        }
        var scaleFromLayout = false
        context.obtainStyledAttributes(attrs, intArrayOf(android.R.attr.scaleType)).use { a ->
            scaleFromLayout = a.hasValue(0)
        }
        if (!scaleFromLayout) scaleType = ScaleType.CENTER_CROP
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                if (isCircle) {
                    outline.setOval(0, 0, view.width, view.height)
                } else {
                    outline.setRoundRect(0, 0, view.width, view.height, radius)
                }
            }
        }
        clipToOutline = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val half = rim.strokeWidth / 2f
        val w = width.toFloat()
        val h = height.toFloat()
        if (isCircle) {
            canvas.drawOval(half, half, w - half, h - half, rim)
        } else {
            canvas.drawRoundRect(half, half, w - half, h - half, radius - half, radius - half, rim)
        }
    }
}
