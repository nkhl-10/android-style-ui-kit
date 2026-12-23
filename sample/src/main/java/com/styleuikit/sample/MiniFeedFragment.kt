package com.styleuikit.sample

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.Fragment
import com.styleuikit.liquidglass.GlassCard
import com.styleuikit.liquidglass.GlassTokens
import com.styleuikit.liquidglass.R as LgR

/**
 * One destination of the mini shell: a scrolling list of glass rows, long enough to scroll so
 * ScrollHideBottomNav has something to react to. The rows are notes on how the library works.
 */
class MiniFeedFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val tab = requireArguments().getInt(ARG_TAB)
        val ink = GlassTokens.color(ctx, LgR.attr.lgColorOnGlass)
        val muted = GlassTokens.color(ctx, LgR.attr.lgColorOnGlassMuted)

        val column = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            // Room at the foot for the bar floating over the list.
            setPadding(dp(14), dp(18), dp(14), dp(96))
        }
        column.addView(TextView(ctx).apply {
            text = getString(TITLES[tab])
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ink)
        }.also { ViewCompat.setAccessibilityHeading(it, true) })
        column.addView(TextView(ctx).apply {
            setText(R.string.mini_heading_hint)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(muted)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(2)
            bottomMargin = dp(6)
        })

        NOTES.forEachIndexed { i, (title, body) ->
            column.addView(row(title, body, DOTS[(i + tab) % DOTS.size], ink, muted))
        }

        return NestedScrollView(ctx).apply {
            id = R.id.mini_feed_scroll
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            addView(column)
        }
    }

    private fun row(title: String, body: String, dot: Int, ink: Int, muted: Int): View {
        val ctx = requireContext()
        val card = GlassCard(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(8) }
        }
        card.addView(View(ctx).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(dot) }
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dp(32), dp(32)).apply { marginEnd = dp(12) })

        val texts = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(TextView(ctx).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(ink)
        })
        texts.addView(TextView(ctx).apply {
            text = body
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(muted)
        })
        card.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        return card
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val ARG_TAB = "tab"

        fun newInstance(tab: Int) = MiniFeedFragment().apply {
            arguments = Bundle().apply { putInt(ARG_TAB, tab) }
        }

        private val TITLES = listOf(R.string.mini_home, R.string.mini_search, R.string.mini_inbox, R.string.mini_profile)

        private val DOTS = listOf(
            0xFF6366F1.toInt(), 0xFF06B6D4.toInt(), 0xFFF472B6.toInt(), 0xFFF59E0B.toInt(), 0xFF10B981.toInt(),
        )

        private val NOTES = listOf(
            "Shared capture" to "One blurred snapshot per window, sliced by every pane",
            "Panes left out" to "Glass never blurs itself, so it never washes to white",
            "Idle skip" to "No re-blur unless what is behind actually changed",
            "Capture at 1/8" to "The blur runs over a 64th of the pixels",
            "Tint over frost" to "Without a tint a blur reads as a smear",
            "Hairline rim" to "Keeps the edge over a busy background",
            "Stadium corners" to "Half the short side, whatever the height",
            "Spring travel" to "The lens overshoots once, then settles",
            "Stretch on speed" to "Longer as it moves, area roughly kept",
            "Drag with ticks" to "A haptic tick at each destination",
            "Label fit" to "Labels shrink a step before they truncate",
            "Gesture inset" to "Becomes a margin, never dead capsule",
        )
    }
}
