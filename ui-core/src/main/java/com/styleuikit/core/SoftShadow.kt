package com.styleuikit.core

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.util.LruCache
import androidx.annotation.ColorInt
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/** One soft shadow: offset and blur radius in px, and its colour (alpha included). */
data class ShadowLayer(val dx: Float, val dy: Float, val blur: Float, @ColorInt val color: Int)

/**
 * Soft shadows for rounded shapes, drawn once into a bitmap and then reused.
 *
 * A blur is the expensive part of every soft style (neumorphism, clay, the drop shadow under a
 * leather button). Here it is paid once per shape and size: the shadows are blurred in software at
 * half resolution, where `BlurMaskFilter` works on every API level, kept in an app-wide LRU
 * cache, and drawn back as one scaled bitmap. A blur loses nothing at half size, twenty buttons of
 * the same size share one bitmap, and a frame costs a bitmap draw, not a blur.
 *
 * Outer layers fall outside the face (raised); inner layers fall inside it (inset), clipped by an
 * anti-aliased mask so the rounded edge stays smooth.
 */
object SoftShadow {

    /** The resolution shadows are blurred at, relative to the view. */
    private const val SCALE = 0.5f

    /** Big enough for a long showcase page of soft controls; trimmed oldest-first. */
    private const val MAX_BYTES = 24 * 1024 * 1024

    private data class Key(
        val width: Int,
        val height: Int,
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val radius: Float,
        val layers: List<ShadowLayer>,
        val inner: Boolean,
    )

    private val cache = object : LruCache<Key, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: Key, value: Bitmap): Int = value.allocationByteCount
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    // Clears what lies outside the face. DST_IN would only touch pixels inside the shape it draws,
    // so the outside is cleared with DST_OUT over the face's inverse instead.
    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
    }
    private val path = Path()
    private val rect = RectF()

    /**
     * The shadows of a face at [face] (in a [width] x [height] view), corner [radius], cast
     * outside it. Null when there is nothing to draw.
     */
    fun outer(width: Int, height: Int, face: RectF, radius: Float, layers: List<ShadowLayer>): Bitmap? =
        get(width, height, face, radius, layers, inner = false)

    /** The same, cast inside the face: the face reads as pressed into the surface. */
    fun inner(width: Int, height: Int, face: RectF, radius: Float, layers: List<ShadowLayer>): Bitmap? =
        get(width, height, face, radius, layers, inner = true)

    /** Draws a bitmap from [outer] or [inner] back over the full view. */
    fun draw(canvas: Canvas, bitmap: Bitmap, width: Int, height: Int, paint: Paint) {
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawBitmap(bitmap, null, rect, paint)
    }

    /** Frees every cached shadow; call from `onTrimMemory` if the app wants the memory back. */
    fun clear() = cache.evictAll()

    @Synchronized
    private fun get(
        width: Int,
        height: Int,
        face: RectF,
        radius: Float,
        layers: List<ShadowLayer>,
        inner: Boolean,
    ): Bitmap? {
        if (width <= 0 || height <= 0 || face.isEmpty || layers.isEmpty()) return null
        val key = Key(width, height, face.left, face.top, face.right, face.bottom, radius, layers, inner)
        cache.get(key)?.let { return it }
        val bitmap = render(key)
        cache.put(key, bitmap)
        return bitmap
    }

    private fun render(key: Key): Bitmap {
        val w = max(1, ceil(key.width * SCALE).toInt())
        val h = max(1, ceil(key.height * SCALE).toInt())
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val face = RectF(key.left * SCALE, key.top * SCALE, key.right * SCALE, key.bottom * SCALE)
        val r = key.radius * SCALE
        for (layer in key.layers) {
            val blur = max(0.5f, layer.blur * SCALE)
            paint.color = layer.color
            paint.maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
            val dx = layer.dx * SCALE
            val dy = layer.dy * SCALE
            if (!key.inner) {
                rect.set(face)
                rect.offset(dx, dy)
                canvas.drawRoundRect(rect, r, r, paint)
            } else {
                // A frame around the face, shifted by the offset: its blurred inner edge is the
                // shadow that falls inside. The frame is wide enough that its far edge never shows.
                val pad = blur * 3 + abs(dx) + abs(dy)
                path.reset()
                path.fillType = Path.FillType.EVEN_ODD
                path.addRect(face.left - pad, face.top - pad, face.right + pad, face.bottom + pad, Path.Direction.CW)
                path.addRoundRect(face, r, r, Path.Direction.CW)
                path.offset(dx, dy)
                canvas.drawPath(path, paint)
            }
        }
        paint.maskFilter = null
        if (key.inner) {
            path.reset()
            path.addRoundRect(face, r, r, Path.Direction.CW)
            path.fillType = Path.FillType.INVERSE_WINDING
            canvas.drawPath(path, maskPaint)
        }
        return bitmap
    }

    /** A layer list, scaled from dp to px. Handy for building specs from tokens. */
    fun dp(density: Float, vararg layers: ShadowLayer): List<ShadowLayer> = layers.map {
        ShadowLayer(it.dx * density, it.dy * density, it.blur * density, it.color)
    }

    /** Rounds [value] to a quarter pixel so near-identical sizes share a cached bitmap. */
    internal fun snap(value: Float): Float = (value * 4f).roundToInt() / 4f
}
