package com.styleuikit.liquidglass

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.res.use
import com.styleuikit.liquidglass.R

/**
 * Text with an outline, for the camera screen: white on video is white on whatever the camera is
 * pointing at, and a title over a bright frame disappears.
 *
 * Android has no stroke on TextView, so the text is drawn twice - once as a stroke in the outline
 * colour, then normally over it. A shadow would blur instead of outline, and a panel behind the
 * text was the other option and not the one that was wanted.
 *
 * The two draws need the [invalidate] guard: setting the colour mid-draw would otherwise ask for
 * another frame, every frame.
 */
class StrokedTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.textViewStyle,
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private var strokeWidthPx = 0f
    private var strokeColor = Color.GRAY
    private var drawingStroke = false

    init {
        context.obtainStyledAttributes(attrs, R.styleable.StrokedTextView).use { a ->
            strokeWidthPx = a.getDimension(R.styleable.StrokedTextView_textStrokeWidth, 0f)
            strokeColor = a.getColor(R.styleable.StrokedTextView_textStrokeColor, strokeColor)
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (strokeWidthPx > 0f) {
            val fill = textColors
            drawingStroke = true
            paint.style = Paint.Style.STROKE
            paint.strokeJoin = Paint.Join.ROUND
            paint.strokeWidth = strokeWidthPx
            setTextColor(strokeColor)
            super.onDraw(canvas)

            paint.style = Paint.Style.FILL
            setTextColor(fill)
            drawingStroke = false
        }
        super.onDraw(canvas)
    }

    /** Swallows the invalidate that the mid-draw colour change would otherwise schedule. */
    override fun invalidate() {
        if (!drawingStroke) super.invalidate()
    }
}
