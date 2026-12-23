package com.styleuikit.liquidglass.kit

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.text.InputType
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.widget.AppCompatEditText
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.res.use
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.styleuikit.liquidglass.GlassBar
import com.styleuikit.liquidglass.R

/**
 * A search field on real frosted glass: a stadium [GlassBar] with a search glyph, the text, and a
 * clear button that appears once there is something to clear.
 *
 * [onQueryChanged] fires on every edit (debounce it yourself for network searches);
 * [onSearch] fires on the keyboard's search key, which also hides the keyboard.
 */
open class GlassSearchBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : GlassBar(context, attrs, defStyleAttr) {

    val editText: AppCompatEditText = AppCompatEditText(context)

    private val clear = Kit.iconButton(
        context, R.drawable.lg_ic_close, context.getString(R.string.lg_cd_clear_search), Kit.muted(context),
    )

    var onQueryChanged: ((String) -> Unit)? = null
    var onSearch: ((String) -> Unit)? = null

    var query: String
        get() = editText.text?.toString().orEmpty()
        set(value) {
            editText.setText(value)
            editText.setSelection(value.length)
        }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = Kit.px(context, 52f)
        setPaddingRelative(Kit.px(context, 16f), 0, Kit.px(context, 2f), 0)

        val glyph = AppCompatImageView(context).apply {
            setImageResource(R.drawable.lg_ic_search)
            imageTintList = ColorStateList.valueOf(Kit.muted(context))
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val icon = Kit.px(context, 20f)
        addView(glyph, LayoutParams(icon, icon))

        editText.apply {
            background = null
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(Kit.onGlass(context))
            setHintTextColor(Kit.muted(context))
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            minHeight = Kit.px(context, 48f)
            setPaddingRelative(Kit.px(context, 12f), 0, Kit.px(context, 4f), 0)
        }
        var hint: CharSequence? = null
        context.obtainStyledAttributes(attrs, intArrayOf(android.R.attr.hint)).use { a -> hint = a.getText(0) }
        editText.hint = hint ?: context.getString(R.string.lg_search_hint)
        addView(editText, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        clear.isVisible = false
        clear.setOnClickListener {
            editText.setText("")
            editText.requestFocus()
        }
        addView(clear, LayoutParams(Kit.px(context, 48f), Kit.px(context, 48f)))

        editText.doAfterTextChanged {
            clear.isVisible = !it.isNullOrEmpty()
            onQueryChanged?.invoke(it?.toString().orEmpty())
        }
        editText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                onSearch?.invoke(query)
                context.getSystemService(InputMethodManager::class.java)
                    ?.hideSoftInputFromWindow(windowToken, 0)
                true
            } else {
                false
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val r = h / 2f
        glassCornerRadius = r
        glassEdge = Kit.rounded(Color.TRANSPARENT, r, Kit.stroke(context), Kit.strokeWidth(context))
    }
}
