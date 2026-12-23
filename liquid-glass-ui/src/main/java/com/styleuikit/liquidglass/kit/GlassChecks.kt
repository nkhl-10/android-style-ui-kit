package com.styleuikit.liquidglass.kit

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import android.util.TypedValue
import android.widget.CompoundButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.radiobutton.MaterialRadioButton

/** Shared look for the two check controls: accent when checked, 48dp tall, glass ink. */
private fun CompoundButton.dressAsGlass() {
    val c = context
    buttonTintList = Kit.checkedStates(Kit.accent(c), Kit.muted(c))
    setTextColor(Kit.enabledStates(Kit.onGlass(c)))
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
    minHeight = Kit.px(c, 48f)
    setPaddingRelative(Kit.px(c, 8f), paddingTop, paddingEnd, paddingBottom)
}

/** A checkbox in the kit's accent, with glass text and a 48dp row. */
open class GlassCheckBox : MaterialCheckBox {
    constructor(context: Context) : super(context) { setUp() }
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) { setUp() }
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) :
        super(context, attrs, defStyleAttr) { setUp() }

    private fun setUp() {
        isUseMaterialThemeColors = false
        dressAsGlass()
        buttonIconTintList = ColorStateList.valueOf(Kit.inkOn(Kit.accent(context)))
    }
}

/** A radio button in the kit's accent; group them in a plain RadioGroup. */
open class GlassRadioButton : MaterialRadioButton {
    constructor(context: Context) : super(context) { setUp() }
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) { setUp() }
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) :
        super(context, attrs, defStyleAttr) { setUp() }

    private fun setUp() {
        isUseMaterialThemeColors = false
        dressAsGlass()
    }
}
