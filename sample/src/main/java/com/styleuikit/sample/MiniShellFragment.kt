package com.styleuikit.sample

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import com.google.android.material.color.MaterialColors
import com.styleuikit.liquidglass.GlassTokens
import com.styleuikit.liquidglass.ScrollHideBottomNav
import com.styleuikit.liquidglass.nav.LensGlassBar
import com.styleuikit.liquidglass.R as LgR

/**
 * A small app shell, the way a real one is built: a content host, and a bar the app laid out
 * itself as a [LensGlassBar].
 *
 * It is a fragment because [ScrollHideBottomNav] is: it installs on a navigation host and wires
 * the scroller of every destination view that host creates. Each tab here is its own
 * [MiniFeedFragment], so switching tabs is a real destination change and the bar comes back on
 * each one, exactly as it would in an app.
 */
class MiniShellFragment : Fragment(R.layout.fragment_mini_shell) {

    private var bar: LensGlassBar? = null
    private var selected = 0

    /** Index into [AccentPalette]; kept across a theme switch, re-resolved in the new theme. */
    var accentIndex = 0
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selected = savedInstanceState?.getInt(KEY_SELECTED) ?: 0
        accentIndex = savedInstanceState?.getInt(KEY_ACCENT) ?: 0
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // The frame's rounded outline clips the feed, and the bar as it slides out of view.
        view.clipToOutline = true

        val bar = view.findViewById<LensGlassBar>(R.id.mini_bar)
        this.bar = bar

        // Installed before any destination view exists, so the first one is wired as well.
        ScrollHideBottomNav(bar).install(this)

        // The app's own wiring: each child is a destination with its own click listener. The
        // lens calls the same listener when a drag lands, so nothing is wired twice.
        for (i in 0 until bar.childCount) {
            bar.getChildAt(i).setOnClickListener { open(i) }
        }
        bar.accentColor = AccentPalette.color(requireContext(), accentIndex)
        style(selected)
        // Placed rather than travelled to: opening onto a tab is not a journey.
        bar.post { bar.settleOn(selected) }

        if (childFragmentManager.findFragmentById(R.id.mini_host) == null) {
            childFragmentManager.commit {
                replace(R.id.mini_host, MiniFeedFragment.newInstance(selected))
            }
        }
    }

    override fun onDestroyView() {
        bar = null
        super.onDestroyView()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_SELECTED, selected)
        outState.putInt(KEY_ACCENT, accentIndex)
    }

    fun setAccent(index: Int) {
        accentIndex = index
        bar?.accentColor = AccentPalette.color(requireContext(), index)
    }

    private fun open(index: Int) {
        bar?.settleOn(index)
        if (index == selected) return
        selected = index
        style(index)
        childFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.mini_host, MiniFeedFragment.newInstance(index))
        }
    }

    /**
     * A hand-built bar owns its selected look - the lens only moves. The label takes the ink
     * the lens is washed for, so it keeps its contrast while the lens sits behind it.
     */
    private fun style(index: Int) {
        val bar = bar ?: return
        val ctx = requireContext()
        val on = MaterialColors.getColor(bar, com.google.android.material.R.attr.colorOnSecondaryContainer)
        val off = GlassTokens.color(ctx, LgR.attr.lgColorOnGlassMuted)
        for (i in 0 until bar.childCount) {
            val item = bar.getChildAt(i) as? ViewGroup ?: continue
            val chosen = i == index
            item.isSelected = chosen
            (item.getChildAt(0) as? ImageView)?.imageTintList = ColorStateList.valueOf(if (chosen) on else off)
            (item.getChildAt(1) as? TextView)?.apply {
                setTextColor(if (chosen) on else off)
                typeface = if (chosen) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }
        }
    }

    private companion object {
        const val KEY_SELECTED = "selected"
        const val KEY_ACCENT = "accent"
    }
}

/** The glow colours on offer for [LensGlassBar.accentColor]. Index 0 is the theme's own. */
object AccentPalette {
    val names = listOf(
        R.string.accent_brand, R.string.accent_violet, R.string.accent_emerald, R.string.accent_amber,
    )

    fun color(context: Context, index: Int): Int = when (index) {
        1 -> 0xFF8B5CF6.toInt()
        2 -> 0xFF10B981.toInt()
        3 -> 0xFFF59E0B.toInt()
        else -> MaterialColors.getColor(context, androidx.appcompat.R.attr.colorPrimary, Color.BLUE)
    }
}
