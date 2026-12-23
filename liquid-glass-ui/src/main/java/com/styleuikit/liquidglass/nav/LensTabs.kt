package com.styleuikit.liquidglass.nav

import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.View
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.MaterialColors
import com.google.android.material.tabs.TabLayout
import kotlin.math.min
import com.styleuikit.liquidglass.R

/**
 * A row of categories wearing the bottom bar's capsule, with the bar's lens inside it.
 *
 * The strips on the device profile and the archive are the same control as the navigation
 * bar - one choice at a time, shown as a drop of glass sitting behind it - so they are
 * dressed from one place rather than described twice in two layouts.
 *
 * Two halves, both the bar's:
 *
 *  - the capsule, from [BottomNav.glass]. bg_tab_pill fills with colorSurfaceContainer and
 *    this theme points every container role at neu_page, so the plate was the page colour
 *    on the page and the strip had no body at all;
 *  - the lens, from [LensIndicator] below. Material's own indicator is a flat rectangle
 *    filled with one colour, and next to the bar - where the same selection is a gradient
 *    with a rim and a glow around it - it read as a different control that happened to be
 *    the same shape.
 *
 * The travel is Material's, not [Lens]'s spring: a TabLayout already moves its indicator
 * between tabs, and in `elastic` mode it already stretches along the way and settles, which
 * is the motion the bar's lens was written for. What was missing was that the shape being
 * moved did not look like the bar's. Taking the motion from the host also means the lens
 * keeps up with the strip when the strip itself is scrolled, which a spring driven from tab
 * indices would not.
 */
object LensTabs {

    /** Gives [tabs] the bar's capsule, the bar's lens, and room between the two. */
    fun dress(tabs: TabLayout) {
        // Null source: nothing of the page sits behind the strip to refract, and a null
        // source is a pane without refraction rather than a pane that cannot draw.
        BottomNav.glass(tabs)
        tabs.setSelectedTabIndicator(LensIndicator(tabs))
        /*
         * After the background, not in the layout, and this is not a style choice.
         *
         * View.setBackground asks the drawable for its own padding and applies it. The
         * capsule is an InsetDrawable of NAV_PLATE_DP, so every padding a layout or a style
         * asked for was being overwritten with a flat 6dp - which is why raising it in XML
         * changed nothing at all and the first measurement after the change was identical
         * to the one before it.
         *
         * The numbers, measured off the bar on a 1080x2400 panel rather than guessed:
         *
         *  - vertical. A tab is 48dp and the lens is inset into it, so with only the plate's
         *    own 6dp the capsule was 48dp round a 38dp lens: 5dp of plate, 2 of which the
         *    glow covers. The bar shows 20dp of plate around its lens. Ten here makes the
         *    strip 68dp - the bar is 74 - and gives the plate 10dp back, 7 of it visible.
         *  - horizontal. The capsule's ends are round and the first and last lens are drawn
         *    at them. At 56dp of capsule the end radius is 28dp, and a lens reaching 18dp
         *    from the middle meets that arc 6.6dp in from the rim. The padding is measured
         *    from the view edge and the capsule starts 6dp in, so 14 leaves 11dp: the lens
         *    sits in the capsule rather than on its rim.
         */
        val d = tabs.resources.displayMetrics.density
        tabs.setPadding((SIDE_DP * d).toInt(), (ENDS_DP * d).toInt(),
            (SIDE_DP * d).toInt(), (ENDS_DP * d).toInt())
    }

    private const val SIDE_DP = 14f
    private const val ENDS_DP = 10f

    /**
     * The drop of glass, as a drawable TabLayout can position.
     *
     * [Lens] cannot be reused directly: it is written against a NavigationBarView, and it
     * owns its own travel. This owns neither - it is handed a rectangle each frame and
     * paints the same three layers into it - so the two can drift in geometry but not in
     * material.
     *
     * The colours are resolved once from the view, the same pair [Lens] takes and for the
     * same reason: the label the lens passes over is drawn in onSecondaryContainer, so the
     * wash is taken from that pair and the contrast Material guarantees for the pairing
     * holds in both themes. TabLayout tints whatever indicator it is given with
     * tabIndicatorColor; that tint is ignored here, and the attribute is resolved directly,
     * because a flat tint is exactly what this drawable exists to replace.
     */
    private class LensIndicator(view: View) : Drawable() {

        private val density = view.resources.displayMetrics.density

        private val dark =
            view.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES

        private val primary =
            MaterialColors.getColor(view, R.attr.lgColorAccent)

        private val wash = MaterialColors.getColor(
            view, com.google.android.material.R.attr.colorSecondaryContainer, primary
        )

        /** The label's own colour, and in the light theme the rim's. */
        private val ink = MaterialColors.getColor(
            view, com.google.android.material.R.attr.colorOnSecondaryContainer, primary
        )

        private val top = ColorUtils.compositeColors(
            tint(wash, if (dark) 0.55f else 0.42f),
            tint(WHITE, if (dark) 0.16f else 0.72f)
        )
        private val bottom = ColorUtils.compositeColors(
            tint(wash, if (dark) 0.70f else 0.58f),
            tint(WHITE, if (dark) 0.06f else 0.42f)
        )

        private val face = Paint(Paint.ANTI_ALIAS_FLAG)
        private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = density
        }

        private val rect = RectF()

        override fun draw(canvas: Canvas) {
            /*
             * Inset off the capsule's rim before anything is drawn.
             *
             * Drawn to the full height of the strip the lens met the plate's own curve at
             * both ends - a drop of glass sitting on the rim rather than in it, which is
             * the defect Lens spends a paragraph avoiding on the bar. The horizontal inset
             * is smaller because the strip is scrollable: a tab is only ever next to
             * another tab, never to the end of the capsule.
             */
            rect.set(bounds)
            rect.inset(INSET_X_DP * density, INSET_Y_DP * density)
            if (rect.width() <= 0f || rect.height() <= 0f) return
            val radius = min(rect.width(), rect.height()) / 2f

            // The glow, as rings rather than a blur: a mask filter is the obvious way and
            // the one that is not drawn on every hardware canvas this app has to run on.
            val reach = GLOW_DP * density
            glow.color = tint(primary, (if (dark) GLOW_DARK else GLOW_LIGHT) / GLOW_RINGS)
            for (ring in GLOW_RINGS downTo 1) {
                val spread = reach * ring / GLOW_RINGS
                canvas.drawRoundRect(
                    rect.left - spread, rect.top - spread,
                    rect.right + spread, rect.bottom + spread,
                    radius + spread, radius + spread, glow
                )
            }

            face.shader = LinearGradient(
                0f, rect.top, 0f, rect.bottom, top, bottom, Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(rect, radius, radius, face)

            // The rim is what says "edge of a lens" rather than "lighter patch": stronger
            // above, fainter below, the way a curved surface catches the room. Dark in the
            // light theme and light in the dark one, for the reason Lens.draw sets out.
            rim.shader = LinearGradient(
                0f, rect.top, 0f, rect.bottom,
                if (dark) tint(WHITE, 0.30f) else tint(ink, 0.38f),
                if (dark) tint(WHITE, 0.06f) else tint(ink, 0.16f),
                Shader.TileMode.CLAMP
            )
            val half = rim.strokeWidth / 2f
            rect.inset(half, half)
            canvas.drawRoundRect(rect, radius - half, radius - half, rim)
        }

        override fun setAlpha(alpha: Int) = Unit

        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Drawable, still abstract")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

        private fun tint(color: Int, alpha: Float) =
            ColorUtils.setAlphaComponent(color, (alpha * 255).toInt().coerceIn(0, 255))

        private companion object {
            const val INSET_X_DP = 3f
            const val INSET_Y_DP = 6f

            /**
             * Shorter than the bar's five.
             *
             * The bar clips its lens to the capsule, so a glow that reaches past the plate
             * is cut off there. A tab indicator is drawn by the host without that clip, and
             * five would have put a haze on the page outside the strip.
             */
            const val GLOW_DP = 3f
            const val GLOW_RINGS = 5
            const val GLOW_LIGHT = 0.18f
            const val GLOW_DARK = 0.35f

            const val WHITE = 0xFFFFFFFF.toInt()
        }
    }
}
