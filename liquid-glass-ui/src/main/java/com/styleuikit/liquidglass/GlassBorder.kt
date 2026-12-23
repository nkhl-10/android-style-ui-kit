package com.styleuikit.liquidglass

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.ColorInt

/**
 * Every value of the glass border, in one place: its thickness, and its colours in the light and
 * the dark theme. Change a number here, rebuild, and every glass surface follows - cards, the
 * header and bottom bar, buttons, chips, text fields, dialogs and sheets all draw their border
 * with [GlassRim], and [GlassRim] reads only this.
 *
 * The border is lit from the top left, like a real glass edge:
 *
 * ```
 *   lit ──── side ──── shade
 *    │                   │
 *   side               side
 *    │                   │
 *   shade ── side ──── lit
 * ```
 *
 * Keep all three colours light (white or a pale gray, mostly translucent). A dark colour reads as
 * a drawn outline rather than as glass catching the light.
 *
 * Two ways to change it:
 * - for every app that uses this library: edit the defaults below;
 * - for one app: assign new values before its first screen is created, for example in
 *   `Application.onCreate()`:
 *
 * ```kotlin
 * GlassBorder.widthDp = 1.5f
 * GlassBorder.light = GlassBorder.Colors(lit = 0xFFFFFFFF.toInt(), side = 0x99FFFFFF.toInt(), shade = 0x40CBD5E1)
 * ```
 *
 * Views read the values when they are created, so a change made later shows on the next screen
 * (or after the activity is recreated), not on views already on screen.
 */
object GlassBorder {

    /** The three colours of the border in one theme. ARGB, alpha first: 0x80FFFFFF is 50% white. */
    data class Colors(
        /** Top-left and bottom-right corners, where the light catches the edge. The brightest. */
        @ColorInt val lit: Int,
        /** Along the four sides, between the corners. */
        @ColorInt val side: Int,
        /** Top-right and bottom-left corners, where the edge turns away from the light. The faintest. */
        @ColorInt val shade: Int,
    )

    /** Border thickness in dp. 1dp is a hairline; above 1.5dp it starts to read as a drawn border. */
    @JvmStatic
    var widthDp: Float = 1f

    /**
     * Light theme: white where the light catches, and light grays elsewhere. Pure white alone
     * vanishes where glass sits on white (a chip on a white card), so the sides and the shaded
     * corners carry just enough gray to keep the edge, never a dark one.
     */
    @JvmStatic
    var light: Colors = Colors(
        lit = 0xFFFFFFFF.toInt(),
        side = 0x8CE2E8F0.toInt(),
        shade = 0xA6B8C2D0.toInt(),
    )

    /**
     * Dark theme: the same light border, much dimmer. On dark glass more than ~20% white along a
     * side reads as a drawn gray line; much less and a dark button loses its edge.
     */
    @JvmStatic
    var dark: Colors = Colors(
        lit = 0x99FFFFFF.toInt(),
        side = 0x33FFFFFF,
        shade = 0x1FFFFFFF,
    )

    /** The colours for the theme [context] is in. */
    @JvmStatic
    fun colors(context: Context): Colors {
        val night = context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        return if (night) dark else light
    }

    /** [widthDp] in pixels on [context]'s screen. */
    @JvmStatic
    fun widthPx(context: Context): Float = widthDp * context.resources.displayMetrics.density
}
