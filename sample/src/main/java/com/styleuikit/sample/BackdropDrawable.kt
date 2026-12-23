package com.styleuikit.sample

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.graphics.withClip
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The window background, in one of the [Style]s the page can switch between.
 *
 * Glass is only visible against something, and each style shows it a different way. The photos
 * are what glass sits on in a real app - a city, a night street, mountains, a coast - and show the
 * panes picking up real colour and detail. Aurora is large saturated colour; Stripes are straight
 * edges, which the lens at each pane's rim bends. It is the window background rather than a view
 * so it runs under the status bar too, and so GlassSource's capture of the decor view picks it up.
 *
 * A photo carries a veil - white in light theme, black in dark - so the section text that sits
 * straight on the page (rather than on glass) keeps its contrast over the photo's darkest or
 * brightest parts. The styles that are drawn rather than photographed choose their colours by
 * lightness for the same reason.
 *
 * Photos: Unsplash licence, via Lorem Picsum. City - Kevin Young; Night - Wojtek Witkowski;
 * Mountains - Christian Joudrey; Coast - Joseph Barrientos; Trees - Sven Schlager.
 */
class BackdropDrawable(context: Context, private val style: Style) : Drawable() {

    /**
     * [darkVeil] scales the black veil of the dark theme for one photo. Trees is a dark forest:
     * light text keeps ~15:1 on it under a 0.6 veil, so the forest can show through. The light
     * theme keeps the full white veil, which dark text on green moss needs for 4.5:1.
     */
    enum class Style(@StringRes val label: Int, @DrawableRes val photo: Int = 0, val darkVeil: Float = 1f) {
        CITY(R.string.bg_city, R.drawable.bg_photo_city),
        NIGHT(R.string.bg_night, R.drawable.bg_photo_night),
        MOUNTAINS(R.string.bg_mountains, R.drawable.bg_photo_mountains),
        COAST(R.string.bg_coast, R.drawable.bg_photo_coast),
        TREES(R.string.bg_trees, R.drawable.bg_photo_trees, darkVeil = 0.6f),
        AURORA(R.string.bg_aurora),
        STRIPES(R.string.bg_stripes),
    }

    private val dark = context.resources.configuration.uiMode and
        Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    private val density = context.resources.displayMetrics.density

    private val photo: Bitmap? = if (style.photo != 0) {
        BitmapFactory.decodeResource(context.resources, style.photo)
    } else {
        null
    }
    private val photoPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val photoMatrix = Matrix()
    private val veil = Paint()

    /** Centre and radius as fractions of the window, so the composition holds on any size. */
    private class Blob(val x: Float, val y: Float, val r: Float, val color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    }

    private val blobs: List<Blob> = if (style != Style.AURORA) emptyList() else if (dark) listOf(
        Blob(0.15f, 0.06f, 0.95f, 0xE64338CA.toInt()),
        Blob(1.00f, 0.26f, 0.85f, 0xCCBE185D.toInt()),
        Blob(0.00f, 0.50f, 0.90f, 0xCC0E7490.toInt()),
        Blob(0.95f, 0.70f, 0.85f, 0xB3B45309.toInt()),
        Blob(0.25f, 0.92f, 0.90f, 0xCC6D28D9.toInt()),
    ) else listOf(
        Blob(0.15f, 0.06f, 0.95f, 0xFFA5B4FC.toInt()),
        Blob(1.00f, 0.26f, 0.85f, 0xFFF9A8D4.toInt()),
        Blob(0.00f, 0.50f, 0.90f, 0xFF67E8F9.toInt()),
        Blob(0.95f, 0.70f, 0.85f, 0xFFFDE68A.toInt()),
        Blob(0.25f, 0.92f, 0.90f, 0xFFC4B5FD.toInt()),
    )

    private val stripeColors = if (dark) {
        intArrayOf(0xFF3730A3.toInt(), 0xFF9D174D.toInt(), 0xFF155E75.toInt(), 0xFF92400E.toInt(), 0xFF5B21B6.toInt())
    } else {
        intArrayOf(0xFFA5B4FC.toInt(), 0xFFF9A8D4.toInt(), 0xFF67E8F9.toInt(), 0xFFFDE68A.toInt(), 0xFFC4B5FD.toInt())
    }

    private val base = Paint()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grid = Paint().apply {
        strokeWidth = density
        color = if (dark) 0x14FFFFFF else 0x140F172A
    }

    private val step = 28 * density

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        base.shader = LinearGradient(
            0f, bounds.top.toFloat(), 0f, bounds.top + h,
            if (dark) intArrayOf(0xFF070B18.toInt(), 0xFF0B1024.toInt(), 0xFF070B18.toInt())
            else intArrayOf(0xFFE0E7FF.toInt(), 0xFFFCE7F3.toInt(), 0xFFCFFAFE.toInt()),
            null, Shader.TileMode.CLAMP,
        )
        blobs.forEach { b ->
            b.paint.shader = RadialGradient(
                bounds.left + b.x * w, bounds.top + b.y * h, b.r * w,
                intArrayOf(b.color, b.color and 0x00FFFFFF), null, Shader.TileMode.CLAMP,
            )
        }
        photo?.let { bmp ->
            // Centre-crop: fill the window, keep the photo's proportions, cut the overflow.
            val scale = max(w / bmp.width, h / bmp.height)
            photoMatrix.setScale(scale, scale)
            photoMatrix.postTranslate(
                bounds.left + (w - bmp.width * scale) / 2f,
                bounds.top + (h - bmp.height * scale) / 2f,
            )
            // Heavier at the top, where the header sits over the brightest sky, and lighter
            // further down so the photo still reads as a photo.
            veil.shader = LinearGradient(
                0f, bounds.top.toFloat(), 0f, bounds.top + h,
                if (dark) intArrayOf(veilOf(0xA6, 0x000000), veilOf(0x99, 0x000000), veilOf(0xA6, 0x000000))
                else intArrayOf(veilOf(0x99, 0xFFFFFF), veilOf(0x80, 0xFFFFFF), veilOf(0x8C, 0xFFFFFF)),
                null, Shader.TileMode.CLAMP,
            )
        }
    }

    private fun veilOf(alpha: Int, rgb: Int): Int =
        ((alpha * (if (dark) style.darkVeil else 1f)).roundToInt() shl 24) or rgb

    override fun draw(canvas: Canvas) {
        val b = bounds
        val bmp = photo
        if (bmp != null) {
            canvas.drawBitmap(bmp, photoMatrix, photoPaint)
            canvas.drawRect(b, veil)
            return
        }
        when (style) {
            Style.STRIPES -> drawStripes(canvas, b)
            else -> {
                canvas.drawRect(b, base)
                blobs.forEach { canvas.drawRect(b, it.paint) }
                drawGrid(canvas, b)
            }
        }
    }

    /** Diagonal bands: straight edges are what make the bend at a pane's rim easy to see. */
    private fun drawStripes(canvas: Canvas, b: Rect) {
        val band = 56 * density
        val span = hypot(b.width().toFloat(), b.height().toFloat())
        canvas.withClip(b) {
            rotate(-30f, b.exactCenterX(), b.exactCenterY())
            var x = b.exactCenterX() - span
            var i = 0
            while (x < b.exactCenterX() + span) {
                fill.color = stripeColors[i % stripeColors.size]
                drawRect(x, b.exactCenterY() - span, x + band, b.exactCenterY() + span, fill)
                x += band
                i++
            }
        }
    }

    private fun drawGrid(canvas: Canvas, b: Rect) {
        var x = b.left + step / 2
        while (x < b.right) {
            canvas.drawLine(x, b.top.toFloat(), x, b.bottom.toFloat(), grid)
            x += step
        }
        var y = b.top + step / 2
        while (y < b.bottom) {
            canvas.drawLine(b.left.toFloat(), y, b.right.toFloat(), y, grid)
            y += step
        }
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Drawable", ReplaceWith("PixelFormat.OPAQUE"))
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
