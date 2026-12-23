package com.styleuikit.liquidglass.kit

import android.content.Context
import android.graphics.Color
import android.text.TextUtils
import android.util.AttributeSet
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.res.use
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import com.styleuikit.liquidglass.GlassCard
import com.styleuikit.liquidglass.R

/**
 * A tile for a grid: icon in a tinted circle, title and an optional line under it, on a real
 * frosted [GlassCard]. Lay several out in a [GlassGrid], or use one as a RecyclerView item.
 */
open class GlassGridItem @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : GlassCard(context, attrs, defStyleAttr) {

    private val iconView = AppCompatImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isVisible = false
    }
    private val titleView = GlassTextView(context).apply {
        role = GlassTextView.Role.LABEL
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
    }
    private val subtitleView = GlassTextView(context).apply {
        role = GlassTextView.Role.CAPTION
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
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

    init {
        orientation = VERTICAL
        val pad = Kit.px(context, 16f)
        setPadding(pad, pad, pad, pad)
        minimumHeight = Kit.px(context, 120f)
        foreground = Kit.ripple(context, Kit.rounded(Color.WHITE, glassCornerRadius))

        val circle = Kit.px(context, 40f)
        addView(iconView, LayoutParams(circle, circle).apply { bottomMargin = Kit.px(context, 12f) })
        addView(titleView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(subtitleView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = Kit.px(context, 2f)
        })

        context.obtainStyledAttributes(attrs, R.styleable.GlassGridItem).use { a ->
            title = a.getText(R.styleable.GlassGridItem_lgTitle)
            subtitle = a.getText(R.styleable.GlassGridItem_lgSubtitle)
            val icon = a.getResourceId(R.styleable.GlassGridItem_lgLeadingIcon, 0)
            if (icon != 0) setIcon(icon)
        }
    }

    @JvmOverloads
    fun setIcon(@DrawableRes icon: Int, tint: Int = Kit.accent(context)) {
        iconView.isVisible = icon != 0
        if (icon == 0) return
        iconView.background = Kit.oval(ColorUtils.setAlphaComponent(tint, 0x24))
        iconView.setImageDrawable(
            Kit.icon(context, icon, Kit.readableOn(tint, if (Kit.isDark(context)) Color.BLACK else Color.WHITE)),
        )
    }
}
