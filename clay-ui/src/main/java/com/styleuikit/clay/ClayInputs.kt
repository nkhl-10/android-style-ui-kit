package com.styleuikit.clay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.graphics.ColorUtils
import com.styleuikit.core.Ink
import com.styleuikit.core.ShadowLayer
import com.styleuikit.core.SoftSurfaceDrawable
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

/** A [Clay.mini] part of face [w] x [h] with its bounds set to the face plus its room. */
private fun miniSized(c: Context, fill: Int, w: Float, h: Float, radius: Float, pressable: Boolean = true) =
    Clay.mini(c, fill, radius, pressable).apply {
        setBounds(0, 0, (w + Ink.dp(c, Clay.MINI_SIDE * 2)).toInt(), (h + Ink.dp(c, Clay.MINI_TOP + Clay.MINI_BOTTOM)).toInt())
    }

/** A groove: a soft inner shade along the top-left inside edge, filled per frame. */
private fun groove(c: Context, radius: Float) = SoftSurfaceDrawable().apply {
    rest = SoftSurfaceDrawable.Depth(inner = listOf(
        ShadowLayer(Ink.dp(c, 1.5f), Ink.dp(c, 2f), Ink.dp(c, 3f), Clay.shade(c)),
    ))
    cornerRadius = radius
}

/**
 * A clay switch: a puffy pill holding a track that fills with the accent, and a round clay knob
 * that slides across, squashing down a little while held.
 */
class ClaySwitch @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToggle(context, attrs, defStyleAttr) {

    override val role = Role.SWITCH
    private val depth = Clay.Depth.SMALL
    private val faceW = Ink.dp(context, 64f)
    private val faceH = Ink.dp(context, 36f)
    private val side = Ink.dp(context, depth.side)
    private val top = Ink.dp(context, depth.top)
    private val gap = Ink.dp(context, 5f)
    private val trackW = faceW - gap * 2
    private val trackH = faceH - gap * 2
    private val knobSize = trackH - Ink.dp(context, 4f)
    private val body = Clay.surfaceOf(context, Clay.surface(context), depth, faceH).apply {
        setBounds(0, 0, (faceW + side * 2).toInt(), (faceH + top + Ink.dp(context, depth.bottom)).toInt())
    }
    private val track = groove(context, trackH).apply { setBounds(0, 0, trackW.toInt(), trackH.toInt()) }
    private val knob = miniSized(context, 0xFFFFFFFF.toInt(), knobSize, knobSize, knobSize)
    private val off = Clay.track(context)
    private val on = Clay.accent(context)

    override fun controlWidth() = faceW + side * 2
    override fun controlHeight() = faceH + top + Ink.dp(context, depth.bottom)
    override fun labelColor() = Clay.ink(context)

    override fun drawControl(canvas: Canvas, left: Float, top: Float, fraction: Float, press: Float) {
        canvas.drawAt(body, left, top)
        val tx = left + side + gap
        val ty = top + this.top + gap
        track.faceColor = ColorUtils.blendARGB(off, on, fraction.coerceIn(0f, 1f))
        canvas.drawAt(track, tx, ty)
        val travel = trackW - knobSize - Ink.dp(context, 4f)
        val kx = tx + Ink.dp(context, 2f) + travel * fraction - Ink.dp(context, Clay.MINI_SIDE)
        val ky = ty + Ink.dp(context, 2f) - Ink.dp(context, Clay.MINI_TOP)
        knob.fraction = press
        canvas.drawAt(knob, kx, ky)
    }

    override fun toggleInterpolator() = com.styleuikit.core.Motion.Spring(bounce = 0.18f, wobbles = 1.5f)
    override fun toggleDuration() = com.styleuikit.core.Motion.LONG
}

/** A clay checkbox: a puffy rounded square that turns into accent clay with a white tick. */
class ClayCheckbox @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToggle(context, attrs, defStyleAttr) {

    override val role = Role.CHECKBOX
    private val face = Ink.dp(context, 28f)
    private val offBox = miniSized(context, Clay.surface(context), face, face, Ink.dp(context, 9f))
    private val onBox = miniSized(context, Clay.accent(context), face, face, Ink.dp(context, 9f))
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = Ink.dp(context, 3f)
        color = Ink.inkOn(Clay.accent(context))
    }
    private val tick = Path()
    private val part = Path()
    private val measure = PathMeasure()

    override fun controlWidth() = face + Ink.dp(context, Clay.MINI_SIDE * 2)
    override fun controlHeight() = face + Ink.dp(context, Clay.MINI_TOP + Clay.MINI_BOTTOM)
    override fun labelColor() = Clay.ink(context)

    override fun drawControl(canvas: Canvas, left: Float, top: Float, fraction: Float, press: Float) {
        val f = fraction.coerceIn(0f, 1f)
        offBox.fraction = press
        onBox.fraction = press
        if (f < 1f) { offBox.alpha = ((1f - f) * 255).toInt(); canvas.drawAt(offBox, left, top) }
        if (f > 0f) { onBox.alpha = (f * 255).toInt(); canvas.drawAt(onBox, left, top) }
        if (f > 0f) {
            val x = left + Ink.dp(context, Clay.MINI_SIDE)
            val y = top + Ink.dp(context, Clay.MINI_TOP)
            tick.reset()
            tick.moveTo(x + face * 0.27f, y + face * 0.52f)
            tick.lineTo(x + face * 0.44f, y + face * 0.68f)
            tick.lineTo(x + face * 0.74f, y + face * 0.34f)
            measure.setPath(tick, false)
            part.reset()
            measure.getSegment(0f, measure.length * f, part, true)
            canvas.drawPath(part, stroke)
        }
    }

    override fun toggleInterpolator() = com.styleuikit.core.Motion.Spring(bounce = 0.12f)
}

/** A clay slider: a puffy pill track that fills with accent clay, and a round-cornered clay thumb. */
class ClaySlider @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiSlider(context, attrs, defStyleAttr) {

    private val depth = Clay.Depth.SMALL
    private val thumbFace = Ink.dp(context, 30f)
    private val thumb = miniSized(context, 0xFFFFFFFF.toInt(), thumbFace, thumbFace, Ink.dp(context, 11f))
    private val trackFace = Ink.dp(context, 20f)
    private val track = Clay.surfaceOf(context, Clay.surface(context), depth, trackFace)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Clay.accent(context) }
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Ink.withAlpha(0xFFFFFFFF.toInt(), 0.35f) }
    private val well = groove(context, trackFace)

    override fun thumbHalfWidth() = thumbFace / 2 + Ink.dp(context, Clay.MINI_SIDE)
    override fun contentHeight() = thumbFace + Ink.dp(context, Clay.MINI_TOP + Clay.MINI_BOTTOM) + Ink.dp(context, 4f)

    override fun drawSlider(canvas: Canvas, start: Float, end: Float, centerY: Float, fraction: Float, press: Float) {
        val side = Ink.dp(context, depth.side)
        val l = start - thumbFace / 2
        val r = end + thumbFace / 2
        // The track's face is centred on the thumb's centre line.
        val faceTop = centerY - trackFace / 2
        track.setBounds((l - side).toInt(), (faceTop - Ink.dp(context, depth.top)).toInt(), (r + side).toInt(),
            (faceTop + trackFace + Ink.dp(context, depth.bottom)).toInt())
        track.draw(canvas)
        val inset = Ink.dp(context, 4f)
        val h = trackFace - inset * 2
        well.faceColor = Clay.track(context)
        well.setBounds((l + inset).toInt(), (centerY - h / 2).toInt(), (r - inset).toInt(), (centerY + h / 2).toInt())
        well.draw(canvas)
        val x = start + (end - start) * fraction
        val fillEnd = maxOf(x, l + inset + h)
        canvas.drawRoundRect(l + inset, centerY - h / 2, fillEnd, centerY + h / 2, h, h, fill)
        // A soft shine along the top of the filled part: it reads as inflated, not painted.
        canvas.drawRoundRect(l + inset + h / 3, centerY - h / 2 + h * 0.18f, fillEnd - h / 3, centerY - h / 2 + h * 0.42f, h, h, shine)
        thumb.fraction = press
        canvas.drawAt(thumb, x - thumbFace / 2 - Ink.dp(context, Clay.MINI_SIDE), centerY - thumbFace / 2 - Ink.dp(context, Clay.MINI_TOP))
    }
}

/** A clay search bar: a puffy pill with an accent clay mic button at the end; accent ring on focus. */
class ClaySearchBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiSearchBar(context, attrs, defStyleAttr) {

    private val depth = Clay.Depth.SMALL
    private val pill = Clay.surfaceOf(context, Clay.surface(context), depth, Ink.dp(context, 999f))

    init {
        background = pill
        Clay.padInside(this, depth, intArrayOf(0, 0, Ink.px(context, 4f), 0))
        minimumHeight = Ink.px(context, depth.top + depth.bottom + 56f)
        build()
        input.setOnFocusChangeListener { _, focused ->
            pill.strokeColor = if (focused) Clay.accent(context) else 0
            pill.strokeWidth = if (focused) Ink.dp(context, 2f) else 0f
        }
    }

    override fun inkColor() = Clay.ink(context)
    override fun mutedColor() = Clay.muted(context)

    override fun createMicButton(): View = ClayMiniButton(context, Clay.accent(context), 40f).apply {
        setImageResource(CoreR.drawable.ui_ic_mic)
    }
}

/**
 * A small round clay button (a mic in a search bar): [faceDp] face, [Clay.mini] shadow, the icon
 * on the face in an ink that reads on [fill]. Squashes and bounces like every clay part.
 */
class ClayMiniButton(context: Context, fill: Int, faceDp: Float) : AppCompatImageView(context) {

    private val face = Ink.dp(context, faceDp)
    private val surface = Clay.mini(context, fill, face, pressable = true)
    private val press = Clay.press(this) { surface.fraction = it }

    init {
        background = surface
        setColorFilter(Ink.inkOn(fill))
        scaleType = ScaleType.CENTER
        // The icon sits on the face, which has more room below it than above.
        setPadding(0, 0, 0, Ink.px(context, Clay.MINI_BOTTOM - Clay.MINI_TOP))
        isClickable = true
        isFocusable = true
        val w = (face + Ink.dp(context, Clay.MINI_SIDE * 2)).toInt()
        val h = (face + Ink.dp(context, Clay.MINI_TOP + Clay.MINI_BOTTOM)).toInt()
        layoutParams = ViewGroup.MarginLayoutParams(w, h)
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        press.setPressed(pressed && isEnabled)
    }

    override fun onDetachedFromWindow() {
        press.reset()
        super.onDetachedFromWindow()
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.ImageButton"
}
