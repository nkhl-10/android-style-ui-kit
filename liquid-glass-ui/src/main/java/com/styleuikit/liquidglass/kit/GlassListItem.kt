package com.styleuikit.liquidglass.kit

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.res.use
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import com.styleuikit.liquidglass.R

/**
 * One row of a list: leading icon in a tinted circle, title and optional subtitle, optional
 * trailing text and chevron. 64dp tall with a pressed ripple.
 *
 * Any child declared inside it in XML (a [GlassSwitch], a [GlassBadge]) is placed at the end, so a
 * settings row needs no layout of its own. Meant to sit in a [com.styleuikit.liquidglass.GlassCard]
 * with [GlassDivider]s, or as a RecyclerView item.
 */
open class GlassListItem @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val leading = AppCompatImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isVisible = false
    }
    private val titleView = GlassTextView(context).apply {
        role = GlassTextView.Role.BODY
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
    }
    private val subtitleView = GlassTextView(context).apply {
        role = GlassTextView.Role.CAPTION
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        isVisible = false
    }
    private val trailingView = GlassTextView(context).apply {
        role = GlassTextView.Role.LABEL
        muted = true
        isVisible = false
    }
    private val chevron = AppCompatImageView(context).apply {
        setImageDrawable(Kit.icon(context, R.drawable.lg_ic_chevron_right, Kit.muted(context)))
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isVisible = false
    }

    var title: CharSequence?
        get() = titleView.text
        set(value) {
            titleView.text = value
        }

    var subtitle: CharSequence?
        get() = subtitleView.text
        set(value) {
            subtitleView.text = value
            subtitleView.isVisible = !value.isNullOrEmpty()
        }

    var trailingText: CharSequence?
        get() = trailingView.text
        set(value) {
            trailingView.text = value
            trailingView.isVisible = !value.isNullOrEmpty()
        }

    var showChevron: Boolean
        get() = chevron.isVisible
        set(value) {
            chevron.isVisible = value
        }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = Kit.px(context, 64f)
        setPaddingRelative(Kit.px(context, 16f), Kit.px(context, 10f), Kit.px(context, 12f), Kit.px(context, 10f))
        foreground = Kit.ripple(context, ColorDrawable(Color.WHITE))

        val circle = Kit.px(context, 40f)
        addView(leading, LayoutParams(circle, circle).apply { marginEnd = Kit.px(context, 14f) })
        val texts = LinearLayout(context).apply { orientation = VERTICAL }
        texts.addView(titleView)
        texts.addView(subtitleView)
        addView(texts, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        addView(trailingView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            marginStart = Kit.px(context, 12f)
        })
        val chev = Kit.px(context, 20f)
        addView(chevron, LayoutParams(chev, chev).apply { marginStart = Kit.px(context, 4f) })

        context.obtainStyledAttributes(attrs, R.styleable.GlassListItem).use { a ->
            title = a.getText(R.styleable.GlassListItem_lgTitle)
            subtitle = a.getText(R.styleable.GlassListItem_lgSubtitle)
            trailingText = a.getText(R.styleable.GlassListItem_lgTrailingText)
            showChevron = a.getBoolean(R.styleable.GlassListItem_lgShowChevron, false)
            val icon = a.getResourceId(R.styleable.GlassListItem_lgLeadingIcon, 0)
            if (icon != 0) setIcon(icon)
        }
    }

    /** XML children land after the built-in views; keep the chevron last, after them. */
    override fun onFinishInflate() {
        super.onFinishInflate()
        if (indexOfChild(chevron) != childCount - 1) {
            removeView(chevron)
            addView(chevron)
        }
    }

    /** Leading icon in a tinted circle; 0 removes it. [tint] defaults to the accent. */
    @JvmOverloads
    fun setIcon(@DrawableRes icon: Int, tint: Int = Kit.accent(context)) {
        leading.isVisible = icon != 0
        if (icon == 0) return
        leading.background = Kit.oval(ColorUtils.setAlphaComponent(tint, 0x24))
        leading.setImageDrawable(
            Kit.icon(context, icon, Kit.readableOn(tint, if (Kit.isDark(context)) Color.BLACK else Color.WHITE)),
        )
    }
}
