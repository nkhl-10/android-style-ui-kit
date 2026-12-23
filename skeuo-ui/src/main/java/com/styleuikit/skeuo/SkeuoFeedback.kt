package com.styleuikit.skeuo

import android.content.Context
import android.view.View
import androidx.appcompat.app.AppCompatDialog
import com.styleuikit.core.Ink
import com.styleuikit.core.UiDialogs
import com.styleuikit.core.UiSnackbar

/** A skeuo dialog: a sheet of paper with a leather button and a green plastic one. */
object SkeuoDialog {

    fun show(
        context: Context,
        title: CharSequence,
        message: CharSequence?,
        positive: CharSequence,
        negative: CharSequence? = null,
        onPositive: (() -> Unit)? = null,
        onNegative: (() -> Unit)? = null,
    ): AppCompatDialog {
        val actions = buildList {
            if (negative != null) add(UiDialogs.Action(SkeuoButton(context).apply { text = negative }, onNegative))
            add(UiDialogs.Action(SkeuoButton(context, null, 0, SkeuoMaterial.PLASTIC).apply { text = positive }, onPositive))
        }
        val side = Skeuo.SIDE.toInt()
        val ink = Skeuo.inkOn(context, SkeuoMaterial.PAPER)
        return UiDialogs.show(
            context,
            panel = Skeuo.surfaceOf(context, SkeuoMaterial.PAPER, Ink.dp(context, 10f)),
            title = title,
            message = message,
            titleColor = ink,
            bodyColor = ink,
            actions = actions,
            panelPadding = intArrayOf(24 + side, 24 + Skeuo.TOP.toInt(), 16 + side, 12 + Skeuo.BOTTOM.toInt()),
        )
    }
}

/** A skeuo snackbar: a stitched leather tag with cream text and a gold action. */
object SkeuoSnackbar {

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
        val spec = UiSnackbar.Spec(
            background = Skeuo.surfaceOf(context, SkeuoMaterial.LEATHER, Ink.dp(context, 12f)),
            textColor = Skeuo.inkOn(context, SkeuoMaterial.LEATHER),
            actionColor = context.getColor(R.color.skeuo_gold_ink),
            shadowRoom = intArrayOf(Ink.px(context, Skeuo.SIDE), Ink.px(context, Skeuo.TOP), Ink.px(context, Skeuo.SIDE), Ink.px(context, Skeuo.BOTTOM)),
            durationMs = durationMs,
        )
        UiSnackbar.show(anchor, message, spec, action, above, lift, onAction)
    }
}
