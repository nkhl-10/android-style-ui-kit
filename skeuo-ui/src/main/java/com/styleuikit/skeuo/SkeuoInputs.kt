package com.styleuikit.skeuo

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import android.os.Bundle
import android.os.Parcelable
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.OvershootInterpolator
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import com.styleuikit.core.Feedback
import com.styleuikit.core.Ink
import com.styleuikit.core.Motion
import com.styleuikit.core.ShadowLayer
import com.styleuikit.core.SoftSurfaceDrawable
import com.styleuikit.core.UiSlider
import com.styleuikit.core.UiToggle
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** Draws [d] at its own fixed bounds, shifted to [x], [y]: moving it never re-renders its shadows. */
private fun Canvas.drawAt(d: SoftSurfaceDrawable, x: Float, y: Float) {
    val save = save()
    translate(x, y)
    d.draw(this)
    restoreToCount(save)
}

/** A recessed slot: dark, with a shadow along its top inside edge. */
private fun slot(c: Context, radius: Float) = SoftSurfaceDrawable().apply {
    rest = SoftSurfaceDrawable.Depth(
        outer = listOf(ShadowLayer(0f, Ink.dp(c, 1f), Ink.dp(c, 1f), Ink.withAlpha(Color.WHITE, 0.22f))),
        inner = listOf(ShadowLayer(0f, Ink.dp(c, 2f), Ink.dp(c, 3f), Ink.withAlpha(Color.BLACK, 0.7f))),
    )
    faceColor = c.getColor(R.color.skeuo_slot)
    cornerRadius = radius
}

/** A polished brass (or steel) dome: shadow, body lit from the top left, rim, and a highlight. */
internal class Dome(c: Context, color: Int) {
    private val dp = c.resources.displayMetrics.density
    private val light = Ink.shade(color, -0.45f)
    private val base = color
    private val dark = Ink.shade(color, 0.45f)
    private val body = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * dp
        this.color = Ink.withAlpha(Color.BLACK, 0.45f)
    }
    private val spec = Paint(Paint.ANTI_ALIAS_FLAG)
    private var lastR = -1f

    fun draw(canvas: Canvas, cx: Float, cy: Float, r: Float, pressed: Float = 0f) {
        if (r != lastR) {
            lastR = r
            body.shader = RadialGradient(-r * 0.35f, -r * 0.4f, r * 1.6f, intArrayOf(light, base, dark), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
            shadow.shader = RadialGradient(0f, 0f, r * 1.25f, intArrayOf(Ink.withAlpha(Color.BLACK, 0.5f), Color.TRANSPARENT), floatArrayOf(0.7f, 1f), Shader.TileMode.CLAMP)
            spec.shader = RadialGradient(-r * 0.35f, -r * 0.45f, r * 0.45f, intArrayOf(Ink.withAlpha(Color.WHITE, 0.85f), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        }
        val save = canvas.save()
        canvas.translate(cx, cy)
        val lift = (2.2f - 1.4f * pressed) * dp
        canvas.save()
        canvas.translate(0f, lift)
        canvas.drawCircle(0f, 0f, r * 1.25f, shadow)
        canvas.restore()
        canvas.drawCircle(0f, 0f, r, body)
        canvas.drawCircle(0f, 0f, r - rim.strokeWidth / 2, rim)
        canvas.drawCircle(0f, 0f, r, spec)
        canvas.restoreToCount(save)
    }
}

/**
 * An analog toggle: a material pill (leather by default, `app:skeuoMaterial`) with a dark slot and a
 * brass knob that snaps across it with a click. The slot glows green when on.
 */
class SkeuoSwitch @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToggle(context, attrs, defStyleAttr) {

    override val role = Role.SWITCH
    private val faceW = Ink.dp(context, 66f)
    private val faceH = Ink.dp(context, 36f)
    private val side = Ink.dp(context, Skeuo.SIDE)
    private val top = Ink.dp(context, Skeuo.TOP)
    private val body: SoftSurfaceDrawable
    private val gap = Ink.dp(context, 6f)
    private val slotDrawable = slot(context, faceH)
    private val knob = Dome(context, Skeuo.brass(context))
    private val off = context.getColor(R.color.skeuo_slot)
    private val on = ColorUtils.blendARGB(off, Skeuo.led(context), 0.75f)

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.SkeuoSwitch, defStyleAttr, 0)
        val i = a.getInt(R.styleable.SkeuoSwitch_skeuoMaterial, -1)
        a.recycle()
        val m = if (i < 0) SkeuoMaterial.LEATHER else SkeuoMaterial.entries[i]
        body = Skeuo.surfaceOf(context, m, faceH, stitched = false).apply {
            setBounds(0, 0, (faceW + side * 2).toInt(), (faceH + top + Ink.dp(context, Skeuo.BOTTOM)).toInt())
        }
        slotDrawable.setBounds(0, 0, (faceW - gap * 2).toInt(), (faceH - gap * 2).toInt())
    }

    override fun controlWidth() = faceW + side * 2
    override fun controlHeight() = faceH + top + Ink.dp(context, Skeuo.BOTTOM)
    /** Label colour; desk ink by default. Set the material's ink when the toggle sits on paper or metal. */
    var labelInk: Int? = null
        set(value) { field = value; invalidate() }

    override fun labelColor() = labelInk ?: Skeuo.pageInk(context)

    override fun drawControl(canvas: Canvas, left: Float, top: Float, fraction: Float, press: Float) {
        canvas.drawAt(body, left, top)
        val sx = left + side + gap
        val sy = top + this.top + gap
        slotDrawable.faceColor = ColorUtils.blendARGB(off, on, fraction.coerceIn(0f, 1f))
        canvas.drawAt(slotDrawable, sx, sy)
        val r = (faceH - gap * 2) / 2f + Ink.dp(context, 3f)
        val travel = faceW - gap * 2 - (faceH - gap * 2)
        val cx = sx + (faceH - gap * 2) / 2f + travel * fraction
        knob.draw(canvas, cx, sy + (faceH - gap * 2) / 2f, r, press)
    }

    override fun toggleInterpolator() = OvershootInterpolator(1.4f)
    override fun toggleDuration() = Motion.SHORT + 60

    override fun performClick(): Boolean {
        Feedback.click(this)
        return super.performClick()
    }
}

/** A paper checkbox with a hand-drawn green tick that is inked in when checked. */
class SkeuoCheckbox @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToggle(context, attrs, defStyleAttr) {

    override val role = Role.CHECKBOX
    private val face = Ink.dp(context, 26f)
    private val box = Skeuo.surfaceOf(context, SkeuoMaterial.PAPER, Ink.dp(context, 4f), pressable = true).apply {
        setBounds(0, 0, (face + Ink.dp(context, Skeuo.SIDE * 2)).toInt(), (face + Ink.dp(context, Skeuo.TOP + Skeuo.BOTTOM)).toInt())
    }
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = Ink.dp(context, 3.2f)
        color = 0xFF1B6E2B.toInt()
    }
    private val tick = Path()
    private val part = Path()
    private val measure = PathMeasure()

    override fun controlWidth() = face + Ink.dp(context, Skeuo.SIDE * 2)
    override fun controlHeight() = face + Ink.dp(context, Skeuo.TOP + Skeuo.BOTTOM)
    /** Label colour; desk ink by default. Set the material's ink when the toggle sits on paper or metal. */
    var labelInk: Int? = null
        set(value) { field = value; invalidate() }

    override fun labelColor() = labelInk ?: Skeuo.pageInk(context)

    override fun drawControl(canvas: Canvas, left: Float, top: Float, fraction: Float, press: Float) {
        box.fraction = press
        canvas.drawAt(box, left, top)
        val f = fraction.coerceIn(0f, 1f)
        if (f <= 0f) return
        val x = left + Ink.dp(context, Skeuo.SIDE)
        val y = top + Ink.dp(context, Skeuo.TOP)
        // A pen tick: a short down stroke and a long, slightly curved up stroke past the box.
        tick.reset()
        tick.moveTo(x + face * 0.2f, y + face * 0.5f)
        tick.quadTo(x + face * 0.32f, y + face * 0.62f, x + face * 0.42f, y + face * 0.78f)
        tick.quadTo(x + face * 0.62f, y + face * 0.32f, x + face * 1.02f, y + face * 0.02f)
        measure.setPath(tick, false)
        part.reset()
        measure.getSegment(0f, measure.length * f, part, true)
        canvas.drawPath(part, ink)
    }

    override fun performClick(): Boolean {
        Feedback.click(this)
        return super.performClick()
    }
}

/** A radio button as an LED in a steel bezel: dark when off, glowing green when on. */
class SkeuoRadioButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToggle(context, attrs, defStyleAttr) {

    override val role = Role.RADIO
    private val face = Ink.dp(context, 26f)
    private val bezel = Skeuo.surfaceOf(context, SkeuoMaterial.METAL, face, pressable = true).apply {
        setBounds(0, 0, (face + Ink.dp(context, Skeuo.SIDE * 2)).toInt(), (face + Ink.dp(context, Skeuo.TOP + Skeuo.BOTTOM)).toInt())
    }
    private val led = Skeuo.led(context)
    private val offPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val onPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Ink.withAlpha(Color.WHITE, 0.7f) }
    private var lastR = -1f

    override fun controlWidth() = face + Ink.dp(context, Skeuo.SIDE * 2)
    override fun controlHeight() = face + Ink.dp(context, Skeuo.TOP + Skeuo.BOTTOM)
    /** Label colour; desk ink by default. Set the material's ink when the toggle sits on paper or metal. */
    var labelInk: Int? = null
        set(value) { field = value; invalidate() }

    override fun labelColor() = labelInk ?: Skeuo.pageInk(context)

    override fun drawControl(canvas: Canvas, left: Float, top: Float, fraction: Float, press: Float) {
        bezel.fraction = press
        canvas.drawAt(bezel, left, top)
        val cx = left + Ink.dp(context, Skeuo.SIDE) + face / 2
        val cy = top + Ink.dp(context, Skeuo.TOP) + face / 2
        val r = face * 0.3f
        if (r != lastR) {
            lastR = r
            offPaint.shader = RadialGradient(-r * 0.3f, -r * 0.3f, r * 1.4f, intArrayOf(0xFF4A4F55.toInt(), 0xFF15181B.toInt()), null, Shader.TileMode.CLAMP)
            onPaint.shader = RadialGradient(-r * 0.3f, -r * 0.3f, r * 1.4f,
                intArrayOf(ColorUtils.blendARGB(led, Color.WHITE, 0.7f), led, Ink.shade(led, 0.45f)), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            glow.shader = RadialGradient(0f, 0f, r * 2.4f, intArrayOf(Ink.withAlpha(led, 0.55f), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        }
        val f = fraction.coerceIn(0f, 1f)
        val save = canvas.save()
        canvas.translate(cx, cy)
        canvas.drawCircle(0f, 0f, r, offPaint)
        if (f > 0f) {
            glow.alpha = (f * 255).toInt()
            onPaint.alpha = (f * 255).toInt()
            canvas.drawCircle(0f, 0f, r * 2.4f, glow)
            canvas.drawCircle(0f, 0f, r, onPaint)
        }
        canvas.drawCircle(-r * 0.35f, -r * 0.35f, r * 0.25f, shine)
        canvas.restoreToCount(save)
    }

    override fun performClick(): Boolean {
        Feedback.click(this)
        return super.performClick()
    }
}

/**
 * A metallic fader: a dark slot with engraved ticks, an amber light line up to the value, and a
 * brushed-steel cap with grip lines that you drag along it.
 */
class SkeuoSlider @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiSlider(context, attrs, defStyleAttr) {

    private val capW = Ink.dp(context, 24f)
    private val capH = Ink.dp(context, 38f)
    private val cap = Skeuo.surfaceOf(context, SkeuoMaterial.METAL, Ink.dp(context, 5f), pressable = true).apply {
        setBounds(0, 0, (capW + Ink.dp(context, Skeuo.SIDE * 2)).toInt(), (capH + Ink.dp(context, Skeuo.TOP + Skeuo.BOTTOM)).toInt())
    }
    private val grooveH = Ink.dp(context, 8f)
    private val groove = slot(context, grooveH)
    private val amber = 0xFFFFB300.toInt()
    private val lightLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = amber }
    private val lightGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Ink.withAlpha(amber, 0.35f) }
    private val grip = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = Ink.dp(context, 1f) }
    private val tickDark = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = Ink.dp(context, 1f); color = Ink.withAlpha(Color.BLACK, 0.55f) }
    private val tickLight = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = Ink.dp(context, 1f); color = Ink.withAlpha(Color.WHITE, 0.35f) }

    override fun thumbHalfWidth() = capW / 2 + Ink.dp(context, Skeuo.SIDE)
    override fun contentHeight() = capH + Ink.dp(context, Skeuo.TOP + Skeuo.BOTTOM) + Ink.dp(context, 10f)

    override fun drawSlider(canvas: Canvas, start: Float, end: Float, centerY: Float, fraction: Float, press: Float) {
        val cy = centerY - Ink.dp(context, 4f)
        // Engraved ticks under the slot, every tenth.
        val ty = cy + capH / 2 + Ink.dp(context, 2f)
        for (i in 0..10) {
            val x = start + (end - start) * i / 10f
            val len = Ink.dp(context, if (i % 5 == 0) 7f else 4f)
            canvas.drawLine(x, ty, x, ty + len, tickDark)
            canvas.drawLine(x + 1f, ty + 1f, x + 1f, ty + len + 1f, tickLight)
        }
        groove.setBounds((start - grooveH).toInt(), (cy - grooveH / 2).toInt(), (end + grooveH).toInt(), (cy + grooveH / 2).toInt())
        groove.draw(canvas)
        val x = start + (end - start) * fraction
        val h = Ink.dp(context, 3f)
        canvas.drawRoundRect(start - grooveH / 2, cy - h * 1.5f, x, cy + h * 1.5f, h * 1.5f, h * 1.5f, lightGlow)
        canvas.drawRoundRect(start - grooveH / 2, cy - h / 2, x, cy + h / 2, h / 2, h / 2, lightLine)
        cap.fraction = press
        val left = x - capW / 2 - Ink.dp(context, Skeuo.SIDE)
        val top = cy - capH / 2 - Ink.dp(context, Skeuo.TOP)
        canvas.drawAt(cap, left, top)
        // Grip lines across the cap, and a red line down its middle to read the value.
        val gx0 = x - capW / 2 + Ink.dp(context, 5f)
        val gx1 = x + capW / 2 - Ink.dp(context, 5f)
        for (k in listOf(-9f, -5f, 5f, 9f)) {
            val y = cy + Ink.dp(context, k)
            grip.color = Ink.withAlpha(Color.BLACK, 0.4f)
            canvas.drawLine(gx0, y, gx1, y, grip)
            grip.color = Ink.withAlpha(Color.WHITE, 0.6f)
            canvas.drawLine(gx0, y + 1f, gx1, y + 1f, grip)
        }
        grip.color = Skeuo.danger(context)
        canvas.drawLine(gx0, cy, gx1, cy, grip)
    }
}

/**
 * A rotary knob (a dial): brushed steel, turned with a circular drag, over a ring of ticks that
 * light up to the value. Each step ticks (haptics); keys and TalkBack can set it too (read as a
 * seek bar). The light on the steel stays put while the pointer turns, as on a real knob.
 */
class SkeuoKnob @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var valueFrom = 0f
    var valueTo = 100f
    var stepSize = 1f
    var value = 0f
        private set

    /** Called on every change: the knob, the new value, and whether the user made it. */
    var onValueChange: ((SkeuoKnob, Float, Boolean) -> Unit)? = null

    private val faceSize: Float
    private val ring = Ink.dp(context, 16f)
    private val sweep = 270f
    private val startAngle = 135f // from +x, clockwise: bottom left
    private val body = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dome = Paint(Paint.ANTI_ALIAS_FLAG)
    private val capPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = Ink.dp(context, 1.5f); color = Ink.withAlpha(Color.BLACK, 0.55f) }
    private val bevel = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = Ink.dp(context, 1.2f) }
    private val pointer = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = Ink.dp(context, 3f); strokeCap = Paint.Cap.ROUND; color = 0xFFE53935.toInt() }
    private val tickOn = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = Ink.dp(context, 2.5f); strokeCap = Paint.Cap.ROUND; color = 0xFFFFB300.toInt() }
    private val tickOff = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = Ink.dp(context, 2f); strokeCap = Paint.Cap.ROUND; color = Ink.withAlpha(Color.WHITE, 0.4f) }
    private var lastR = -1f
    private var dragging = false
    private var lastTouchAngle = 0f
    private var dragAngle = 0f
    private var turned = false

    override fun performClick(): Boolean = super.performClick()

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.SkeuoKnob, defStyleAttr, 0)
        valueFrom = a.getFloat(R.styleable.SkeuoKnob_skeuoValueFrom, 0f)
        valueTo = a.getFloat(R.styleable.SkeuoKnob_skeuoValueTo, 100f)
        stepSize = a.getFloat(R.styleable.SkeuoKnob_skeuoStepSize, 1f)
        value = a.getFloat(R.styleable.SkeuoKnob_skeuoValue, valueFrom).coerceIn(valueFrom, valueTo)
        faceSize = a.getDimension(R.styleable.SkeuoKnob_skeuoSize, Ink.dp(context, 96f))
        isEnabled = a.getBoolean(R.styleable.SkeuoKnob_android_enabled, true)
        a.recycle()
        isFocusable = true
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        updateState()
    }

    private val fraction get() = if (valueTo > valueFrom) (value - valueFrom) / (valueTo - valueFrom) else 0f

    /** Disabled, it stays in view, faded, and ignores touch, keys and TalkBack actions. */
    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        alpha = if (enabled) 1f else Ink.DISABLED
    }

    fun setValue(v: Float, fromUser: Boolean = false) {
        val snapped = snap(v.coerceIn(valueFrom, valueTo))
        if (snapped == value) return
        value = snapped
        if (fromUser) Feedback.tick(this)
        updateState()
        invalidate()
        onValueChange?.invoke(this, value, fromUser)
    }

    private fun snap(v: Float) = if (stepSize > 0f) valueFrom + ((v - valueFrom) / stepSize).roundToInt() * stepSize else v

    private fun updateState() {
        ViewCompat.setStateDescription(this, formatValue())
    }

    private fun formatValue() = if (stepSize >= 1f) value.roundToInt().toString() else "%.1f".format(value)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val s = (faceSize + ring * 2 + 0.5f).toInt()
        setMeasuredDimension(resolveSize(s, widthMeasureSpec), resolveSize(s, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(width, height) / 2f - ring
        if (r <= 0f) return
        if (r != lastR) {
            lastR = r
            // Brushed steel seen from above: the light catches it in a few wide spokes.
            body.shader = SweepGradient(0f, 0f,
                intArrayOf(0xFFE8EBEE.toInt(), 0xFF8D949C.toInt(), 0xFFF4F6F8.toInt(), 0xFF7E858D.toInt(), 0xFFE0E4E8.toInt(), 0xFF959CA4.toInt(), 0xFFE8EBEE.toInt()),
                null)
            dome.shader = RadialGradient(0f, 0f, r, intArrayOf(Color.TRANSPARENT, Ink.withAlpha(Color.BLACK, 0.28f)), floatArrayOf(0.6f, 1f), Shader.TileMode.CLAMP)
            capPaint.shader = LinearGradient(0f, -r * 0.62f, 0f, r * 0.62f, 0xFFF2F4F6.toInt(), 0xFFA9B0B8.toInt(), Shader.TileMode.CLAMP)
            shadow.shader = RadialGradient(0f, 0f, r * 1.18f, intArrayOf(Ink.withAlpha(Color.BLACK, 0.55f), Color.TRANSPARENT), floatArrayOf(0.8f, 1f), Shader.TileMode.CLAMP)
            bevel.shader = LinearGradient(0f, -r, 0f, r, Ink.withAlpha(Color.WHITE, 0.7f), Ink.withAlpha(Color.BLACK, 0.4f), Shader.TileMode.CLAMP)
        }
        // The ring of ticks: lit up to the value.
        val n = if (stepSize > 0f) ((valueTo - valueFrom) / stepSize).roundToInt().coerceIn(2, 30) else 24
        val lit = (fraction * n + 0.001f).toInt()
        for (i in 0..n) {
            val ang = Math.toRadians((startAngle + sweep * i / n).toDouble())
            val r0 = r + ring * 0.35f
            val r1 = r + ring * (if (i % 5 == 0) 0.9f else 0.7f)
            canvas.drawLine(cx + (r0 * cos(ang)).toFloat(), cy + (r0 * sin(ang)).toFloat(),
                cx + (r1 * cos(ang)).toFloat(), cy + (r1 * sin(ang)).toFloat(), if (i <= lit) tickOn else tickOff)
        }
        val save = canvas.save()
        canvas.translate(cx, cy)
        canvas.save()
        canvas.translate(0f, Ink.dp(context, if (dragging) 1.5f else 3f))
        canvas.drawCircle(0f, 0f, r * 1.18f, shadow)
        canvas.restore()
        canvas.drawCircle(0f, 0f, r, body)
        canvas.drawCircle(0f, 0f, r, dome)
        canvas.drawCircle(0f, 0f, r - rim.strokeWidth / 2, rim)
        canvas.drawCircle(0f, 0f, r * 0.62f, capPaint)
        canvas.drawCircle(0f, 0f, r * 0.62f, bevel)
        // The pointer turns; the light does not.
        val ang = Math.toRadians((startAngle + sweep * fraction).toDouble())
        val p0 = r * 0.7f
        val p1 = r * 0.9f
        canvas.drawLine((p0 * cos(ang)).toFloat(), (p0 * sin(ang)).toFloat(), (p1 * cos(ang)).toFloat(), (p1 * sin(ang)).toFloat(), pointer)
        canvas.restoreToCount(save)
    }

    private fun touchAngle(e: MotionEvent) = Math.toDegrees(atan2((e.y - height / 2f).toDouble(), (e.x - width / 2f).toDouble())).toFloat()

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (!isEnabled) return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val dist = hypot(e.x - width / 2f, e.y - height / 2f)
                if (dist > minOf(width, height) / 2f) return false
                parent?.requestDisallowInterceptTouchEvent(true)
                dragging = true
                lastTouchAngle = touchAngle(e)
                dragAngle = sweep * fraction
                turned = false
                isPressed = true
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging) return false
                val a = touchAngle(e)
                var d = a - lastTouchAngle
                if (d > 180f) d -= 360f
                if (d < -180f) d += 360f
                lastTouchAngle = a
                if (d != 0f) turned = true
                dragAngle = (dragAngle + d).coerceIn(0f, sweep)
                setValue(valueFrom + (valueTo - valueFrom) * dragAngle / sweep, fromUser = true)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                // A tap with no turn is a click (TalkBack and switch access rely on it).
                if (e.actionMasked == MotionEvent.ACTION_UP && dragging && !turned) performClick()
                dragging = false
                isPressed = false
                parent?.requestDisallowInterceptTouchEvent(false)
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(e)
    }

    private fun stepBy(direction: Int) {
        if (!isEnabled) return
        val step = if (stepSize > 0f) stepSize else (valueTo - valueFrom) / 20f
        setValue(value + step * direction, fromUser = true)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean = when {
        !isEnabled -> super.onKeyDown(keyCode, event)
        keyCode == KeyEvent.KEYCODE_DPAD_RIGHT || keyCode == KeyEvent.KEYCODE_DPAD_UP -> { stepBy(1); true }
        keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_DOWN -> { stepBy(-1); true }
        else -> super.onKeyDown(keyCode, event)
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.SeekBar"

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.rangeInfo = AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT, valueFrom, valueTo, value)
        if (isEnabled) {
            if (value > valueFrom) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
            if (value < valueTo) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS)
        }
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        if (isEnabled) when (action) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> { stepBy(1); return true }
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> { stepBy(-1); return true }
            android.R.id.accessibilityActionSetProgress -> {
                val v = arguments?.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE) ?: return false
                setValue(v, fromUser = true)
                return true
            }
        }
        return super.performAccessibilityAction(action, arguments)
    }

    override fun onSaveInstanceState(): Parcelable = Bundle().apply {
        putParcelable("super", super.onSaveInstanceState())
        putFloat("value", value)
    }

    @Suppress("DEPRECATION")
    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state is Bundle) {
            super.onRestoreInstanceState(state.getParcelable("super"))
            value = state.getFloat("value", value)
            updateState()
            invalidate()
        } else super.onRestoreInstanceState(state)
    }
}
