package com.styleuikit.liquidglass.kit

import android.graphics.Rect
import android.view.View
import androidx.core.graphics.ColorUtils
import com.google.android.material.snackbar.Snackbar

/**
 * Material's Snackbar in the kit's look: a rounded inverse-glass bar whose action is the accent,
 * lifted until it reads on that bar. Use it for a message that offers one action (typically Undo);
 * use [GlassToast] for a message that needs none.
 */
object GlassSnackbar {

    /**
     * [anchor] is usually the bottom bar. The snackbar sits above it while it is on screen; when
     * it has scrolled away, the snackbar sits above the navigation bar instead.
     */
    @JvmStatic
    @JvmOverloads
    fun make(
        view: View,
        text: CharSequence,
        duration: Int = Snackbar.LENGTH_LONG,
        anchor: View? = null,
    ): Snackbar {
        val bar = style(Snackbar.make(view, text, duration))
        anchorAbove(bar, anchor)
        return bar
    }

    /**
     * Anchors [bar] to [anchor] only while the anchor is visible.
     *
     * Material places an anchored snackbar from the anchor's position whether or not the anchor
     * can be seen. A bottom bar hidden on scroll is translated below the screen, so the snackbar
     * ended up under the system navigation buttons. Left unanchored, Material pads it for the
     * navigation bar instead.
     */
    @JvmStatic
    fun anchorAbove(bar: Snackbar, anchor: View?): Snackbar {
        bar.anchorView = anchor?.takeIf { it.isShown && it.getGlobalVisibleRect(Rect()) }
        return bar
    }

    /** Restyles a Snackbar made elsewhere. */
    @JvmStatic
    fun style(bar: Snackbar): Snackbar {
        val c = bar.context
        val fill = ColorUtils.setAlphaComponent(Kit.onGlass(c), 0xF0)
        val v = bar.view
        v.backgroundTintList = null
        v.background = Kit.rounded(fill, Kit.dp(c, 16f))
        bar.setTextColor(Kit.inkOn(fill))
        bar.setActionTextColor(Kit.readableOn(Kit.accent(c), fill))
        return bar
    }
}
