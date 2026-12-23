package com.styleuikit.liquidglass.kit

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.AttributeSet
import android.util.TypedValue
import android.view.inputmethod.EditorInfo
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.graphics.ColorUtils

/**
 * A text input on glass: frosted fill, a hairline rim that turns accent while focused, 52dp tall.
 * Hint, input type and IME options are the platform's own `android:` attributes.
 * Set [errorState] to draw the rim in the error colour; [GlassTextField] does that for you along
 * with a visible label and helper text.
 */
open class GlassEditText @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.appcompat.R.attr.editTextStyle,
) : AppCompatEditText(context, attrs, defStyleAttr) {

    var errorState: Boolean = false
        set(value) {
            field = value
            background = Kit.field(context, value)
        }

    /**
     * Never the full-screen editor. In landscape the keyboard otherwise replaces the whole screen
     * with a plain text box, and the field, its label and its error all disappear while typing.
     */
    override fun setImeOptions(imeOptions: Int) {
        super.setImeOptions(imeOptions or EditorInfo.IME_FLAG_NO_EXTRACT_UI)
    }

    init {
        imeOptions = imeOptions
        background = Kit.field(context, false)
        val side = Kit.px(context, 16f)
        val vertical = Kit.px(context, 12f)
        setPaddingRelative(side, vertical, side, vertical)
        minHeight = Kit.px(context, 52f)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        setTextColor(Kit.enabledStates(Kit.onGlass(context)))
        setHintTextColor(Kit.muted(context))
        highlightColor = ColorUtils.setAlphaComponent(Kit.accent(context), 0x55)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            textCursorDrawable = GradientDrawable().apply {
                setColor(Kit.accentInk(context))
                setSize(Kit.px(context, 2f), 0)
            }
        }
    }
}
