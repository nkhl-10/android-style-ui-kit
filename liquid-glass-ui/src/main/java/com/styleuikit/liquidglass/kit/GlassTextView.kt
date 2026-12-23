package com.styleuikit.liquidglass.kit

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.res.use
import androidx.core.widget.TextViewCompat
import com.styleuikit.liquidglass.R
import kotlin.math.roundToInt

/**
 * Text on glass, in one of the kit's six type roles.
 *
 * A role sets size, weight and line height together, so screens built from it share one scale
 * instead of a dozen near-identical sizes. Colour comes from `lgColorOnGlass` (or
 * `lgColorOnGlassMuted` with `app:lgMuted`), so text stays legible when the theme flips.
 * A layout that sets its own `android:textSize` or `android:textColor` keeps it.
 */
open class GlassTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.textViewStyle,
) : AppCompatTextView(context, attrs, defStyleAttr) {

    enum class Role(
        val sizeSp: Float,
        val lineSp: Float,
        internal val family: String,
        val bold: Boolean,
    ) {
        DISPLAY(32f, 40f, "sans-serif", true),
        HEADLINE(24f, 32f, "sans-serif", true),
        TITLE(18f, 24f, "sans-serif-medium", false),
        BODY(15f, 22f, "sans-serif", false),
        LABEL(13f, 18f, "sans-serif-medium", false),
        CAPTION(12f, 16f, "sans-serif", false),
    }

    private var textRole = Role.BODY
    private var mutedInk = false
    private var inkFromLayout = false

    /** The type role. Setting it replaces size, weight and line height. */
    var role: Role
        get() = textRole
        set(value) {
            textRole = value
            applyRole()
        }

    /** Secondary ink: for supporting text that should step back from the primary line. */
    var muted: Boolean
        get() = mutedInk
        set(value) {
            mutedInk = value
            inkFromLayout = false
            applyInk()
        }

    init {
        var sizeFromLayout = false
        var roleIndex = -1
        context.obtainStyledAttributes(attrs, R.styleable.GlassTextView).use { a ->
            sizeFromLayout = a.hasValue(R.styleable.GlassTextView_android_textSize)
            inkFromLayout = a.hasValue(R.styleable.GlassTextView_android_textColor)
            roleIndex = a.getInt(R.styleable.GlassTextView_lgTextRole, -1)
            mutedInk = a.getBoolean(
                R.styleable.GlassTextView_lgMuted,
                roleIndex == Role.CAPTION.ordinal,
            )
        }
        if (roleIndex >= 0) textRole = Role.entries[roleIndex]
        if (roleIndex >= 0 || !sizeFromLayout) applyRole()
        if (!inkFromLayout) applyInk()
    }

    private fun applyRole() {
        val r = textRole
        setTextSize(TypedValue.COMPLEX_UNIT_SP, r.sizeSp)
        typeface = Typeface.create(r.family, if (r.bold) Typeface.BOLD else Typeface.NORMAL)
        val line = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, r.lineSp, resources.displayMetrics)
        TextViewCompat.setLineHeight(this, line.roundToInt())
        if (r == Role.CAPTION && !inkFromLayout && !mutedInk) {
            mutedInk = true
            applyInk()
        }
    }

    private fun applyInk() {
        if (inkFromLayout) return
        setTextColor(if (mutedInk) Kit.muted(context) else Kit.onGlass(context))
        setLinkTextColor(Kit.accentInk(context))
    }

}
