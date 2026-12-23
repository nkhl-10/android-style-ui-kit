package com.styleuikit.liquidglass.kit

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.styleuikit.liquidglass.R

/**
 * A modal bottom sheet in glass: rounded top, a rim, a drag handle, and the screen behind it
 * blurred by the system where the device allows (Android 12+).
 *
 * Use it like Material's BottomSheetDialog: `setContentView(view)` then `show()`. Swipe down, the
 * back gesture and a tap outside all dismiss it. The sheet pads itself above the navigation bar.
 */
open class GlassBottomSheet(context: Context) :
    BottomSheetDialog(context, R.style.ThemeOverlay_LiquidGlass_BottomSheet) {

    override fun setContentView(view: View) {
        super.setContentView(wrap(view))
    }

    override fun setContentView(view: View, params: ViewGroup.LayoutParams?) {
        super.setContentView(wrap(view))
    }

    override fun setContentView(layoutResID: Int) {
        setContentView(layoutInflater.inflate(layoutResID, null))
    }

    override fun onStart() {
        super.onStart()
        window?.let { GlassWindow.dressFullScreen(it, context) }
        // Open all the way. Material's peek height is a fraction of the screen's height, which in
        // landscape leaves only the sheet's title showing above the fold.
        behavior.skipCollapsed = true
        behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
    }

    private fun wrap(content: View): View {
        val c = context
        val r = Kit.dp(c, 28f)
        val sheet = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            val radii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            background = android.graphics.drawable.LayerDrawable(
                arrayOf(
                    GradientDrawable().apply {
                        setColor(GlassWindow.surfaceColor(c, GlassWindow.blurAvailable(c)))
                        cornerRadii = radii
                    },
                    com.styleuikit.liquidglass.GlassRimDrawable(c, radii),
                ),
            )
        }
        val handle = View(c).apply {
            background = Kit.rounded(ColorUtils.setAlphaComponent(Kit.muted(c), 0x80), Kit.dp(c, 2f))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        sheet.addView(
            handle,
            LinearLayout.LayoutParams(Kit.px(c, 36f), Kit.px(c, 4f)).apply {
                gravity = android.view.Gravity.CENTER_HORIZONTAL
                topMargin = Kit.px(c, 10f)
                bottomMargin = Kit.px(c, 6f)
            },
        )
        (content.parent as? ViewGroup)?.removeView(content)
        sheet.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val base = Kit.px(c, 8f)
        sheet.updatePadding(bottom = base)
        ViewCompat.setOnApplyWindowInsetsListener(sheet) { v, insets ->
            v.updatePadding(bottom = base + insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom)
            insets
        }
        return sheet
    }
}
