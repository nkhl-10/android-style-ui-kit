package com.styleuikit.core

import android.app.Activity
import android.graphics.drawable.Drawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * The snackbar behaviour every style shares: a bar along the bottom of the activity's content view
 * with a message and one optional action. It slides up, stays [Spec.durationMs], is read out by
 * TalkBack without taking focus, and only one shows at a time. Styles give the look in [Spec].
 */
object UiSnackbar {

    class Spec(
        val background: Drawable,
        @ColorInt val textColor: Int,
        @ColorInt val actionColor: Int,
        /** Pressed-state background for the action; null for none. */
        val actionBackground: Drawable? = null,
        /**
         * Room kept around the bar's face for a shadow drawn inside the bar, in px: start, top,
         * end, bottom. The face, not the view, gets the 16dp margin and the padding.
         */
        val shadowRoom: IntArray = intArrayOf(0, 0, 0, 0),
        val durationMs: Long = 4000L,
    )

    /**
     * Shows [message] with [spec]. [above] lifts it over a bottom bar; the views in [lift] (a FAB)
     * move up out of its way while it shows and go back after.
     */
    fun show(
        anchor: View,
        message: CharSequence,
        spec: Spec,
        action: CharSequence? = null,
        above: View? = null,
        lift: List<View> = emptyList(),
        onAction: (() -> Unit)? = null,
    ) {
        val context = anchor.context
        val root = (context.findActivity() as? Activity)?.findViewById<ViewGroup>(android.R.id.content) as? FrameLayout ?: return
        root.findViewWithTag<View>(TAG)?.let { old ->
            old.animate().cancel()
            root.removeView(old)
        }

        val (rs, rt, re, rb) = spec.shadowRoom.let { listOf(it[0], it[1], it[2], it[3]) }
        val bar = LinearLayout(context).apply {
            tag = TAG
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = spec.background
            minimumHeight = Ink.px(context, 48f) + rt + rb
            setPaddingRelative(Ink.px(context, 16f) + rs, Ink.px(context, 4f) + rt, Ink.px(context, 4f) + re, Ink.px(context, 4f) + rb)
            ViewCompat.setAccessibilityLiveRegion(this, ViewCompat.ACCESSIBILITY_LIVE_REGION_POLITE)
        }
        bar.addView(TextView(context).apply {
            text = message
            setTextColor(spec.textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        val dismiss = Runnable { hide(root, bar, lift) }
        if (action != null) {
            bar.addView(TextView(context).apply {
                text = action
                setTextColor(spec.actionColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                paint.isFakeBoldText = true
                gravity = Gravity.CENTER
                minHeight = Ink.px(context, 48f)
                minWidth = Ink.px(context, 64f)
                val p = Ink.px(context, 12f)
                setPadding(p, 0, p, 0)
                background = spec.actionBackground
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    bar.removeCallbacks(dismiss)
                    hide(root, bar, lift)
                    onAction?.invoke()
                }
            })
        }
        val margin = Ink.px(context, 16f)
        val insets = ViewCompat.getRootWindowInsets(root)?.getInsets(WindowInsetsCompat.Type.systemBars())
        val raise = (above?.takeIf { it.isShown }?.height ?: 0).coerceAtLeast(insets?.bottom ?: 0)
        root.addView(bar, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply {
            marginStart = margin - rs
            marginEnd = margin - re
            bottomMargin = margin - rb + raise
        })
        if (Motion.enabled()) {
            bar.alpha = 0f
            bar.translationY = Ink.dp(context, 24f)
            bar.animate().alpha(1f).translationY(0f).setDuration(Motion.MEDIUM).setInterpolator(Motion.ENTER).start()
        }
        bar.postDelayed(dismiss, spec.durationMs)
        // Each lifted view keeps where it was (a FAB already raised over a bottom bar) to go back to.
        bar.post {
            val by = (bar.height - rt - rb + margin).toFloat()
            lift.forEach { v ->
                val rest = (v.getTag(R.id.ui_lift_rest) as? Float) ?: v.translationY
                v.setTag(R.id.ui_lift_rest, rest)
                v.animate().translationY(rest - by).setDuration(Motion.MEDIUM).setInterpolator(Motion.STANDARD).start()
            }
        }
    }

    private fun hide(root: ViewGroup, bar: View, lift: List<View>) {
        if (bar.parent == null) return
        lift.forEach { v ->
            val rest = v.getTag(R.id.ui_lift_rest) as? Float ?: return@forEach
            v.setTag(R.id.ui_lift_rest, null)
            v.animate().translationY(rest).setDuration(Motion.MEDIUM).setInterpolator(Motion.STANDARD).start()
        }
        if (!Motion.enabled()) { root.removeView(bar); return }
        bar.animate().alpha(0f).translationY(Ink.dp(bar.context, 24f)).setDuration(Motion.SHORT)
            .setInterpolator(Motion.EXIT).withEndAction { root.removeView(bar) }.start()
    }

    private const val TAG = "ui-snackbar"
}
