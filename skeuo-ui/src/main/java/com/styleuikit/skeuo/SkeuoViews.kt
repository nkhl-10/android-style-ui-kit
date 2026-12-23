package com.styleuikit.skeuo

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import androidx.annotation.ColorInt
import androidx.appcompat.widget.AppCompatImageView
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.widget.TextViewCompat
import com.styleuikit.core.Feedback
import com.styleuikit.core.Ink
import com.styleuikit.core.PressFeel
import com.styleuikit.core.SoftSurfaceDrawable

private fun materialOf(index: Int, default: SkeuoMaterial) =
    if (index < 0) default else SkeuoMaterial.entries[index]

/**
 * A physical button of any material (`app:skeuoMaterial`, leather by default; plastic takes
 * `app:skeuoColor`). Pressed, it goes down: its shadow shrinks, the light flips, the label drops a
 * little, and it clicks (system touch sounds) with a haptic tap. The label is embossed.
 */
class SkeuoButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defaultMaterial: SkeuoMaterial = SkeuoMaterial.LEATHER,
    defaultTint: Int? = null,
) : AppCompatTextView(context, attrs, defStyleAttr) {

    val material: SkeuoMaterial
    private val surface: SoftSurfaceDrawable
    private val press: PressFeel
    private val drop = Ink.dp(context, 1.5f)
    private var ready = false

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.SkeuoButton, defStyleAttr, 0)
        material = materialOf(a.getInt(R.styleable.SkeuoButton_skeuoMaterial, -1), defaultMaterial)
        val tint = if (a.hasValue(R.styleable.SkeuoButton_skeuoColor)) a.getColor(R.styleable.SkeuoButton_skeuoColor, 0) else defaultTint
        val radius = a.getDimension(R.styleable.SkeuoButton_skeuoCornerRadius, Ink.dp(context, 14f))
        a.recycle()
        surface = Skeuo.surfaceOf(context, material, radius, pressable = true, tint = tint)
        background = surface
        press = Skeuo.press(this) { surface.fraction = it; invalidate() }
        val ink = Skeuo.inkOn(context, material, tint)
        setTextColor(ink)
        Skeuo.emboss(this, ink)
        TextViewCompat.setCompoundDrawableTintList(this, ColorStateList.valueOf(ink))
        compoundDrawablePadding = Ink.px(context, 8f)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        paint.isFakeBoldText = true
        gravity = Gravity.CENTER
        isClickable = true
        isFocusable = true
        minHeight = Ink.px(context, Skeuo.TOP + Skeuo.BOTTOM + 50f)
        Skeuo.padInside(this, intArrayOf(Ink.px(context, 22f), 0, Ink.px(context, 22f), 0))
        ready = true
        applyEnabled()
    }

    /** The label goes down with the face. */
    override fun onDraw(canvas: Canvas) {
        val save = canvas.save()
        canvas.translate(0f, drop * surface.fraction)
        super.onDraw(canvas)
        canvas.restoreToCount(save)
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        press.setPressed(pressed && isEnabled)
    }

    override fun performClick(): Boolean {
        Feedback.click(this)
        Feedback.tap(this)
        return super.performClick()
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        if (ready) applyEnabled()
    }

    private fun applyEnabled() {
        alpha = if (isEnabled) 1f else 0.5f
    }

    override fun onDetachedFromWindow() {
        press.reset()
        super.onDetachedFromWindow()
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.Button"
}

/**
 * A physical icon button: a rounded tile (or, with `app:skeuoRound`, a round knob) of any material
 * holding an icon in that material's ink. 56dp face by default. Set `android:contentDescription`.
 */
open class SkeuoIconButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defaultMaterial: SkeuoMaterial = SkeuoMaterial.LEATHER,
    defaultSizeDp: Float = 56f,
    defaultRound: Boolean = false,
) : AppCompatImageView(context, attrs, defStyleAttr) {

    val material: SkeuoMaterial
    private val surface: SoftSurfaceDrawable
    private val press: PressFeel
    private val faceSize: Float
    private val drop = Ink.dp(context, 1.5f)
    private var ready = false

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.SkeuoIconButton, defStyleAttr, 0)
        a.getDrawable(R.styleable.SkeuoIconButton_skeuoIcon)?.let { setImageDrawable(it) }
        material = materialOf(a.getInt(R.styleable.SkeuoIconButton_skeuoMaterial, -1), defaultMaterial)
        val tint = if (a.hasValue(R.styleable.SkeuoIconButton_skeuoColor)) a.getColor(R.styleable.SkeuoIconButton_skeuoColor, 0) else null
        faceSize = a.getDimension(R.styleable.SkeuoIconButton_skeuoSize, Ink.dp(context, defaultSizeDp))
        val round = a.getBoolean(R.styleable.SkeuoIconButton_skeuoRound, defaultRound)
        val enabled = a.getBoolean(R.styleable.SkeuoIconButton_android_enabled, true)
        a.recycle()
        surface = Skeuo.surfaceOf(context, material, if (round) faceSize else Ink.dp(context, 14f), pressable = true,
            stitched = material == SkeuoMaterial.LEATHER && !round, tint = tint)
        background = surface
        press = Skeuo.press(this) { surface.fraction = it; invalidate() }
        setColorFilter(Skeuo.inkOn(context, material, tint))
        scaleType = ScaleType.CENTER
        isClickable = true
        isFocusable = true
        ready = true
        isEnabled = enabled
        applyEnabled()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = (faceSize + Ink.dp(context, Skeuo.SIDE * 2) + 0.5f).toInt()
        val h = (faceSize + Ink.dp(context, Skeuo.TOP + Skeuo.BOTTOM) + 0.5f).toInt()
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(h, heightMeasureSpec))
    }

    /** The icon sits on the face (more room below it than above) and goes down with it. */
    override fun onDraw(canvas: Canvas) {
        val shift = (Ink.dp(context, Skeuo.TOP) - Ink.dp(context, Skeuo.BOTTOM)) / 2f + drop * surface.fraction
        val save = canvas.save()
        canvas.translate(0f, shift)
        super.onDraw(canvas)
        canvas.restoreToCount(save)
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        press.setPressed(pressed && isEnabled)
    }

    override fun performClick(): Boolean {
        Feedback.click(this)
        Feedback.tap(this)
        return super.performClick()
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        if (ready) applyEnabled()
    }

    private fun applyEnabled() {
        alpha = if (isEnabled) 1f else 0.5f
    }

    override fun onDetachedFromWindow() {
        press.reset()
        super.onDetachedFromWindow()
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.ImageButton"
}

/**
 * A physical card: paper by default (a note), or leather (stitched), wood, metal or glass.
 * `app:skeuoPin` pins it with a red push pin; paper gets a lifted, shadowed bottom-right corner.
 * `app:skeuoInset` makes a recessed tray instead; `app:skeuoColor` tints paper (a yellow sticky
 * note). Padding is the content padding.
 */
open class SkeuoCard @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defaultMaterial: SkeuoMaterial = SkeuoMaterial.PAPER,
) : FrameLayout(context, attrs, defStyleAttr) {

    val material: SkeuoMaterial
    val surface: SoftSurfaceDrawable
    private val pin: Boolean
    private val press = Skeuo.press(this) { surface.fraction = it }
    private val pinHead = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pinShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Ink.withAlpha(Color.BLACK, 0.35f) }
    private val curl = Paint(Paint.ANTI_ALIAS_FLAG)
    private val curlPath = Path()

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.SkeuoCard, defStyleAttr, 0)
        material = materialOf(a.getInt(R.styleable.SkeuoCard_skeuoMaterial, -1), defaultMaterial)
        val radius = a.getDimension(R.styleable.SkeuoCard_skeuoCornerRadius, Ink.dp(context, if (material == SkeuoMaterial.PAPER) 6f else 18f))
        pin = a.getBoolean(R.styleable.SkeuoCard_skeuoPin, false)
        val inset = a.getBoolean(R.styleable.SkeuoCard_skeuoInset, false)
        val tint = if (a.hasValue(R.styleable.SkeuoCard_skeuoColor)) a.getColor(R.styleable.SkeuoCard_skeuoColor, 0) else null
        a.recycle()
        surface = Skeuo.surfaceOf(context, material, radius, pressable = true, inset = inset, tint = tint)
        background = surface
        Skeuo.padInside(this, Skeuo.userPadding(this))
        setWillNotDraw(false)
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        val face = surface.faceRect
        if (face.isEmpty) return
        if (material == SkeuoMaterial.PAPER) {
            // The bottom-right corner lifts off the board: a fold with a soft shade under it.
            val s = Ink.dp(context, 18f)
            curlPath.reset()
            curlPath.moveTo(face.right - s, face.bottom)
            curlPath.lineTo(face.right, face.bottom - s)
            curlPath.lineTo(face.right, face.bottom)
            curlPath.close()
            curl.shader = LinearGradient(face.right - s, face.bottom - s, face.right, face.bottom,
                Ink.withAlpha(Color.BLACK, 0.0f), Ink.withAlpha(Color.BLACK, 0.22f), Shader.TileMode.CLAMP)
            canvas.drawPath(curlPath, curl)
        }
        if (pin) {
            val cx = face.left + Ink.dp(context, 22f)
            val cy = face.top + Ink.dp(context, 4f)
            val r = Ink.dp(context, 8f)
            canvas.drawCircle(cx + Ink.dp(context, 2.5f), cy + Ink.dp(context, 3.5f), r, pinShadow)
            pinHead.shader = RadialGradient(cx - r * 0.35f, cy - r * 0.35f, r * 1.3f,
                intArrayOf(0xFFFF8A80.toInt(), 0xFFD32F2F.toInt(), 0xFF7F0000.toInt()), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, r, pinHead)
        }
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        press.setPressed(pressed && isClickable && isEnabled)
    }

    override fun performClick(): Boolean {
        Feedback.click(this)
        return super.performClick()
    }

    override fun onDetachedFromWindow() {
        press.reset()
        super.onDetachedFromWindow()
    }

    /** Ink for text on this card's material. */
    @ColorInt fun ink(): Int = Skeuo.inkOn(context, material)
}
