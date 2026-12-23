package com.styleuikit.clay

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Paint
import android.text.TextPaint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Checkable
import android.widget.FrameLayout
import androidx.annotation.ColorInt
import androidx.appcompat.widget.AppCompatImageView
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.widget.TextViewCompat
import com.styleuikit.core.Feedback
import com.styleuikit.core.Ink
import com.styleuikit.core.SoftSurfaceDrawable
import com.styleuikit.core.R as CoreR

/**
 * A clay card: an inflated rounded panel (`app:clayColor`, surface by default) with a soft drop
 * shadow. Its padding is the content padding: the shadow room is added on top. Clickable cards
 * squash and bounce back; `app:clayFloat` makes the card bob gently.
 */
open class ClayCard @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    val surface: SoftSurfaceDrawable
    val depth: Clay.Depth
    private val press = Clay.press(this) { surface.fraction = it }
    // False while the base constructor runs: android:enabled is applied before this class is ready.
    private var ready = false

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.ClayCard, defStyleAttr, 0)
        val fill = a.getColor(R.styleable.ClayCard_clayColor, Clay.surface(context))
        depth = Clay.Depth.entries[a.getInt(R.styleable.ClayCard_clayDepth, Clay.Depth.MEDIUM.ordinal)]
        val radius = a.getDimension(R.styleable.ClayCard_clayCornerRadius, Ink.dp(context, 28f))
        val float = a.getBoolean(R.styleable.ClayCard_clayFloat, false)
        a.recycle()
        surface = Clay.surfaceOf(context, fill, depth, radius, pressable = true)
        background = surface
        Clay.padInside(this, depth, Clay.userPadding(this))
        if (float) ClayFloat.attach(this)
        ready = true
        applyEnabled()
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        press.setPressed(pressed && isClickable && isEnabled)
    }

    override fun performClick(): Boolean {
        ClayFloat.of(this)?.play()
        return super.performClick()
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        if (ready) applyEnabled()
    }

    private fun applyEnabled() {
        surface.shadowAlpha = if (isEnabled) 1f else 0.4f
    }

    override fun onDetachedFromWindow() {
        press.reset()
        super.onDetachedFromWindow()
    }
}

/**
 * A clay button: a pill that squashes while held and bounces back. `accent` (default) is the
 * screen's main action; `soft` is clay of the surface colour with accent ink. `app:clayColor`
 * gives any fill; the label gets an ink that reads on it.
 */
class ClayButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defaultSoft: Boolean = false,
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private val surface: SoftSurfaceDrawable
    private val press: com.styleuikit.core.PressFeel
    private var ready = false

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.ClayButton, defStyleAttr, 0)
        val soft = a.getInt(R.styleable.ClayButton_clayVariant, if (defaultSoft) 1 else 0) == 1
        val fill = a.getColor(R.styleable.ClayButton_clayColor, if (soft) Clay.surface(context) else Clay.accent(context))
        a.recycle()
        val depth = Clay.Depth.SMALL
        surface = Clay.surfaceOf(context, fill, depth, Ink.dp(context, 999f), pressable = true)
        background = surface
        press = Clay.press(this) { surface.fraction = it }
        val ink = if (fill == Clay.surface(context)) Clay.accentInk(context) else Clay.inkOn(context, fill)
        setTextColor(ink)
        TextViewCompat.setCompoundDrawableTintList(this, ColorStateList.valueOf(ink))
        compoundDrawablePadding = Ink.px(context, 8f)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        paint.isFakeBoldText = true
        gravity = Gravity.CENTER
        isClickable = true
        isFocusable = true
        minHeight = Ink.px(context, depth.top + depth.bottom + 52f)
        Clay.padInside(this, depth, intArrayOf(Ink.px(context, 24f), 0, Ink.px(context, 24f), 0))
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
        surface.shadowAlpha = if (isEnabled) 1f else 0.4f
        alpha = if (isEnabled) 1f else 0.55f
    }

    override fun onDetachedFromWindow() {
        press.reset()
        super.onDetachedFromWindow()
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.Button"
}

/**
 * A clay icon button: a rounded tile (56dp face) holding an icon. `app:clayInk` colours the icon
 * (the accent by default); `app:clayColor` fills the tile. Set `android:contentDescription`.
 */
open class ClayIconButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defaultFill: Int? = null,
    defaultSizeDp: Float = 56f,
    private val round: Boolean = false,
    private val depth: Clay.Depth = Clay.Depth.SMALL,
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private var surface: SoftSurfaceDrawable
    private val press: com.styleuikit.core.PressFeel
    private val faceSize: Float
    private var ready = false

    /** The tile's fill. */
    @ColorInt var color: Int = 0
        set(value) {
            field = value
            if (!ready) return
            surface = build(value)
            background = surface
            if (!hasInk) setColorFilter(if (value == Clay.surface(context)) Clay.accentInk(context) else Clay.inkOn(context, value))
        }

    /** The icon's colour. */
    @ColorInt var ink: Int = 0
        set(value) {
            field = value
            hasInk = true
            setColorFilter(value)
        }
    private var hasInk = false

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.ClayIconButton, defStyleAttr, 0)
        a.getDrawable(R.styleable.ClayIconButton_clayIcon)?.let { setImageDrawable(it) }
        val fill = a.getColor(R.styleable.ClayIconButton_clayColor, defaultFill ?: Clay.surface(context))
        faceSize = a.getDimension(R.styleable.ClayIconButton_claySize, Ink.dp(context, defaultSizeDp))
        val float = a.getBoolean(R.styleable.ClayIconButton_clayFloat, false)
        if (a.hasValue(R.styleable.ClayIconButton_clayInk)) ink = a.getColor(R.styleable.ClayIconButton_clayInk, 0)
        val enabled = a.getBoolean(R.styleable.ClayIconButton_android_enabled, true)
        a.recycle()
        surface = build(fill)
        background = surface
        press = Clay.press(this) { surface.fraction = it }
        scaleType = ScaleType.CENTER
        isClickable = true
        isFocusable = true
        if (float) ClayFloat.attach(this)
        ready = true
        color = fill
        isEnabled = enabled
        applyEnabled()
    }

    private fun build(fill: Int) =
        Clay.surfaceOf(context, fill, depth, if (round) faceSize else Ink.dp(context, 18f), pressable = true)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = (faceSize + Ink.dp(context, depth.side) * 2 + 0.5f).toInt()
        val h = (faceSize + Ink.dp(context, depth.top + depth.bottom) + 0.5f).toInt()
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(h, heightMeasureSpec))
    }

    /** The icon sits on the face, not in the middle of the view (more room below for the shadow). */
    override fun onDraw(canvas: Canvas) {
        val shift = (Ink.dp(context, depth.top) - Ink.dp(context, depth.bottom)) / 2f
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
        Feedback.tap(this)
        ClayFloat.of(this)?.play()
        return super.performClick()
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        if (ready) applyEnabled()
    }

    private fun applyEnabled() {
        surface.shadowAlpha = if (isEnabled) 1f else 0.4f
        imageAlpha = if (isEnabled) 255 else (255 * Ink.DISABLED).toInt()
    }

    override fun onDetachedFromWindow() {
        press.reset()
        super.onDetachedFromWindow()
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.ImageButton"
}

/** The clay FAB: an inflated accent circle (64dp) with a plus, and a wide soft shadow. */
class ClayFab @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : ClayIconButton(context, attrs, defStyleAttr, Clay.accent(context), 64f, round = true, depth = Clay.Depth.MEDIUM) {
    init {
        if (drawable == null) setImageResource(CoreR.drawable.ui_ic_plus)
    }
}

/**
 * A clay chip: a small pastel pill (`app:clayColor`, ink `app:clayInk`). Tapping checks it: it fills
 * with `app:clayCheckedColor` (the accent) and bounces. 48dp tall for touch.
 */
class ClayChip @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AppCompatTextView(context, attrs, defStyleAttr), Checkable {

    private val fill: Int
    private val fillInk: Int
    private val checkedFill: Int
    private val depth = Clay.Depth.SMALL
    private var surface: SoftSurfaceDrawable
    private val press: com.styleuikit.core.PressFeel
    private var checked = false

    var onCheckedChange: ((ClayChip, Boolean) -> Unit)? = null

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.ClayChip, defStyleAttr, 0)
        fill = a.getColor(R.styleable.ClayChip_clayColor, context.getColor(R.color.clay_blue))
        fillInk = a.getColor(R.styleable.ClayChip_clayInk, Clay.inkOn(context, fill))
        checkedFill = a.getColor(R.styleable.ClayChip_clayCheckedColor, Clay.accent(context))
        a.recycle()
        surface = build()
        background = surface
        press = Clay.press(this) { surface.fraction = it }
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        paint.isFakeBoldText = true
        gravity = Gravity.CENTER
        isClickable = true
        isFocusable = true
        minHeight = Ink.px(context, depth.top + depth.bottom + 36f)
        Clay.padInside(this, depth, intArrayOf(Ink.px(context, 16f), 0, Ink.px(context, 16f), 0))
        applyInk()
    }

    private fun build() = Clay.surfaceOf(context, if (checked) checkedFill else fill, depth, Ink.dp(context, 999f), pressable = true)

    private fun applyInk() = setTextColor(if (checked) Ink.inkOn(checkedFill) else fillInk)

    override fun isChecked() = checked

    override fun setChecked(checked: Boolean) {
        if (checked == this.checked) return
        this.checked = checked
        surface = build()
        background = surface
        applyInk()
        onCheckedChange?.invoke(this, checked)
    }

    override fun toggle() { isChecked = !checked }

    override fun performClick(): Boolean {
        toggle()
        Feedback.toggle(this, checked)
        return super.performClick()
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        press.setPressed(pressed && isEnabled)
    }

    override fun onDetachedFromWindow() {
        press.reset()
        super.onDetachedFromWindow()
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.CheckBox"

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.isCheckable = true
        info.isChecked = checked
    }
}

/** A raised clay badge: a small danger pill with a count (99+ past 99). Read out as "N new". */
class ClayBadge @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val fill: Int
    private val face = Ink.dp(context, 22f)
    private val side = Ink.dp(context, Clay.MINI_SIDE)
    private val top = Ink.dp(context, Clay.MINI_TOP)
    private val bottom = Ink.dp(context, Clay.MINI_BOTTOM)
    private val surface: SoftSurfaceDrawable
    private val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = Ink.sp(context, 12f)
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }

    var count = 0
        set(value) {
            field = value.coerceAtLeast(0)
            contentDescription = resources.getQuantityString(R.plurals.clay_badge_desc, field, field)
            requestLayout()
            invalidate()
        }

    private val label: String
        get() = if (count > 99) context.getString(R.string.clay_badge_many) else count.toString()

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.ClayBadge, defStyleAttr, 0)
        fill = a.getColor(R.styleable.ClayBadge_clayColor, Clay.danger(context))
        count = a.getInt(R.styleable.ClayBadge_clayCount, 0)
        a.recycle()
        text.color = Ink.inkOn(fill)
        // A badge is small: its own light shadow, not a full clay depth.
        surface = Clay.mini(context, fill, face)
        background = surface
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = maxOf(face, text.measureText(label) + Ink.dp(context, 14f)) + side * 2
        val h = face + top + bottom
        setMeasuredDimension(resolveSize(w.toInt(), widthMeasureSpec), resolveSize(h.toInt(), heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val cy = top + face / 2 - (text.descent() + text.ascent()) / 2
        canvas.drawText(label, width / 2f, cy, text)
    }
}

/**
 * A clay avatar: an inflated pastel circle with one or two letters (`android:text`), in the ink of
 * its hue. 56dp face by default (`app:claySize`). Set `android:contentDescription` to the name.
 */
class ClayAvatar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val depth = Clay.Depth.SMALL
    private val faceSize: Float
    private val letters: String
    private val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.ClayAvatar, defStyleAttr, 0)
        letters = a.getString(R.styleable.ClayAvatar_android_text).orEmpty().take(2).uppercase()
        val fill = a.getColor(R.styleable.ClayAvatar_clayColor, context.getColor(R.color.clay_purple))
        text.color = a.getColor(R.styleable.ClayAvatar_clayInk, Clay.inkOn(context, fill))
        faceSize = a.getDimension(R.styleable.ClayAvatar_claySize, Ink.dp(context, 56f))
        a.recycle()
        text.textSize = faceSize * 0.38f
        background = Clay.surfaceOf(context, fill, depth, faceSize)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = (faceSize + Ink.dp(context, depth.side) * 2 + 0.5f).toInt()
        val h = (faceSize + Ink.dp(context, depth.top + depth.bottom) + 0.5f).toInt()
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(h, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val cy = Ink.dp(context, depth.top) + faceSize / 2 - (text.descent() + text.ascent()) / 2
        canvas.drawText(letters, width / 2f, cy, text)
    }
}
