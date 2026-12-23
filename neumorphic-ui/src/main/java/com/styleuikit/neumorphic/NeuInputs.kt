package com.styleuikit.neumorphic

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.util.AttributeSet
import android.view.View
import android.widget.ImageView
import androidx.core.graphics.ColorUtils
import com.styleuikit.core.Ink
import com.styleuikit.core.SoftSurfaceDrawable
import com.styleuikit.core.UiField
import com.styleuikit.core.UiSearchBar
import com.styleuikit.core.UiSlider
import com.styleuikit.core.UiToggle
import com.styleuikit.core.R as CoreR

/** Draws [d] at its own fixed bounds, shifted to [x], [y]: moving it never re-renders its shadows. */
private fun Canvas.drawAt(d: SoftSurfaceDrawable, x: Float, y: Float) {
    val save = save()
    translate(x, y)
    d.draw(this)
    restoreToCount(save)
}

/** A raised thumb of face [face] px with room for its shadow, built once per size. */
private fun thumb(c: Context, face: Float): Pair<SoftSurfaceDrawable, Float> {
    val m = Ink.dp(c, Neu.Depth.SMALL.margin)
    val d = Neu.surfaceOf(c, Neu.Shape.CONVEX, Neu.Depth.SMALL, face, pressable = true)
    val size = (face + m * 2).toInt()
    d.setBounds(0, 0, size, size)
    return d to m
}

/**
 * A neumorphic switch: an inset track that fills with the accent, and a raised thumb that slides
 * across it and goes in a little while held.
 */
class NeumorphicSwitch @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToggle(context, attrs, defStyleAttr) {

    override val role = Role.SWITCH
    private val pad = Ink.dp(context, 8f)
    private val trackW = Ink.dp(context, 60f)
    private val trackH = Ink.dp(context, 34f)
    private val thumbFace = Ink.dp(context, 26f)
    private val track = SoftSurfaceDrawable().apply {
        rest = Neu.inset(context, Neu.Depth.SMALL)
        cornerRadius = trackH
        setBounds(0, 0, trackW.toInt(), trackH.toInt())
    }
    private val knob = thumb(context, thumbFace)
    private val surface = Neu.surface(context)
    private val accent = Neu.accent(context)

    override fun controlWidth() = trackW + pad * 2
    override fun controlHeight() = trackH + pad * 2
    override fun labelColor() = Neu.ink(context)

    override fun drawControl(canvas: Canvas, left: Float, top: Float, fraction: Float, press: Float) {
        track.faceColor = ColorUtils.blendARGB(surface, accent, fraction.coerceIn(0f, 1f))
        canvas.drawAt(track, left + pad, top + pad)
        val (d, m) = knob
        val gap = (trackH - thumbFace) / 2
        val travel = trackW - thumbFace - gap * 2
        val x = left + pad + gap + travel * fraction - m
        val y = top + pad + gap - m
        d.fraction = press * 0.6f
        canvas.drawAt(d, x, y)
    }
}

/** A neumorphic checkbox: a raised square that goes in when checked, with an accent tick drawn in. */
class NeumorphicCheckbox @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToggle(context, attrs, defStyleAttr) {

    override val role = Role.CHECKBOX
    private val face = Ink.dp(context, 28f)
    private val m = Ink.dp(context, Neu.Depth.SMALL.margin)
    private val box = Neu.surfaceOf(context, Neu.Shape.RAISED, Neu.Depth.SMALL, Ink.dp(context, 8f), pressable = true).apply {
        val s = (face + m * 2).toInt()
        setBounds(0, 0, s, s)
    }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = Ink.dp(context, 3f)
        color = Neu.accentInk(context)
    }
    private val tick = Path()
    private val part = Path()
    private val measure = PathMeasure()

    override fun controlWidth() = face + m * 2
    override fun controlHeight() = face + m * 2
    override fun labelColor() = Neu.ink(context)

    override fun drawControl(canvas: Canvas, left: Float, top: Float, fraction: Float, press: Float) {
        box.fraction = maxOf(fraction, press * 0.5f).coerceIn(0f, 1f)
        canvas.drawAt(box, left, top)
        if (fraction > 0f) {
            val x = left + m
            val y = top + m
            tick.reset()
            tick.moveTo(x + face * 0.27f, y + face * 0.52f)
            tick.lineTo(x + face * 0.44f, y + face * 0.68f)
            tick.lineTo(x + face * 0.74f, y + face * 0.34f)
            measure.setPath(tick, false)
            part.reset()
            measure.getSegment(0f, measure.length * fraction.coerceIn(0f, 1f), part, true)
            canvas.drawPath(part, stroke)
        }
    }
}

/** A neumorphic slider: an inset groove filled with the accent, and a raised convex thumb. */
class NeumorphicSlider @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiSlider(context, attrs, defStyleAttr) {

    private val face = Ink.dp(context, 28f)
    private val knob = thumb(context, face)
    private val grooveH = Ink.dp(context, 12f)
    private val groove = SoftSurfaceDrawable().apply {
        rest = Neu.inset(context, Neu.Depth.SMALL)
        faceColor = Neu.surface(context)
        cornerRadius = grooveH
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Neu.accent(context) }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Neu.accentInk(context) }

    override fun thumbHalfWidth() = face / 2 + knob.second
    override fun contentHeight() = face + knob.second * 2

    override fun drawSlider(canvas: Canvas, start: Float, end: Float, centerY: Float, fraction: Float, press: Float) {
        val l = start - face / 2
        val r = end + face / 2
        groove.setBounds(l.toInt(), (centerY - grooveH / 2).toInt(), r.toInt(), (centerY + grooveH / 2).toInt())
        groove.draw(canvas)
        val x = start + (end - start) * fraction
        val inset = Ink.dp(context, 3f)
        val h = grooveH - inset * 2
        canvas.drawRoundRect(l + inset, centerY - h / 2, maxOf(x, l + inset + h), centerY + h / 2, h, h, fill)
        val (d, m) = knob
        d.fraction = press * 0.6f
        canvas.drawAt(d, x - face / 2 - m, centerY - face / 2 - m)
        canvas.drawCircle(x, centerY, Ink.dp(context, 4f), dot)
    }
}

/** A neumorphic search field: carved into the surface. */
class NeumorphicSearchBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiSearchBar(context, attrs, defStyleAttr) {

    private val well = SoftSurfaceDrawable().apply {
        rest = Neu.inset(context, Neu.Depth.MEDIUM)
        faceColor = Neu.surface(context)
        cornerRadius = Ink.dp(context, 28f)
    }

    init {
        background = well
        minimumHeight = Ink.px(context, 56f)
        build()
        input.setOnFocusChangeListener { _, focused ->
            well.strokeColor = if (focused) Neu.accent(context) else 0
            well.strokeWidth = if (focused) Ink.dp(context, 2f) else 0f
        }
    }

    override fun inkColor() = Neu.ink(context)
    override fun mutedColor() = Neu.muted(context)

    override fun createMicButton(): View = ImageView(context).apply {
        setImageResource(CoreR.drawable.ui_ic_mic)
        setColorFilter(Neu.accentInk(context))
        scaleType = ImageView.ScaleType.CENTER
        isClickable = true
        isFocusable = true
        layoutParams = LayoutParams(Ink.px(context, 48f), Ink.px(context, 48f)).apply { marginEnd = Ink.px(context, 4f) }
    }
}

/** A neumorphic text field: an inset well, ringed in the accent on focus and in red on error. */
class NeumorphicTextField @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiField(context, attrs, defStyleAttr) {

    private val well = SoftSurfaceDrawable().apply {
        rest = Neu.inset(context, Neu.Depth.MEDIUM)
        faceColor = Neu.surface(context)
        cornerRadius = Ink.dp(context, 16f)
    }

    init {
        box.background = well
        input.minHeight = Ink.px(context, 56f)
        build()
    }

    override fun onBoxState(box: View, focused: Boolean, error: Boolean) {
        well.strokeColor = when {
            error -> Neu.danger(context)
            focused -> Neu.accent(context)
            else -> 0
        }
        well.strokeWidth = if (error || focused) Ink.dp(context, 2f) else 0f
    }

    override fun inkColor() = Neu.ink(context)
    override fun mutedColor() = Neu.muted(context)
    override fun errorColor() = Neu.danger(context)
}
