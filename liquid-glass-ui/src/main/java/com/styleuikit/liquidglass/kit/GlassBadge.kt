package com.styleuikit.liquidglass.kit

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.res.use
import com.styleuikit.liquidglass.R

/**
 * A small status pill: a count ("3", "99+"), a dot (count 0), or a short label from android:text
 * ("NEW"). Four tones: accent, error, success, neutral; ink is chosen by contrast on each.
 * A count is announced as "3 new" unless a contentDescription is set.
 */
open class GlassBadge @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AppCompatTextView(context, attrs, defStyleAttr) {

    enum class Tone { ACCENT, ERROR, SUCCESS, NEUTRAL }

    private var currentTone = Tone.ACCENT
    private var currentCount = -1
    private val dot = Kit.px(context, 8f)

    var tone: Tone
        get() = currentTone
        set(value) {
            currentTone = value
            refresh()
        }

    /** -1 shows android:text, 0 shows a dot, more shows the number (capped at "99+"). */
    var count: Int
        get() = currentCount
        set(value) {
            currentCount = value
            refresh()
        }

    init {
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        typeface = Typeface.DEFAULT_BOLD
        includeFontPadding = false
        context.obtainStyledAttributes(attrs, R.styleable.GlassBadge).use { a ->
            currentTone = Tone.entries[a.getInt(R.styleable.GlassBadge_lgBadgeTone, 0)]
            currentCount = a.getInt(R.styleable.GlassBadge_lgBadgeCount, -1)
        }
        refresh()
    }

    private fun refresh() {
        val c = context
        val fill = when (currentTone) {
            Tone.ACCENT -> Kit.accent(c)
            Tone.ERROR -> Kit.danger(c)
            Tone.SUCCESS -> Kit.success(c)
            Tone.NEUTRAL -> Kit.muted(c)
        }
        background = Kit.rounded(fill, Kit.dp(c, 999f))
        setTextColor(Kit.inkOn(fill))
        val side = Kit.px(c, 7f)
        when {
            currentCount == 0 -> {
                text = ""
                setPadding(0, 0, 0, 0)
            }
            currentCount > 0 -> {
                text = if (currentCount > 99) "99+" else currentCount.toString()
                contentDescription = c.getString(R.string.lg_cd_badge_count, currentCount)
                setPadding(side, 0, side, 0)
            }
            else -> setPadding(side, 0, side, 0)
        }
        minWidth = if (currentCount == 0) dot else Kit.px(c, 20f)
        minHeight = if (currentCount == 0) dot else Kit.px(c, 20f)
        requestLayout()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (currentCount == 0) {
            setMeasuredDimension(dot, dot)
        } else {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }
}
