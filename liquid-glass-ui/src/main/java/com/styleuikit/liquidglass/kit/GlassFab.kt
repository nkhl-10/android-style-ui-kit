package com.styleuikit.liquidglass.kit

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.OvalShape
import android.util.AttributeSet
import android.view.View
import androidx.core.content.res.use
import androidx.core.graphics.ColorUtils
import androidx.core.widget.ImageViewCompat
import com.styleuikit.liquidglass.GlassIconButton
import com.styleuikit.liquidglass.R

/**
 * A floating action button made of glass: a round pane tinted with the accent, the icon in the
 * accent's own ink, lifted off the page by a soft shadow.
 *
 * - `app:lgFabSize`: `normal` (56dp, the default) or `mini` (48dp - smaller than normal, never
 *   smaller than a touch target).
 * - It floats by default (6dp, see `app:glassElevation`); `app:glassTint` overrides the accent.
 * - Give it an `android:contentDescription`: an icon alone does not say what it does.
 *
 * Press feel, ripple and the liquid rim come with it. [GlassFabMenu] stacks mini ones above it.
 */
open class GlassFab @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : GlassIconButton(context, attrs, defStyleAttr) {

    enum class Size(val dp: Float) { NORMAL(56f), MINI(48f) }

    var size: Size = Size.NORMAL
        set(value) {
            field = value
            requestLayout()
        }

    init {
        background = null
        scaleType = android.widget.ImageView.ScaleType.CENTER
        isClickable = true
        isFocusable = true
        val accent = Kit.accent(context)
        var tinted = false
        var lifted = false
        context.obtainStyledAttributes(attrs, R.styleable.GlassBlurView).use { a ->
            tinted = a.hasValue(R.styleable.GlassBlurView_glassTint)
            lifted = a.hasValue(R.styleable.GlassBlurView_glassElevation)
        }
        context.obtainStyledAttributes(attrs, R.styleable.GlassFab).use { a ->
            size = Size.entries[a.getInt(R.styleable.GlassFab_lgFabSize, 0)]
        }
        // Nearly opaque: the icon's contrast rests on the accent, not on whatever is behind.
        if (!tinted) glassTint = ColorUtils.setAlphaComponent(accent, ACCENT_ALPHA)
        if (!lifted) glass.elevation = Kit.dp(context, ELEVATION_DP)
        if (ImageViewCompat.getImageTintList(this) == null) {
            ImageViewCompat.setImageTintList(this, ColorStateList.valueOf(Kit.inkOn(accent)))
        }
        foreground = RippleDrawable(
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(Color.WHITE, RIPPLE_ALPHA)),
            null,
            ShapeDrawable(OvalShape()),
        )
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val px = Kit.px(context, size.dp)
        setMeasuredDimension(
            View.resolveSize(px, widthMeasureSpec),
            View.resolveSize(px, heightMeasureSpec),
        )
    }

    private companion object {
        const val ACCENT_ALPHA = 0xE0
        const val RIPPLE_ALPHA = 0x3D
        const val ELEVATION_DP = 6f
    }
}
