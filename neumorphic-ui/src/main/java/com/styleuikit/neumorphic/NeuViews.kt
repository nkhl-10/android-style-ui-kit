package com.styleuikit.neumorphic

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import androidx.appcompat.widget.AppCompatImageView
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.widget.TextViewCompat
import com.styleuikit.core.Feedback
import com.styleuikit.core.Ink
import com.styleuikit.core.PressFeel
import com.styleuikit.core.SoftSurfaceDrawable
import com.styleuikit.core.R as CoreR

/**
 * A neumorphic container: raised (default), inset, flat, convex or combined (`app:neuShape`), at a
 * small, medium or large depth. Its padding is the content padding: the shadow margin is added on
 * top. Clickable cards push in while held.
 */
open class NeumorphicCard @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defaultDepth: Neu.Depth = Neu.Depth.MEDIUM,
    defaultRadiusDp: Float = 20f,
) : FrameLayout(context, attrs, defStyleAttr) {

    val surface: SoftSurfaceDrawable
    val shape: Neu.Shape
    val depth: Neu.Depth
    private val press = PressFeel(this) { surface.fraction = it }.apply { sinkDp = 0f }
    // False while the base constructor runs: android:enabled is applied before this class is ready.
    private var ready = false

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.NeumorphicCard, defStyleAttr, 0)
        shape = Neu.Shape.entries[a.getInt(R.styleable.NeumorphicCard_neuShape, 0)]
        depth = Neu.Depth.entries[a.getInt(R.styleable.NeumorphicCard_neuDepth, defaultDepth.ordinal)]
        val radius = a.getDimension(R.styleable.NeumorphicCard_neuCornerRadius, Ink.dp(context, defaultRadiusDp))
        val accent = a.getBoolean(R.styleable.NeumorphicCard_neuAccent, false)
        a.recycle()
        surface = if (accent) Neu.accentSurface(context, depth, radius)
            else Neu.surfaceOf(context, shape, depth, radius, pressable = false)
        background = surface
        Neu.padInside(this, Ink.dp(context, depth.margin), Neu.userPadding(this))
        ready = true
        applyEnabled()
    }

    override fun setOnClickListener(l: OnClickListener?) {
        super.setOnClickListener(l)
        if (l != null && surface.pressed == null && shape != Neu.Shape.INSET) surface.pressed = Neu.inset(context, depth)
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        press.setPressed(pressed && isClickable && isEnabled)
    }


    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        if (ready) applyEnabled()
    }

    private fun applyEnabled() {
        surface.shadowAlpha = if (isEnabled) 1f else 0.45f
    }

    override fun onDetachedFromWindow() {
        press.reset()
        super.onDetachedFromWindow()
    }
}

/** A large raised panel: the base that inset controls sit in (settings, a dashboard tile). */
class NeumorphicPanel @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : NeumorphicCard(context, attrs, defStyleAttr, Neu.Depth.LARGE, 28f)

/**
 * A neumorphic button: raised, and pushed into the surface while held (the shadows move inside;
 * the label stays put). `app:neuAccent` gives the screen's main action an accent face. 52dp face.
 */
class NeumorphicButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defaultAccent: Boolean = false,
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private val surface: SoftSurfaceDrawable
    private val press: PressFeel
    // False while the base constructor runs: android:enabled is applied before this class is ready.
    private var ready = false

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.NeumorphicButton, defStyleAttr, 0)
        val accent = a.getBoolean(R.styleable.NeumorphicButton_neuAccent, defaultAccent)
        val radius = a.getDimension(R.styleable.NeumorphicButton_neuCornerRadius, Ink.dp(context, 26f))
        a.recycle()
        val depth = Neu.Depth.SMALL
        surface = if (accent) Neu.accentSurface(context, depth, radius)
            else Neu.surfaceOf(context, Neu.Shape.RAISED, depth, radius, pressable = true)
        background = surface
        press = PressFeel(this) { surface.fraction = it }.apply { sinkDp = 0.8f }
        val ink = if (accent) Ink.inkOn(Neu.accent(context)) else Neu.accentInk(context)
        setTextColor(ink)
        TextViewCompat.setCompoundDrawableTintList(this, ColorStateList.valueOf(ink))
        compoundDrawablePadding = Ink.px(context, 8f)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        paint.isFakeBoldText = true
        gravity = Gravity.CENTER
        isClickable = true
        isFocusable = true
        val m = Ink.dp(context, depth.margin)
        minHeight = (m * 2 + Ink.dp(context, 52f)).toInt()
        Neu.padInside(this, m, intArrayOf(Ink.px(context, 24f), 0, Ink.px(context, 24f), 0))
        ready = true
        applyEnabled()
    }


    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        press.setPressed(pressed && isEnabled)
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        if (ready) applyEnabled()
    }

    private fun applyEnabled() {
        surface.shadowAlpha = if (isEnabled) 1f else 0.45f
        alpha = if (isEnabled) 1f else 0.6f
    }

    override fun onDetachedFromWindow() {
        press.reset()
        super.onDetachedFromWindow()
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.Button"
}

/**
 * A round neumorphic icon button (56dp face by default). Held, it goes in; `app:neuPinned` keeps it
 * in with the icon in the accent, for the current item or a toggle that is on. `app:neuAccent`
 * gives it an accent face. Set `android:contentDescription`.
 */
open class NeumorphicIconButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defaultAccent: Boolean = false,
    defaultSizeDp: Float = 56f,
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private val surface: SoftSurfaceDrawable
    private val press: PressFeel
    private val accent: Boolean
    private val faceSize: Float
    private val depth = Neu.Depth.SMALL

    // False while the base constructor runs: android:enabled is applied before this class is ready.
    private var ready = false

    var pinned = false
        set(value) {
            field = value
            applyInk()
            press.setPressed(false)
            surface.fraction = if (value) 1f else 0f
        }

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.NeumorphicIconButton, defStyleAttr, 0)
        a.getDrawable(R.styleable.NeumorphicIconButton_neuIcon)?.let { setImageDrawable(it) }
        accent = a.getBoolean(R.styleable.NeumorphicIconButton_neuAccent, defaultAccent)
        faceSize = a.getDimension(R.styleable.NeumorphicIconButton_neuSize, Ink.dp(context, defaultSizeDp))
        val pin = a.getBoolean(R.styleable.NeumorphicIconButton_neuPinned, false)
        val enabled = a.getBoolean(R.styleable.NeumorphicIconButton_android_enabled, true)
        a.recycle()
        surface = if (accent) Neu.accentSurface(context, depth, faceSize)
            else Neu.surfaceOf(context, Neu.Shape.RAISED, depth, faceSize, pressable = true)
        background = surface
        press = PressFeel(this) { if (!pinned) surface.fraction = it }.apply { sinkDp = 0f }
        scaleType = ScaleType.CENTER
        isClickable = true
        isFocusable = true
        ready = true
        pinned = pin
        isEnabled = enabled
        applyEnabled()
    }

    private fun applyInk() {
        setColorFilter(when {
            accent -> Ink.inkOn(Neu.accent(context))
            pinned -> Neu.accentInk(context)
            else -> Neu.muted(context)
        })
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = (faceSize + Ink.dp(context, depth.margin) * 2 + 0.5f).toInt()
        setMeasuredDimension(resolveSize(size, widthMeasureSpec), resolveSize(size, heightMeasureSpec))
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        press.setPressed(pressed && isEnabled)
    }

    override fun performClick(): Boolean {
        Feedback.tap(this)
        return super.performClick()
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        if (ready) applyEnabled()
    }

    private fun applyEnabled() {
        surface.shadowAlpha = if (isEnabled) 1f else 0.45f
        imageAlpha = if (isEnabled) 255 else (255 * Ink.DISABLED).toInt()
    }

    override fun onDetachedFromWindow() {
        press.reset()
        if (pinned) surface.fraction = 1f
        super.onDetachedFromWindow()
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.ImageButton"
}

/** The neumorphic FAB: a 64dp accent circle that glows in its own colour, with a plus. */
class NeumorphicFab @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : NeumorphicIconButton(context, attrs, defStyleAttr, defaultAccent = true, defaultSizeDp = 64f) {
    init {
        if (drawable == null) setImageResource(CoreR.drawable.ui_ic_plus)
    }
}
