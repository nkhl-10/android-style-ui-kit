package com.styleuikit.liquidglass.kit

import android.app.Dialog
import android.content.Context
import android.view.Gravity
import android.widget.LinearLayout
import com.styleuikit.liquidglass.R

/**
 * A small glass panel with a spinner and a line of text, for work that blocks the screen.
 * Not cancelable by default: dismiss it when the work ends, and prefer an inline progress
 * indicator wherever the user could keep working meanwhile.
 */
class GlassLoadingDialog @JvmOverloads constructor(
    context: Context,
    message: CharSequence? = null,
) : Dialog(context, R.style.LgDialogWindow) {

    private val label = GlassTextView(getContext()).apply {
        role = GlassTextView.Role.BODY
        text = message ?: getContext().getString(R.string.lg_loading)
    }

    init {
        val c = getContext()
        val row = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(Kit.px(c, 24f), Kit.px(c, 20f), Kit.px(c, 28f), Kit.px(c, 20f))
        }
        row.addView(GlassCircularProgress(c).apply {
            isIndeterminate = true
            indicatorSize = Kit.px(c, 32f)
            trackThickness = Kit.px(c, 4f)
        })
        row.addView(
            label,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                .apply { marginStart = Kit.px(c, 16f) },
        )
        setContentView(row)
        setCancelable(false)
        setCanceledOnTouchOutside(false)
        setTitle(label.text)
    }

    fun setMessage(text: CharSequence) {
        label.text = text
        setTitle(text)
    }

    override fun onStart() {
        super.onStart()
        window?.let { GlassWindow.dressFloating(it, context, cornerDp = 24f, maxWidthDp = 320f, fillWidth = false) }
    }

    companion object {
        @JvmStatic
        @JvmOverloads
        fun show(context: Context, message: CharSequence? = null): GlassLoadingDialog =
            GlassLoadingDialog(context, message).also { it.show() }
    }
}
