package com.styleuikit.liquidglass

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import androidx.core.content.res.use

/**
 * A readout card made of frosted glass: [GlassBar] with the card look already set.
 *
 * Hosts were spelling the same card out by hand on every camera overlay - corner radius, tint and
 * edge repeated on each one - and the copies drifted: two different tints were in use for what is
 * meant to be one surface. The defaults live here instead, so a card is a card wherever it appears
 * and an overlay only says what is different about it.
 *
 * The look comes from theme tokens, never from a host's palette, so the library carries no app's
 * brand: `lgCornerRadius` for the shape, `lgColorGlassSurface` for the tint, and [GlassBorder]
 * for the lit rim - the same values the glass buttons and chips read, which is what makes a card
 * and a button look like the same material. Any of it can still be overridden per
 * card with `app:glassCornerRadius`, `app:glassTint` or `app:glassEdge`.
 *
 * Unlike a button this is not a control: it stays non-clickable unless the layout says otherwise,
 * so a screen reader reads it as the status text it is rather than announcing it as actionable.
 */
open class GlassCard @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : GlassBar(context, attrs, defStyleAttr) {

    init {
        // GlassBar's own init has already applied the bar defaults and any app:glass* the layout
        // set. Only fill in what the layout left unsaid, so an explicit override is never undone.
        var hadRadius = false
        var hadTint = false
        var hadEdge = false
        context.obtainStyledAttributes(attrs, R.styleable.GlassBlurView).use { a ->
            hadRadius = a.hasValue(R.styleable.GlassBlurView_glassCornerRadius)
            hadTint = a.hasValue(R.styleable.GlassBlurView_glassTint)
            hadEdge = a.hasValue(R.styleable.GlassBlurView_glassEdge)
        }

        if (!hadRadius) {
            glass.cornerRadius = GlassTokens.dimen(
                context, R.attr.lgCornerRadius, resources.getDimension(R.dimen.lg_corner_radius),
            )
        }
        if (!hadTint) {
            glass.tintColor = GlassTokens.color(context, R.attr.lgColorGlassSurface)
        }
        // The liquid material draws its own lit rim (GlassRim); the hairline is only for a card
        // that has the material switched off.
        if (!hadEdge && !glass.liquid) {
            glass.edge = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = glass.cornerRadius
                setColor(Color.TRANSPARENT)
                setStroke(
                    GlassTokens.dimen(context, R.attr.lgGlassStrokeWidth, 1f)
                        .toInt().coerceAtLeast(1),
                    GlassTokens.color(context, R.attr.lgColorGlassStroke),
                )
            }
        }
    }
}
