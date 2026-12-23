package com.styleuikit.liquidglass.kit

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import com.styleuikit.liquidglass.R

/**
 * An alert dialog made of glass: optional icon, title, message or a custom view, and up to two
 * actions, on a rounded panel that the system blurs the screen behind (Android 12+, where the device
 * allows it; a near-opaque panel otherwise).
 *
 * ```
 * GlassDialog.Builder(context)
 *     .setIcon(R.drawable.lg_ic_trash)
 *     .setTitle("Delete recording?")
 *     .setMessage("This cannot be undone.")
 *     .setDestructive(true)
 *     .setNegativeButton("Cancel")
 *     .setPositiveButton("Delete") { delete() }
 *     .show()
 * ```
 * A destructive dialog paints its confirm button and icon in `lgColorError`, and is the only kind
 * that should: the colour has to keep meaning "this destroys something".
 */
class GlassDialog private constructor(context: Context) : Dialog(context, R.style.LgDialogWindow) {

    class Builder(private val context: Context) {
        internal var icon = 0
        internal var title: CharSequence? = null
        internal var message: CharSequence? = null
        internal var view: View? = null
        internal var positive: CharSequence? = null
        internal var onPositive: (() -> Unit)? = null
        internal var negative: CharSequence? = null
        internal var onNegative: (() -> Unit)? = null
        internal var destructive = false
        internal var cancelable = true

        fun setIcon(@DrawableRes res: Int) = apply { icon = res }
        fun setTitle(text: CharSequence?) = apply { title = text }
        fun setMessage(text: CharSequence?) = apply { message = text }
        fun setView(content: View?) = apply { view = content }
        fun setDestructive(value: Boolean) = apply { destructive = value }
        fun setCancelable(value: Boolean) = apply { cancelable = value }

        @JvmOverloads
        fun setPositiveButton(text: CharSequence, onClick: (() -> Unit)? = null) = apply {
            positive = text
            onPositive = onClick
        }

        @JvmOverloads
        fun setNegativeButton(text: CharSequence, onClick: (() -> Unit)? = null) = apply {
            negative = text
            onNegative = onClick
        }

        fun create(): GlassDialog = GlassDialog(context).also { it.build(this) }

        fun show(): GlassDialog = create().also { it.show() }
    }

    private fun build(b: Builder) {
        val c = context
        val pad = Kit.px(c, 24f)
        val root = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, Kit.px(c, 16f))
        }
        val tone = if (b.destructive) Kit.danger(c) else Kit.accent(c)

        if (b.icon != 0) {
            val size = Kit.px(c, 48f)
            root.addView(
                AppCompatImageView(c).apply {
                    background = Kit.oval(ColorUtils.setAlphaComponent(tone, 0x26))
                    setImageDrawable(Kit.icon(c, b.icon, Kit.readableOn(tone, if (Kit.isDark(c)) Color.BLACK else Color.WHITE)))
                    scaleType = ImageView.ScaleType.CENTER
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                LinearLayout.LayoutParams(size, size).apply { bottomMargin = Kit.px(c, 16f) },
            )
        }
        b.title?.let {
            val title = GlassTextView(c).apply {
                role = GlassTextView.Role.TITLE
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                text = it
            }
            ViewCompat.setAccessibilityHeading(title, true)
            root.addView(title)
            setTitle(it)
        }
        b.message?.let {
            root.addView(
                GlassTextView(c).apply {
                    role = GlassTextView.Role.BODY
                    muted = true
                    text = it
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { topMargin = Kit.px(c, 8f) },
            )
        }
        b.view?.let {
            (it.parent as? ViewGroup)?.removeView(it)
            root.addView(
                it,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { topMargin = Kit.px(c, 16f) },
            )
        }

        if (b.positive != null || b.negative != null) {
            val row = LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
            }
            b.negative?.let { text ->
                row.addView(GlassButton(c).apply {
                    variant = GlassButton.Variant.TEXT
                    this.text = text
                    setOnClickListener {
                        b.onNegative?.invoke()
                        dismiss()
                    }
                })
            }
            b.positive?.let { text ->
                row.addView(
                    GlassButton(c).apply {
                        variant = if (b.destructive) GlassButton.Variant.DANGER else GlassButton.Variant.PRIMARY
                        this.text = text
                        setOnClickListener {
                            b.onPositive?.invoke()
                            dismiss()
                        }
                    },
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                        .apply { marginStart = Kit.px(c, 8f) },
                )
            }
            root.addView(
                row,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { topMargin = Kit.px(c, 24f) },
            )
        }

        setContentView(root)
        setCancelable(b.cancelable)
        setCanceledOnTouchOutside(b.cancelable)
    }

    override fun onStart() {
        super.onStart()
        window?.let { GlassWindow.dressFloating(it, context, cornerDp = 28f, maxWidthDp = 400f, fillWidth = true) }
    }
}
