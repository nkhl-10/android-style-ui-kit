package com.styleuikit.liquidglass.kit

import android.content.Context
import android.text.InputType
import android.util.AttributeSet
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import androidx.core.content.res.use
import androidx.core.view.isVisible
import com.styleuikit.liquidglass.R

/**
 * A complete form field: a visible label above, a [GlassEditText], and helper text below that turns
 * into the error message when [error] is set.
 *
 * The label stays visible while typing (a placeholder-only field loses its question the moment the
 * user starts answering), and the helper line is a polite live region, so an error is announced
 * without stealing focus.
 */
open class GlassTextField @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    val editText: GlassEditText = GlassEditText(context).apply { id = View.generateViewId() }

    private val labelView = GlassTextView(context).apply { role = GlassTextView.Role.LABEL }
    private val helperView = GlassTextView(context).apply {
        role = GlassTextView.Role.CAPTION
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
    }

    private var helper: CharSequence? = null
    private var errorText: CharSequence? = null

    var label: CharSequence?
        get() = labelView.text
        set(value) {
            labelView.text = value
            labelView.isVisible = !value.isNullOrEmpty()
        }

    var helperText: CharSequence?
        get() = helper
        set(value) {
            helper = value
            refreshHelper()
        }

    /** Non-null shows the message under the field in the error colour and flags the rim. */
    var error: CharSequence?
        get() = errorText
        set(value) {
            errorText = value
            editText.errorState = value != null
            refreshHelper()
        }

    var text: String
        get() = editText.text?.toString().orEmpty()
        set(value) = editText.setText(value)

    init {
        orientation = VERTICAL
        val gap = Kit.px(context, 6f)
        addView(labelView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { bottomMargin = gap })
        addView(editText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(helperView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = gap
            marginStart = Kit.px(context, 4f)
        })
        labelView.labelFor = editText.id
        context.obtainStyledAttributes(attrs, R.styleable.GlassTextField).use { a ->
            label = a.getText(R.styleable.GlassTextField_lgLabel)
            helper = a.getText(R.styleable.GlassTextField_lgHelperText)
            editText.hint = a.getText(R.styleable.GlassTextField_android_hint)
            editText.inputType = a.getInt(R.styleable.GlassTextField_android_inputType, InputType.TYPE_CLASS_TEXT)
            editText.imeOptions = a.getInt(R.styleable.GlassTextField_android_imeOptions, EditorInfo.IME_ACTION_NEXT)
        }
        refreshHelper()
    }

    private fun refreshHelper() {
        val err = errorText
        if (err != null) {
            helperView.text = err
            helperView.setTextColor(Kit.danger(context))
            val icon = Kit.icon(context, R.drawable.lg_ic_alert, Kit.danger(context))?.also {
                val size = Kit.px(context, 14f)
                it.setBounds(0, 0, size, size)
            }
            helperView.setCompoundDrawablesRelative(icon, null, null, null)
            helperView.compoundDrawablePadding = Kit.px(context, 6f)
            helperView.isVisible = true
        } else {
            helperView.text = helper
            helperView.setTextColor(Kit.muted(context))
            helperView.setCompoundDrawablesRelative(null, null, null, null)
            helperView.isVisible = !helper.isNullOrEmpty()
        }
    }
}
