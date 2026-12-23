package com.styleuikit.core

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import androidx.annotation.ColorInt

/**
 * The surface every soft style draws with: a rounded face, soft shadows outside it, soft shadows
 * inside it, and an optional rim. Neumorphism, clay and the physical (skeuomorphic) controls are
 * all this drawable with different numbers.
 *
 * The face sits inside the bounds by [setInsets], so the shadows have room without the parent
 * having to stop clipping. Two depths can be given: [rest] and [pressed]. [fraction] cross-fades
 * between them (raised to inset as a neumorphic button is pushed in) using only cached bitmaps, so
 * an animated press never blurs anything.
 */
class SoftSurfaceDrawable : Drawable() {

    /** The shadows of one state. */
    data class Depth(val outer: List<ShadowLayer> = emptyList(), val inner: List<ShadowLayer> = emptyList()) {
        companion object {
            val FLAT = Depth()
        }
    }

    /** Paints the face in place of the plain fill: a texture, a stitched border, a gloss. */
    fun interface FacePainter {
        fun paint(canvas: Canvas, face: RectF, path: Path, radius: Float)
    }

    // Geometry. Radius is clamped to half the short side, so a large value makes a pill or circle.
    private val insets = RectF()
    private var radiusSpec = 0f

    var rest: Depth = Depth.FLAT
        set(value) { field = value; dirty() }

    var pressed: Depth? = null
        set(value) { field = value; dirty() }

    /** 0 draws [rest], 1 draws [pressed]; in between, both, cross-faded. */
    var fraction = 0f
        set(value) {
            val v = value.coerceIn(0f, 1f)
            if (v != field) { field = v; invalidateSelf() }
        }

    @ColorInt var faceColor = 0xFFE6EBF2.toInt()
        set(value) { field = value; shaderDirty = true; invalidateSelf() }

    /** Optional top-left to bottom-right gradient over the face (soft convex look). */
    var faceGradient: IntArray? = null
        set(value) { field = value; shaderDirty = true; invalidateSelf() }

    /** Optional custom face, drawn instead of [faceColor] and [faceGradient]. */
    var facePainter: FacePainter? = null
        set(value) { field = value; invalidateSelf() }

    /** Drawn after the inner shadows: gloss, highlights, a stitched border. */
    var overlayPainter: FacePainter? = null
        set(value) { field = value; invalidateSelf() }

    @ColorInt var strokeColor = 0
        set(value) { field = value; invalidateSelf() }
    var strokeWidth = 0f
        set(value) { field = value; invalidateSelf() }

    /** Shadows fade with this (a disabled control keeps its shape, with less depth). */
    var shadowAlpha = 1f
        set(value) { field = value.coerceIn(0f, 1f); invalidateSelf() }

    private var alpha = 255
    private val face = RectF()
    private val facePath = Path()
    private var radius = 0f
    private var shaderDirty = true

    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

    // Shadows for the current size, fetched from the shared cache when something changes.
    private var restOuter: Bitmap? = null
    private var restInner: Bitmap? = null
    private var pressedOuter: Bitmap? = null
    private var pressedInner: Bitmap? = null
    private var shadowsValid = false

    /** Space between the bounds and the face, in px, per side. */
    fun setInsets(left: Float, top: Float, right: Float, bottom: Float) {
        insets.set(left, top, right, bottom)
        updateFace()
    }

    fun setInsets(all: Float) = setInsets(all, all, all, all)

    /** The face rectangle for the current bounds. */
    val faceRect: RectF get() = face

    var cornerRadius: Float
        get() = radiusSpec
        set(value) { radiusSpec = value; updateFace() }

    /** The actual radius drawn, after clamping to the face size. */
    val drawnRadius: Float get() = radius

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        updateFace()
    }

    private fun updateFace() {
        val b = bounds
        face.set(
            SoftShadow.snap(b.left + insets.left),
            SoftShadow.snap(b.top + insets.top),
            SoftShadow.snap(b.right - insets.right),
            SoftShadow.snap(b.bottom - insets.bottom),
        )
        radius = radiusSpec.coerceAtMost(minOf(face.width(), face.height()) / 2f).coerceAtLeast(0f)
        facePath.reset()
        if (!face.isEmpty) facePath.addRoundRect(face, radius, radius, Path.Direction.CW)
        shaderDirty = true
        dirty()
    }

    private fun dirty() {
        shadowsValid = false
        invalidateSelf()
    }

    private fun ensureShadows() {
        if (shadowsValid) return
        val w = bounds.width()
        val h = bounds.height()
        // The cache works in view-local space, so shift the face to the origin.
        val local = RectF(face).apply { offset(-bounds.left.toFloat(), -bounds.top.toFloat()) }
        restOuter = SoftShadow.outer(w, h, local, radius, rest.outer)
        restInner = SoftShadow.inner(w, h, local, radius, rest.inner)
        val p = pressed
        pressedOuter = p?.let { SoftShadow.outer(w, h, local, radius, it.outer) }
        pressedInner = p?.let { SoftShadow.inner(w, h, local, radius, it.inner) }
        shadowsValid = true
    }

    override fun draw(canvas: Canvas) {
        if (face.isEmpty) return
        ensureShadows()
        val f = if (pressed == null) 0f else fraction
        val shadowA = alpha / 255f * shadowAlpha
        canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        shadow(canvas, restOuter, shadowA * (1f - f))
        shadow(canvas, pressedOuter, shadowA * f)
        canvas.restore()

        val painter = facePainter
        if (painter != null) {
            painter.paint(canvas, face, facePath, radius)
        } else {
            if (shaderDirty) updateShader()
            facePaint.alpha = alpha
            canvas.drawPath(facePath, facePaint)
        }

        canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        shadow(canvas, restInner, shadowA * (1f - f))
        shadow(canvas, pressedInner, shadowA * f)
        canvas.restore()

        overlayPainter?.paint(canvas, face, facePath, radius)

        if (strokeWidth > 0f && strokeColor != 0) {
            strokePaint.color = strokeColor
            strokePaint.strokeWidth = strokeWidth
            strokePaint.alpha = (android.graphics.Color.alpha(strokeColor) * alpha / 255f).toInt()
            val half = strokeWidth / 2f
            val r = (radius - half).coerceAtLeast(0f)
            canvas.drawRoundRect(face.left + half, face.top + half, face.right - half, face.bottom - half, r, r, strokePaint)
        }
    }

    private fun shadow(canvas: Canvas, bitmap: Bitmap?, a: Float) {
        if (bitmap == null || a <= 0.004f) return
        bitmapPaint.alpha = (a * 255).toInt().coerceIn(0, 255)
        SoftShadow.draw(canvas, bitmap, bounds.width(), bounds.height(), bitmapPaint)
    }

    private fun updateShader() {
        shaderDirty = false
        val g = faceGradient
        facePaint.color = faceColor
        facePaint.shader = if (g != null && g.size >= 2 && !face.isEmpty) {
            LinearGradient(face.left, face.top, face.right, face.bottom, g, null, Shader.TileMode.CLAMP)
        } else null
    }

    override fun setAlpha(alpha: Int) {
        if (alpha != this.alpha) { this.alpha = alpha; invalidateSelf() }
    }

    override fun getAlpha(): Int = alpha

    override fun setColorFilter(colorFilter: ColorFilter?) {
        facePaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
