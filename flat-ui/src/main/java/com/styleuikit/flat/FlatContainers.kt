package com.styleuikit.flat

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import com.styleuikit.core.Ink
import com.styleuikit.core.Motion
import com.styleuikit.core.NavItemView
import com.styleuikit.core.UiNavBar
import com.styleuikit.core.UiToolbar
import com.styleuikit.core.R as CoreR

/**
 * A flat card: a solid surface with rounded corners and no shadow. On a page of the same colour,
 * `app:flatOutlined` adds a hairline so the edge still shows. Clickable cards get a ripple.
 */
class FlatCard @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.FlatCard, defStyleAttr, 0)
        val outlined = a.getBoolean(R.styleable.FlatCard_flatOutlined, false)
        val fill = a.getColor(R.styleable.FlatCard_flatColor, Flat.surface(context))
        a.recycle()
        val radius = Ink.dp(context, Flat.CARD_RADIUS_DP)
        background = Flat.rounded(fill, radius, Flat.divider(context), if (outlined) Ink.px(context, 1f) else 0)
        if (paddingLeft == 0 && paddingTop == 0) {
            val p = Ink.px(context, 16f)
            setPadding(p, p, p, p)
        }
        clipToOutline = true
    }

    override fun setOnClickListener(l: OnClickListener?) {
        super.setOnClickListener(l)
        foreground = if (l != null) {
            Flat.pressable(context, Color.TRANSPARENT, Flat.ink(context), Ink.dp(context, Flat.CARD_RADIUS_DP))
        } else null
    }
}

/**
 * A list row: a coloured icon tile, a title and an optional subtitle, and a chevron when the row
 * leads somewhere. 64dp tall with a subtitle, 56dp without; a divider can close it off.
 */
class FlatListItem @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    val iconView = ImageView(context)
    val titleView = TextView(context)
    val subtitleView = TextView(context)
    private val chevron = ImageView(context)
    private var showDivider = false
    private val dividerPaint = Paint().apply { color = Flat.divider(context) }

    var title: CharSequence?
        get() = titleView.text
        set(value) { titleView.text = value }

    var subtitle: CharSequence?
        get() = subtitleView.text
        set(value) {
            subtitleView.text = value
            subtitleView.visibility = if (value.isNullOrEmpty()) GONE else VISIBLE
        }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setWillNotDraw(false)
        val a = context.obtainStyledAttributes(attrs, R.styleable.FlatListItem, defStyleAttr, 0)
        val icon = a.getDrawable(R.styleable.FlatListItem_flatIcon)
        val color = a.getColor(R.styleable.FlatListItem_flatColor, Flat.primary(context))
        val chevronOn = a.getBoolean(R.styleable.FlatListItem_flatShowChevron, true)
        showDivider = a.getBoolean(R.styleable.FlatListItem_flatShowDivider, false)
        val t = a.getText(R.styleable.FlatListItem_flatTitle)
        val s = a.getText(R.styleable.FlatListItem_flatSubtitle)
        a.recycle()

        val h = Ink.px(context, 16f)
        setPaddingRelative(h, Ink.px(context, 8f), Ink.px(context, 8f), Ink.px(context, 8f))

        if (icon != null) {
            val tile = Ink.px(context, 40f)
            iconView.setImageDrawable(icon)
            iconView.scaleType = ImageView.ScaleType.CENTER
            iconView.background = Flat.oval(Ink.withAlpha(color, if (Flat.isDark(context)) 0.28f else 0.14f))
            iconView.setColorFilter(Ink.readableOn(color, Flat.surface(context), 3.0))
            iconView.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            addView(iconView, LayoutParams(tile, tile).apply { marginEnd = Ink.px(context, 16f) })
        }

        val texts = LinearLayout(context).apply { orientation = VERTICAL }
        titleView.setTextColor(Flat.ink(context))
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        titleView.paint.isFakeBoldText = true
        titleView.maxLines = 1
        titleView.ellipsize = TextUtils.TruncateAt.END
        subtitleView.setTextColor(Flat.muted(context))
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        subtitleView.maxLines = 1
        subtitleView.ellipsize = TextUtils.TruncateAt.END
        texts.addView(titleView)
        texts.addView(subtitleView)
        addView(texts, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        title = t
        subtitle = s

        if (chevronOn) {
            chevron.setImageDrawable(ContextCompat.getDrawable(context, CoreR.drawable.ui_ic_chevron_right))
            chevron.setColorFilter(Flat.muted(context))
            chevron.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            val s24 = Ink.px(context, 24f)
            addView(chevron, LayoutParams(s24, s24).apply { marginStart = Ink.px(context, 8f) })
        }
        minimumHeight = Ink.px(context, if (s.isNullOrEmpty()) 56f else 64f)
        background = Flat.pressable(context, Color.TRANSPARENT, Flat.ink(context), Ink.dp(context, 8f))
        isClickable = true
        isFocusable = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (showDivider) {
            val start = if (iconView.parent != null) iconView.right.toFloat() + Ink.dp(context, 16f) else paddingLeft.toFloat()
            canvas.drawRect(start, height - Ink.dp(context, 1f), width.toFloat(), height.toFloat(), dividerPaint)
        }
    }
}

/**
 * The flat app bar: a solid bar of the primary with white ink (`app:flatOnPrimary`, the default),
 * or the page surface with a divider under it.
 */
class FlatToolbar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToolbar(context, attrs, defStyleAttr) {

    private val onPrimary: Boolean

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.FlatToolbar, defStyleAttr, 0)
        onPrimary = a.getBoolean(R.styleable.FlatToolbar_flatOnPrimary, true)
        a.recycle()
        // An app's own android:background (a rounded box, say) wins over the plain fill.
        if (background == null) setBackgroundColor(if (onPrimary) Flat.primary(context) else Flat.surface(context))
        val p = Ink.px(context, 4f)
        setPaddingRelative(p, 0, p, 0)
        build()
    }

    @ColorInt private fun ink() = if (onPrimary) Flat.onPrimary(context) else Flat.ink(context)

    override fun titleColor(): Int = ink()

    override fun createIconButton(icon: Drawable?, description: CharSequence): View =
        FlatIconButton(context).apply {
            setImageDrawable(icon)
            contentDescription = description
            plainInk = ink()
            plain = true
        }
}

/**
 * Flat bottom navigation: icons with labels on the surface, the current one in the primary with a
 * short bar under it that slides to the new item.
 */
class FlatBottomNav @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiNavBar(context, attrs, defStyleAttr) {

    private val indicator = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Flat.primaryInk(context) }
    private val divider = Paint().apply { color = Flat.divider(context) }
    private var indicatorX = -1f
    private var animator: ValueAnimator? = null

    init {
        setBackgroundColor(Flat.surface(context))
        setWillNotDraw(false)
        // Tall enough for the indicator to sit clear below the label.
        minimumHeight = Ink.px(context, 72f)
        build()
    }

    override fun createItemView(item: Item): View = NavItemView(context, item).apply {
        activeColor = Flat.primaryInk(context)
        inactiveColor = Flat.muted(context)
    }

    private fun centerOf(index: Int): Float {
        val child = getChildAt(index) ?: return -1f
        return child.left + child.width / 2f
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        if (animator?.isRunning != true) indicatorX = centerOf(selectedIndex)
    }

    override fun onSelectionChanged(from: Int, to: Int, animate: Boolean) {
        animator?.cancel()
        val target = centerOf(to)
        if (!animate || !Motion.enabled() || indicatorX < 0f) {
            indicatorX = target
            invalidate()
            return
        }
        animator = ValueAnimator.ofFloat(indicatorX, target).apply {
            duration = Motion.MEDIUM
            interpolator = Motion.STANDARD
            addUpdateListener { indicatorX = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), Ink.dp(context, 1f), divider)
        if (indicatorX >= 0f) {
            val w = Ink.dp(context, 24f)
            val h = Ink.dp(context, 3f)
            val y = height - Ink.dp(context, 5f) - paddingBottom
            canvas.drawRoundRect(indicatorX - w / 2, y - h, indicatorX + w / 2, y, h, h, indicator)
        }
    }
}
