package com.styleuikit.liquidglass.kit

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import androidx.annotation.ColorInt
import com.styleuikit.liquidglass.R
import kotlin.math.ceil
import kotlin.math.max

/**
 * A palette of colour swatches that wraps onto as many rows as it needs. The chosen swatch gets a
 * ring and a check, in ink picked by contrast, so the choice is never shown by colour alone.
 * Each swatch is a 48dp target and is read out by name (or hex) by a screen reader.
 */
open class GlassColorPicker @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : ViewGroup(context, attrs, defStyleAttr) {

    private val cell = Kit.px(context, 48f)

    var onColorSelected: ((Int) -> Unit)? = null

    @ColorInt
    var selectedColor: Int? = null
        private set

    @JvmOverloads
    fun setColors(colors: IntArray, names: Array<String>? = null) {
        removeAllViews()
        colors.forEachIndexed { i, color -> addView(Swatch(color, names?.getOrNull(i))) }
        refreshSelection()
    }

    @JvmOverloads
    fun select(@ColorInt color: Int?, notify: Boolean = false) {
        selectedColor = color
        refreshSelection()
        if (notify && color != null) onColorSelected?.invoke(color)
    }

    private fun refreshSelection() {
        for (i in 0 until childCount) {
            val s = getChildAt(i) as Swatch
            s.isSelected = s.color == selectedColor
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val mode = MeasureSpec.getMode(widthMeasureSpec)
        val width = if (mode == MeasureSpec.UNSPECIFIED) {
            childCount * cell + paddingLeft + paddingRight
        } else {
            MeasureSpec.getSize(widthMeasureSpec)
        }
        val columns = max(1, (width - paddingLeft - paddingRight) / cell)
        val rows = ceil(childCount / columns.toFloat()).toInt()
        val spec = MeasureSpec.makeMeasureSpec(cell, MeasureSpec.EXACTLY)
        for (i in 0 until childCount) getChildAt(i).measure(spec, spec)
        setMeasuredDimension(width, resolveSize(rows * cell + paddingTop + paddingBottom, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val inner = (r - l) - paddingLeft - paddingRight
        val columns = max(1, inner / cell)
        val column = inner / columns
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        for (i in 0 until childCount) {
            val x = (i % columns) * column + (column - cell) / 2
            val y = (i / columns) * cell + paddingTop
            val left = if (rtl) (r - l) - paddingRight - x - cell else paddingLeft + x
            getChildAt(i).layout(left, y, left + cell, y + cell)
        }
    }

    private inner class Swatch(@ColorInt val color: Int, name: String?) : View(context) {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = this@Swatch.color }
        private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = Kit.strokeWidth(context).toFloat()
            this.color = Kit.stroke(context)
        }
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = Kit.dp(context, 2f)
            this.color = Kit.onGlass(context)
        }
        private val check = Kit.icon(context, R.drawable.lg_ic_check, Kit.inkOn(color))

        init {
            isClickable = true
            isFocusable = true
            contentDescription = name ?: String.format("#%06X", 0xFFFFFF and color)
            background = Kit.ripple(context)
            setOnClickListener { select(this.color, notify = true) }
        }

        override fun setSelected(selected: Boolean) {
            super.setSelected(selected)
            stateDescription(selected)
            invalidate()
        }

        private fun stateDescription(selected: Boolean) {
            androidx.core.view.ViewCompat.setStateDescription(
                this, if (selected) context.getString(R.string.lg_cd_selected) else null,
            )
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            val r = Kit.dp(context, 16f)
            canvas.drawCircle(cx, cy, r, fill)
            canvas.drawCircle(cx, cy, r, rim)
            if (isSelected) {
                canvas.drawCircle(cx, cy, r + Kit.dp(context, 4f), ring)
                check?.let {
                    val s = Kit.px(context, 18f)
                    val left = (cx - s / 2f).toInt()
                    val top = (cy - s / 2f).toInt()
                    it.setBounds(left, top, left + s, top + s)
                    it.draw(canvas)
                }
            }
        }
    }

    companion object {
        /** Twelve hues that stay distinct from each other and readable under white or dark ink. */
        @JvmField
        val DEFAULT_COLORS = intArrayOf(
            0xFF2563EB.toInt(), 0xFF7C3AED.toInt(), 0xFFDB2777.toInt(), 0xFFDC2626.toInt(),
            0xFFEA580C.toInt(), 0xFFF59E0B.toInt(), 0xFF84CC16.toInt(), 0xFF16A34A.toInt(),
            0xFF0D9488.toInt(), 0xFF0891B2.toInt(), 0xFF64748B.toInt(), Color.BLACK,
        )

        @JvmField
        val DEFAULT_NAMES = arrayOf(
            "Blue", "Violet", "Pink", "Red", "Orange", "Amber",
            "Lime", "Green", "Teal", "Cyan", "Slate", "Black",
        )
    }
}
