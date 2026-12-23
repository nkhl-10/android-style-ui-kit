package com.styleuikit.flat

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import androidx.annotation.ColorInt
import androidx.appcompat.app.AppCompatDialog
import androidx.appcompat.widget.AppCompatTextView
import com.styleuikit.core.Ink
import com.styleuikit.core.UiDialogs
import com.styleuikit.core.UiProgress
import com.styleuikit.core.UiSnackbar

/** Flat progress: a pill bar, or a ring (`app:uiShape="ring"`), filled in the primary. */
class FlatProgress @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiProgress(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }

    /** The fill colour; the primary unless set (green for "done", for instance). */
    @ColorInt var color: Int = Flat.primary(context)
        set(value) { field = value; invalidate() }

    override fun thickness() = Ink.dp(context, if (shape == Shape.RING) 8f else 8f)
    override fun labelColor() = Flat.ink(context)

    private fun trackColor() = Flat.surfaceVariant(context).let {
        if (Flat.isDark(context)) Ink.shade(it, -0.12f) else Ink.shade(it, 0.06f)
    }

    override fun drawBar(canvas: Canvas, track: RectF, fraction: Float) {
        val r = track.height() / 2
        paint.style = Paint.Style.FILL
        paint.color = trackColor()
        canvas.drawRoundRect(track, r, r, paint)
        if (fraction > 0f) {
            paint.color = color
            val w = (track.width() * fraction).coerceAtLeast(track.height())
            canvas.drawRoundRect(track.left, track.top, track.left + w, track.bottom, r, r, paint)
        }
    }

    override fun drawRing(canvas: Canvas, bounds: RectF, stroke: Float, fraction: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        bounds.inset(stroke / 2, stroke / 2)
        paint.color = trackColor()
        canvas.drawOval(bounds, paint)
        if (fraction > 0f) {
            paint.color = color
            canvas.drawArc(bounds, -90f, 360f * fraction, false, paint)
        }
    }
}

/**
 * A count badge: white on red (or `app:flatColor`), a pill from one digit to "99+". Put it over an
 * icon's top-end corner. Its spoken text is "N new", so give the icon its own description.
 */
class FlatBadge @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AppCompatTextView(context, attrs, defStyleAttr) {

    var count = 0
        set(value) {
            field = value.coerceAtLeast(0)
            text = if (field > 99) context.getString(R.string.flat_badge_many) else field.toString()
            contentDescription = context.getString(R.string.flat_badge_desc, text)
            visibility = if (field == 0) GONE else VISIBLE
        }

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.FlatBadge, defStyleAttr, 0)
        val color = a.getColor(R.styleable.FlatBadge_flatColor, Flat.danger(context))
        val start = a.getInt(R.styleable.FlatBadge_flatCount, 0)
        a.recycle()
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        paint.isFakeBoldText = true
        setTextColor(Ink.inkOn(color))
        minWidth = Ink.px(context, 22f)
        minHeight = Ink.px(context, 22f)
        val h = Ink.px(context, 6f)
        setPadding(h, 0, h, 0)
        background = Flat.rounded(color, Ink.dp(context, 11f))
        count = start
    }
}

/** A flat dialog: a plain surface, title, message, and text-button actions on the right. */
object FlatDialog {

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
            if (negative != null) add(UiDialogs.Action(FlatButton(context).apply {
                text = negative
                variant = FlatButton.Variant.TEXT
            }, onNegative))
            add(UiDialogs.Action(FlatButton(context).apply {
                text = positive
                variant = FlatButton.Variant.TEXT
            }, onPositive))
        }
        return UiDialogs.show(
            context,
            panel = Flat.rounded(Flat.surface(context), Ink.dp(context, Flat.CARD_RADIUS_DP)),
            title = title,
            message = message,
            titleColor = Flat.ink(context),
            bodyColor = Flat.muted(context),
            actions = actions,
            panelPadding = intArrayOf(24, 24, 12, 12),
        )
    }
}

/**
 * A flat snackbar: a dark bar along the bottom with a message and one optional action, on
 * ui-core's [UiSnackbar]. [above] lifts it over a bottom bar; [lift] moves a FAB out of its way.
 */
object FlatSnackbar {

    fun show(
        anchor: View,
        message: CharSequence,
        action: CharSequence? = null,
        durationMs: Long = 4000L,
        above: View? = null,
        /** Floating views (a FAB) that move up out of its way while it shows. */
        lift: List<View> = emptyList(),
        onAction: (() -> Unit)? = null,
    ) {
        val context = anchor.context
        val dark = Flat.isDark(context)
        val fill = if (dark) 0xFFE5E7EB.toInt() else 0xFF1F2937.toInt()
        // The action is inked for the bar, not the page: light blue on dark, dark blue on light.
        val actionInk = Ink.readableOn(if (dark) 0xFF1D4ED8.toInt() else 0xFF93B4FF.toInt(), fill)
        val spec = UiSnackbar.Spec(
            background = Flat.rounded(fill, Ink.dp(context, 8f)),
            textColor = Ink.inkOn(fill),
            actionColor = actionInk,
            actionBackground = Flat.pressable(context, android.graphics.Color.TRANSPARENT, actionInk, Ink.dp(context, 8f)),
            durationMs = durationMs,
        )
        UiSnackbar.show(anchor, message, spec, action, above, lift, onAction)
    }
}
