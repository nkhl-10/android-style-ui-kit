package com.styleuikit.liquidglass.kit

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.res.use
import com.styleuikit.liquidglass.R

/**
 * An icon at one of the kit's three sizes (20, 24 or 32dp), tinted from the theme.
 *
 * Pair it with the `lg_ic_*` set ([GlassIcons]): every glyph there is drawn white on a 24dp grid
 * with 2dp round strokes, so the tint here decides the colour and the set stays one visual language.
 * Decorative unless given a contentDescription, so a screen reader does not stop on it for nothing.
 */
open class GlassIcon @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AppCompatImageView(context, attrs, defStyleAttr) {

    enum class Size(internal val dimen: Int) {
        SMALL(R.dimen.lg_icon_sm),
        MEDIUM(R.dimen.lg_icon_md),
        LARGE(R.dimen.lg_icon_lg),
    }

    enum class Tone { ON_GLASS, MUTED, ACCENT }

    private var currentSize = Size.MEDIUM
    private var currentTone = Tone.ON_GLASS

    var iconSize: Size
        get() = currentSize
        set(value) {
            currentSize = value
            requestLayout()
        }

    var tone: Tone
        get() = currentTone
        set(value) {
            currentTone = value
            applyTone()
        }

    init {
        context.obtainStyledAttributes(attrs, R.styleable.GlassIcon).use { a ->
            currentSize = Size.entries[a.getInt(R.styleable.GlassIcon_lgIconSize, Size.MEDIUM.ordinal)]
            currentTone = Tone.entries[a.getInt(R.styleable.GlassIcon_lgIconTone, Tone.ON_GLASS.ordinal)]
        }
        scaleType = ScaleType.FIT_CENTER
        if (contentDescription == null) importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        applyTone()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val s = resources.getDimensionPixelSize(currentSize.dimen)
        setMeasuredDimension(
            resolveSize(s + paddingLeft + paddingRight, widthMeasureSpec),
            resolveSize(s + paddingTop + paddingBottom, heightMeasureSpec),
        )
    }

    private fun applyTone() {
        val c = context
        imageTintList = ColorStateList.valueOf(
            when (currentTone) {
                Tone.ON_GLASS -> Kit.onGlass(c)
                Tone.MUTED -> Kit.muted(c)
                Tone.ACCENT -> Kit.accentInk(c)
            },
        )
    }
}
