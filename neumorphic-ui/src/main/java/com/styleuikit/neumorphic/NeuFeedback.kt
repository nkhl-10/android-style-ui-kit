package com.styleuikit.neumorphic

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatDialog
import com.styleuikit.core.Ink
import com.styleuikit.core.UiDialogs
import com.styleuikit.core.UiSnackbar

/**
 * A neumorphic dialog: a raised panel of the surface colour with raised buttons that go in when
 * pressed. The main action has the accent face.
 */
object NeumorphicDialog {

    fun show(
        context: Context,
        title: CharSequence,
        message: CharSequence?,
        positive: CharSequence,
        negative: CharSequence? = null,
        onPositive: (() -> Unit)? = null,
        onNegative: (() -> Unit)? = null,
    ): AppCompatDialog {
        val depth = Neu.Depth.MEDIUM
        val roomDp = (depth.margin + 0.5f).toInt()
        val actions = buildList {
            if (negative != null) add(UiDialogs.Action(button(context, negative, accent = false), onNegative))
            add(UiDialogs.Action(button(context, positive, accent = true), onPositive))
        }
        val panel = Neu.surfaceOf(context, Neu.Shape.RAISED, depth, Ink.dp(context, 28f), pressable = false)
        return UiDialogs.show(
            context,
            panel = panel,
            title = title,
            message = message,
            titleColor = Neu.ink(context),
            bodyColor = Neu.muted(context),
            actions = actions,
            panelPadding = intArrayOf(24 + roomDp, 24 + roomDp, 16 + roomDp, 12 + roomDp),
        )
    }

    private fun button(context: Context, text: CharSequence, accent: Boolean): View =
        NeumorphicButton(context, defaultAccent = accent).apply {
            this.text = text
            layoutParams = LinearLayout.LayoutParams(-2, -2)
        }
}

/** A neumorphic snackbar: a raised bar of the surface colour, its action in the accent. */
object NeumorphicSnackbar {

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
        val depth = Neu.Depth.MEDIUM
        val bar = Neu.surfaceOf(context, Neu.Shape.RAISED, depth, Ink.dp(context, 20f), pressable = false)
        val spec = UiSnackbar.Spec(
            background = bar,
            textColor = Neu.ink(context),
            actionColor = Neu.accentInk(context),
            shadowRoom = Ink.px(context, depth.margin).let { intArrayOf(it, it, it, it) },
            durationMs = durationMs,
        )
        UiSnackbar.show(anchor, message, spec, action, above, lift, onAction)
    }
}
