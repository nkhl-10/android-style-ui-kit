package com.styleuikit.liquidglass.kit

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.res.use
import androidx.core.view.isVisible
import com.styleuikit.liquidglass.R

/**
 * What a screen shows when it has nothing to show: an icon in a glass circle, a title saying what
 * is missing, a line saying why or what to do, and optionally the action that fixes it.
 * An empty state with a way forward beats a blank screen that looks broken.
 */
open class GlassEmptyState @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val iconView = AppCompatImageView(context).apply {
        background = Kit.oval(Kit.surface(context), Kit.stroke(context), Kit.strokeWidth(context))
        scaleType = ImageView.ScaleType.FIT_CENTER
        val p = Kit.px(context, 20f)
        setPadding(p, p, p, p)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val titleView = GlassTextView(context).apply {
        role = GlassTextView.Role.TITLE
        gravity = Gravity.CENTER
    }
    private val messageView = GlassTextView(context).apply {
        role = GlassTextView.Role.BODY
        muted = true
        gravity = Gravity.CENTER
        maxWidth = Kit.px(context, 300f)
    }
    private val action = GlassButton(context).apply {
        variant = GlassButton.Variant.PRIMARY
        isVisible = false
    }

    var title: CharSequence?
        get() = titleView.text
        set(value) {
            titleView.text = value
        }

    var message: CharSequence?
        get() = messageView.text
        set(value) {
            messageView.text = value
            messageView.isVisible = !value.isNullOrEmpty()
        }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(Kit.px(context, 24f), Kit.px(context, 32f), Kit.px(context, 24f), Kit.px(context, 32f))
        val circle = Kit.px(context, 72f)
        addView(iconView, LayoutParams(circle, circle))
        addView(titleView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = Kit.px(context, 16f)
        })
        addView(messageView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = Kit.px(context, 6f)
        })
        addView(action, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = Kit.px(context, 20f)
        })
        context.obtainStyledAttributes(attrs, R.styleable.GlassEmptyState).use { a ->
            title = a.getText(R.styleable.GlassEmptyState_lgTitle)
            message = a.getText(R.styleable.GlassEmptyState_lgSubtitle)
            setIcon(a.getResourceId(R.styleable.GlassEmptyState_lgLeadingIcon, R.drawable.lg_ic_inbox))
            a.getText(R.styleable.GlassEmptyState_lgActionText)?.let { setAction(it, null) }
        }
    }

    fun setIcon(@DrawableRes icon: Int) {
        iconView.setImageDrawable(Kit.icon(context, icon, Kit.muted(context)))
    }

    /** Shows the action button; a null [text] hides it. */
    fun setAction(text: CharSequence?, onClick: View.OnClickListener?) {
        action.text = text
        action.isVisible = !text.isNullOrEmpty()
        if (onClick != null) action.setOnClickListener(onClick)
    }
}
