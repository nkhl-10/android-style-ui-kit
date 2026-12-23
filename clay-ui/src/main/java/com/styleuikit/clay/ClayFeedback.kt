package com.styleuikit.clay

import android.annotation.SuppressLint
import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.styleuikit.core.Ink
import com.styleuikit.core.Motion
import com.styleuikit.core.ShadowLayer
import com.styleuikit.core.SoftSurfaceDrawable
import com.styleuikit.core.UiDialogs
import com.styleuikit.core.UiSnackbar

/** A clay dialog: a puffy panel with a soft clay button and an accent one. */
object ClayDialog {

    fun show(
        context: Context,
        title: CharSequence,
        message: CharSequence?,
        positive: CharSequence,
        negative: CharSequence? = null,
        onPositive: (() -> Unit)? = null,
        onNegative: (() -> Unit)? = null,
    ): AppCompatDialog {
        val depth = Clay.Depth.LARGE
        val actions = buildList {
            if (negative != null) add(UiDialogs.Action(ClayButton(context, defaultSoft = true).apply { text = negative }, onNegative))
            add(UiDialogs.Action(ClayButton(context).apply { text = positive }, onPositive))
        }
        val side = (depth.side + 0.5f).toInt()
        return UiDialogs.show(
            context,
            panel = Clay.surfaceOf(context, Clay.surface(context), depth, Ink.dp(context, 32f)),
            title = title,
            message = message,
            titleColor = Clay.ink(context),
            bodyColor = Clay.muted(context),
            actions = actions,
            panelPadding = intArrayOf(24 + side, 24 + depth.top.toInt(), 16 + side, 12 + depth.bottom.toInt()),
        )
    }
}

/**
 * A clay bottom sheet: a puffy panel that slides up from the bottom edge with a drag handle. It
 * closes on back, on a tap outside, or when dragged down past a third of its height.
 */
object ClayBottomSheet {

    @SuppressLint("ClickableViewAccessibility") // The handle only drags; back and tap outside close it too.
    fun show(context: Context, title: CharSequence?, content: View): AppCompatDialog {
        val dialog = AppCompatDialog(context)
        dialog.setCanceledOnTouchOutside(true)
        val radius = Ink.dp(context, 32f)
        val face = SoftSurfaceDrawable().apply {
            val fill = Clay.surface(context)
            faceColor = fill
            faceGradient = intArrayOf(Ink.shade(fill, if (Clay.isDark(context)) -0.08f else -0.6f), fill)
            // The shadow rises from the top edge; the inner light runs along it.
            rest = SoftSurfaceDrawable.Depth(
                outer = listOf(ShadowLayer(0f, -Ink.dp(context, 4f), Ink.dp(context, 16f), Clay.drop(context))),
                inner = listOf(ShadowLayer(0f, Ink.dp(context, 3f), Ink.dp(context, 6f), Clay.highlight(context))),
            )
            cornerRadius = radius
            setInsets(0f, Ink.dp(context, 20f), 0f, 0f)
        }
        // The panel runs past the bottom of the window, so only its top corners are round.
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = face
            val p = Ink.px(context, 24f)
            setPadding(p, Ink.px(context, 20f + 10f), p, p + radius.toInt())
        }
        val handle = FrameLayout(context).apply {
            contentDescription = context.getString(R.string.clay_sheet_handle)
            addView(View(context).apply {
                background = Clay.mini(context, Clay.track(context), Ink.dp(context, 4f)).apply {
                    rest = SoftSurfaceDrawable.Depth(inner = rest.inner)
                    setInsets(0f)
                }
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, FrameLayout.LayoutParams(Ink.px(context, 44f), Ink.px(context, 6f), Gravity.CENTER))
        }
        panel.addView(handle, LinearLayout.LayoutParams(-1, Ink.px(context, 24f)))
        if (title != null) {
            panel.addView(TextView(context).apply {
                text = title
                setTextColor(Clay.ink(context))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                paint.isFakeBoldText = true
                ViewCompat.setAccessibilityHeading(this, true)
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ink.px(context, 4f); bottomMargin = Ink.px(context, 12f) })
        }
        panel.addView(content, LinearLayout.LayoutParams(-1, -2))

        val root = FrameLayout(context)
        root.addView(panel, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { bottomMargin = -radius.toInt() })
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            panel.setPadding(panel.paddingLeft, panel.paddingTop, panel.paddingRight, Ink.px(context, 24f) + radius.toInt() + bars.bottom)
            insets
        }
        dialog.setContentView(root)
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.BOTTOM)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.4f)
            // Edge to edge: the panel itself pads for the gesture bar.
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(this, false)
        }

        // Drag down on the handle: follow the finger, close past a third, else spring back.
        var startY = 0f
        handle.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { startY = e.rawY; panel.animate().cancel(); true }
                MotionEvent.ACTION_MOVE -> { panel.translationY = (e.rawY - startY).coerceAtLeast(0f); true }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (panel.translationY > panel.height / 3f) dialog.dismiss()
                    else panel.animate().translationY(0f).setDuration(Motion.MEDIUM).setInterpolator(Motion.Spring(0.15f)).start()
                    true
                }
                else -> false
            }
        }

        dialog.setOnShowListener {
            if (Motion.enabled()) {
                panel.translationY = Ink.dp(context, 400f)
                panel.animate().translationY(0f).setDuration(Motion.LONG).setInterpolator(Motion.Spring(0.1f)).start()
            }
        }
        dialog.show()
        return dialog
    }
}

/** A clay snackbar: a puffy surface bar with the message and an accent action. */
object ClaySnackbar {

    fun show(
        anchor: View,
        message: CharSequence,
        action: CharSequence? = null,
        durationMs: Long = 4000L,
        above: View? = null,
        lift: List<View> = emptyList(),
        onAction: (() -> Unit)? = null,
    ) {
        val context = anchor.context
        val depth = Clay.Depth.MEDIUM
        val spec = UiSnackbar.Spec(
            background = Clay.surfaceOf(context, Clay.surface(context), depth, Ink.dp(context, 22f)),
            textColor = Clay.ink(context),
            actionColor = Clay.accentInk(context),
            shadowRoom = intArrayOf(Ink.px(context, depth.side), Ink.px(context, depth.top), Ink.px(context, depth.side), Ink.px(context, depth.bottom)),
            durationMs = durationMs,
        )
        UiSnackbar.show(anchor, message, spec, action, above, lift, onAction)
    }
}
