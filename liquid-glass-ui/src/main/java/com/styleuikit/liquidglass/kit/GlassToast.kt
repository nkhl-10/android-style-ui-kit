package com.styleuikit.liquidglass.kit

import android.app.Activity
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.lang.ref.WeakReference

/**
 * A short, non-blocking message in a glass capsule that fades in near the bottom and leaves by
 * itself (2.5 s, or 4 s with [LONG]).
 *
 * Drawn inside the activity's own window, not as a system Toast: Android no longer allows custom
 * toast views, and an in-window capsule can sit above a floating bottom bar ([anchor]) instead of
 * behind it. It is announced to screen readers without taking focus. One at a time; a new one
 * replaces the last.
 */
object GlassToast {

    const val SHORT = 2_500L
    const val LONG = 4_000L

    private var current: WeakReference<View>? = null

    @JvmStatic
    @JvmOverloads
    fun show(
        activity: Activity,
        text: CharSequence,
        @DrawableRes icon: Int = 0,
        durationMs: Long = SHORT,
        anchor: View? = null,
    ) {
        val host = activity.findViewById<View>(android.R.id.content) as? FrameLayout
            ?: activity.window.decorView as? FrameLayout
            ?: return
        current?.get()?.let { (it.parent as? ViewGroup)?.removeView(it) }

        val c = activity
        val fill = ColorUtils.setAlphaComponent(Kit.onGlass(c), 0xF0)
        val ink = Kit.inkOn(fill)
        val pill = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = Kit.rounded(fill, Kit.dp(c, 24f))
            setPaddingRelative(Kit.px(c, 16f), Kit.px(c, 12f), Kit.px(c, 20f), Kit.px(c, 12f))
            minimumHeight = Kit.px(c, 48f)
            elevation = Kit.dp(c, 6f)
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        if (icon != 0) {
            val size = Kit.px(c, 20f)
            pill.addView(
                AppCompatImageView(c).apply {
                    setImageDrawable(Kit.icon(c, icon, ink))
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                LinearLayout.LayoutParams(size, size).apply { marginEnd = Kit.px(c, 10f) },
            )
        }
        pill.addView(TextView(c).apply {
            this.text = text
            setTextColor(ink)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            maxLines = 2
        })

        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
        ).apply {
            bottomMargin = bottomOffset(host, anchor)
            marginStart = Kit.px(c, 24f)
            marginEnd = Kit.px(c, 24f)
        }
        host.addView(pill, lp)
        current = WeakReference(pill)

        val rise = Kit.dp(c, 16f)
        pill.alpha = 0f
        pill.translationY = rise
        pill.animate().alpha(1f).translationY(0f).setDuration(220)
            .setInterpolator(DecelerateInterpolator()).start()
        pill.postDelayed({
            pill.animate().alpha(0f).translationY(rise / 2f).setDuration(160)
                .withEndAction { (pill.parent as? ViewGroup)?.removeView(pill) }
                .start()
        }, durationMs)
    }

    private fun bottomOffset(host: FrameLayout, anchor: View?): Int {
        val bar = ViewCompat.getRootWindowInsets(host)
            ?.getInsets(WindowInsetsCompat.Type.systemBars())?.bottom ?: 0
        val floor = bar + Kit.px(host.context, 32f)
        if (anchor == null || !anchor.isShown) return floor
        // Above the anchor, but never lower than the plain position: an anchor that has slid
        // off-screen (a bar hidden on scroll) must not take the message with it.
        val a = IntArray(2)
        val h = IntArray(2)
        anchor.getLocationInWindow(a)
        host.getLocationInWindow(h)
        val aboveAnchor = host.height - (a[1] - h[1]) + Kit.px(host.context, 12f)
        return maxOf(aboveAnchor, floor)
    }
}
