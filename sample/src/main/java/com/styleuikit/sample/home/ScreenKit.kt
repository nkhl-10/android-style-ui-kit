package com.styleuikit.sample.home

import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.widget.NestedScrollView
import com.styleuikit.sample.R
import com.styleuikit.core.Ink
import com.styleuikit.core.Motion
import com.styleuikit.core.UiNavBar
import com.styleuikit.core.UiToolbar
import com.styleuikit.core.R as CoreR

/**
 * What every style screen (screen 2) shares, so each screen's own code is only its components:
 * edge to edge, the theme action in the toolbar, a bottom bar whose tabs jump to parts of the
 * page (and follow the scroll), and a FAB kept above that bar.
 */
object ScreenKit {

    fun wire(
        activity: AppCompatActivity,
        toolbar: UiToolbar,
        scroll: NestedScrollView,
        nav: UiNavBar,
        sections: List<View>,
        fab: View? = null,
        lightStatusBar: Boolean,
        lightNavBar: Boolean,
        /** Ink for the theme action, which the style's own toolbar already tints. */
        themeIconTint: Int? = null,
    ) {
        SampleTheme.edgeToEdge(activity, lightStatusBar, top = toolbar, bottom = nav, lightNavBar = lightNavBar)

        val dark = SampleTheme.isDark(activity)
        val icon = AppCompatResources.getDrawable(activity, if (dark) CoreR.drawable.ui_ic_sun else CoreR.drawable.ui_ic_moon)
        val action = toolbar.addAction(icon, activity.getString(R.string.screen_theme_toggle)) { SampleTheme.toggle(activity) }
        if (themeIconTint != null && action is android.widget.ImageView) action.setColorFilter(themeIconTint)

        nav.onSelect = { index, _ ->
            sections.getOrNull(index)?.let { target ->
                val y = (target.top - Ink.px(activity, 8f)).coerceAtLeast(0)
                if (Motion.enabled()) scroll.smoothScrollTo(0, y) else scroll.scrollTo(0, y)
            }
        }
        // The selected tab follows the page: the last part whose top has passed a third of the view.
        scroll.setOnScrollChangeListener(NestedScrollView.OnScrollChangeListener { v, _, y, _, _ ->
            val line = y + v.height / 3
            // At the very end the last part may never reach the line; the bottom means the last tab.
            val index = if (!v.canScrollVertically(1)) sections.lastIndex
                else sections.indexOfLast { it.top <= line }.coerceAtLeast(0)
            if (index != nav.selectedIndex) nav.select(index)
        })

        fab?.let { f ->
            nav.addOnLayoutChangeListener { _, _, top, _, bottom, _, _, _, _ ->
                f.translationY = -(bottom - top).toFloat()
            }
        }
    }
}
