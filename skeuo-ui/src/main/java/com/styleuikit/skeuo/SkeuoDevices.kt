package com.styleuikit.skeuo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.text.format.DateFormat
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import com.styleuikit.core.Ink
import com.styleuikit.core.ShadowLayer
import com.styleuikit.core.SoftSurfaceDrawable
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

/**
 * A physical number pad: twelve brushed-metal keys (1-9, delete, 0 and a green Done key) that go
 * down when pressed, click and tap. Every key is at least 48dp and read by TalkBack.
 */
class SkeuoKeyboard @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    /** A digit key was pressed. */
    var onKey: ((String) -> Unit)? = null
    var onDelete: (() -> Unit)? = null
    var onDone: (() -> Unit)? = null

    init {
        orientation = VERTICAL
        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(DELETE, "0", DONE))
        val gap = Ink.px(context, 2f)
        for (row in rows) {
            val line = LinearLayout(context).apply { orientation = HORIZONTAL }
            for (key in row) line.addView(keyFor(key), LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = gap
                marginEnd = gap
            })
            addView(line, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
    }

    private fun keyFor(key: String): View = when (key) {
        DELETE -> SkeuoButton(context, null, 0, SkeuoMaterial.METAL).apply {
            contentDescription = context.getString(R.string.skeuo_key_delete)
            setCompoundDrawablesRelativeWithIntrinsicBounds(
                ContextCompat.getDrawable(context, com.styleuikit.core.R.drawable.ui_ic_backspace), null, null, null)
            setOnClickListener { onDelete?.invoke() }
        }
        DONE -> SkeuoButton(context, null, 0, SkeuoMaterial.PLASTIC).apply {
            text = context.getString(R.string.skeuo_key_ok)
            setOnClickListener { onDone?.invoke() }
        }
        else -> SkeuoButton(context, null, 0, SkeuoMaterial.METAL).apply {
            text = key
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setOnClickListener { onKey?.invoke(key) }
        }
    }

    private companion object {
        const val DELETE = "del"
        const val DONE = "ok"
    }
}

/**
 * An analog clock: a wood (or any material, `app:skeuoMaterial`) bezel around a paper dial with
 * numerals and minute marks, and hour, minute and red second hands with their shadows. The dial is
 * drawn once into a bitmap; only the hands are drawn each second, and only while the clock is on
 * screen. TalkBack reads the time.
 */
class SkeuoClock @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    /**
     * Show the second hand. It ticks once a second while the clock is on screen, which redraws the
     * window each second; without it the clock redraws once a minute.
     */
    var showSeconds = true
        set(value) { field = value; reschedule() }

    private val material: SkeuoMaterial
    private val faceSize: Float
    private val bezel: SoftSurfaceDrawable
    private val paperFace = SoftSurfaceDrawable()
    private var dial: Bitmap? = null
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val hand = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val handShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; color = Ink.withAlpha(Color.BLACK, 0.3f) }
    private val cap = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = context.getColor(R.color.skeuo_paper_ink)
    private val red = 0xFFC62828.toInt()
    private val calendar = Calendar.getInstance()
    private val seen = Rect()
    private var running = false
    private var lastMinute = -1

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            if (getGlobalVisibleRect(seen)) invalidate()
            updateDescription()
            val now = System.currentTimeMillis()
            val step = if (showSeconds) 1000L else 60_000L
            postDelayed(this, step - now % step + 5)
        }
    }

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.SkeuoClock, defStyleAttr, 0)
        val i = a.getInt(R.styleable.SkeuoClock_skeuoMaterial, -1)
        material = if (i < 0) SkeuoMaterial.WOOD else SkeuoMaterial.entries[i]
        faceSize = a.getDimension(R.styleable.SkeuoClock_skeuoSize, Ink.dp(context, 160f))
        showSeconds = a.getBoolean(R.styleable.SkeuoClock_skeuoShowSeconds, true)
        a.recycle()
        bezel = Skeuo.surfaceOf(context, material, faceSize, stitched = false)
        paperFace.apply {
            faceColor = context.getColor(R.color.skeuo_paper)
            facePainter = null
            rest = SoftSurfaceDrawable.Depth(inner = listOf(ShadowLayer(0f, Ink.dp(context, 2.5f), Ink.dp(context, 5f), Ink.withAlpha(Color.BLACK, 0.55f))))
        }
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        updateDescription()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = (faceSize + Ink.dp(context, Skeuo.SIDE * 2) + 0.5f).toInt()
        val h = (faceSize + Ink.dp(context, Skeuo.TOP + Skeuo.BOTTOM) + 0.5f).toInt()
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(h, heightMeasureSpec))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        dial?.recycle()
        dial = null
        cap.shader = null
    }

    private fun buildDial(): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        bezel.setBounds(0, 0, width, height)
        bezel.draw(canvas)
        val face = bezel.faceRect
        val rim = face.width() * 0.09f
        val cx = face.centerX()
        val cy = face.centerY()
        val r = face.width() / 2f - rim
        paperFace.setBounds((cx - r).toInt(), (cy - r).toInt(), (cx + r).toInt(), (cy + r).toInt())
        paperFace.cornerRadius = r
        paperFace.facePainter = null
        // The paper texture on the dial.
        Skeuo.surfaceOf(context, SkeuoMaterial.PAPER, r, stitched = false).facePainter?.let { paperFace.facePainter = it }
        paperFace.draw(canvas)
        val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; strokeCap = Paint.Cap.ROUND }
        for (m in 0 until 60) {
            val ang = Math.toRadians(m * 6.0 - 90)
            val long = m % 5 == 0
            mark.strokeWidth = Ink.dp(context, if (long) 2f else 1f)
            val r0 = r * (if (long) 0.84f else 0.89f)
            val r1 = r * 0.94f
            canvas.drawLine(cx + (r0 * cos(ang)).toFloat(), cy + (r0 * sin(ang)).toFloat(),
                cx + (r1 * cos(ang)).toFloat(), cy + (r1 * sin(ang)).toFloat(), mark)
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textAlign = Paint.Align.CENTER
            textSize = r * 0.2f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val tr = r * 0.68f
        for (n in 1..12) {
            val ang = Math.toRadians(n * 30.0 - 90)
            val x = cx + (tr * cos(ang)).toFloat()
            val y = cy + (tr * sin(ang)).toFloat() - (text.descent() + text.ascent()) / 2
            canvas.drawText(n.toString(), x, y, text)
        }
        return bmp
    }

    override fun onDraw(canvas: Canvas) {
        if (width == 0 || height == 0) return
        val d = dial ?: buildDial().also { dial = it }
        canvas.drawBitmap(d, 0f, 0f, bitmapPaint)
        val face = bezel.faceRect
        val cx = face.centerX()
        val cy = face.centerY()
        val r = face.width() / 2f * 0.91f
        calendar.timeInMillis = System.currentTimeMillis()
        val s = calendar.get(Calendar.SECOND)
        val m = calendar.get(Calendar.MINUTE) + s / 60f
        val h = calendar.get(Calendar.HOUR) + m / 60f
        val off = Ink.dp(context, 2f)
        drawHand(canvas, cx, cy, h * 30f, r * 0.5f, Ink.dp(context, 5f), ink, off)
        drawHand(canvas, cx, cy, m * 6f, r * 0.74f, Ink.dp(context, 3.5f), ink, off)
        if (showSeconds) drawHand(canvas, cx, cy, s * 6f, r * 0.82f, Ink.dp(context, 1.5f), red, off * 1.3f, tail = r * 0.18f)
        val cr = Ink.dp(context, 5f)
        if (cap.shader == null) cap.shader = RadialGradient(cx - cr * 0.3f, cy - cr * 0.3f, cr * 1.4f,
            intArrayOf(0xFFFFE9A8.toInt(), Skeuo.brass(context), 0xFF6B4A12.toInt()), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, cr, cap)
    }

    private fun drawHand(canvas: Canvas, cx: Float, cy: Float, deg: Float, len: Float, w: Float, color: Int, shadow: Float, tail: Float = len * 0.12f) {
        val ang = Math.toRadians(deg - 90.0)
        val dx = cos(ang).toFloat()
        val dy = sin(ang).toFloat()
        handShadow.strokeWidth = w
        canvas.drawLine(cx - dx * tail + shadow * 0.5f, cy - dy * tail + shadow, cx + dx * len + shadow * 0.5f, cy + dy * len + shadow, handShadow)
        hand.color = color
        hand.strokeWidth = w
        canvas.drawLine(cx - dx * tail, cy - dy * tail, cx + dx * len, cy + dy * len, hand)
    }

    private fun updateDescription() {
        calendar.timeInMillis = System.currentTimeMillis()
        val minute = calendar.get(Calendar.MINUTE)
        if (minute == lastMinute) return
        lastMinute = minute
        contentDescription = context.getString(R.string.skeuo_clock_desc, DateFormat.getTimeFormat(context).format(calendar.time))
    }

    private fun reschedule() {
        removeCallbacks(tick)
        running = isAttachedToWindow && windowVisibility == VISIBLE && isShown
        if (running) {
            invalidate()
            post(tick)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        reschedule()
    }

    override fun onDetachedFromWindow() {
        running = false
        removeCallbacks(tick)
        dial?.recycle()
        dial = null
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        reschedule()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        reschedule()
    }
}
