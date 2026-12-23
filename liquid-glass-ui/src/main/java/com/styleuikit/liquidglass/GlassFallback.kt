package com.styleuikit.liquidglass

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.withTranslation
import kotlin.math.max
import kotlin.math.min

/**
 * Glass on a device that cannot blur the window live: everything below Android 12 (API 31).
 *
 * The live path captures the whole view tree behind the panes and blurs it on the GPU with
 * RenderEffect. Below API 31 there is no RenderEffect, and the capture would be a software draw
 * of the entire window: about 660ms on an Android 10 kiosk, which took a home screen to 1.5fps.
 * Those devices used to skip the picture altogether, so a pane was its tint and nothing else - a
 * flat gray film over the page, and over a camera preview a gray disc.
 *
 * What this path does instead, all of it cheap enough for those devices:
 *
 * - **The layers behind everything, blurred.** Not the view tree, only what sits under all of it:
 *   the window background and any view that covers the window, such as a full-screen backdrop
 *   image ([drawLayers]). A few drawables into a bitmap an eighth of the screen's size, then a
 *   box blur on the CPU; and they rarely change, so it runs at most every [LAYERS_INTERVAL_MS].
 *   Panes then show the colours of the page behind them, as on a newer device. Content that
 *   scrolls under a pane is hidden by it rather than blurred: frosted, not clear.
 * - **A camera preview, blurred.** A [TexturePreviewBackdrop] never needed the tree draw, so its
 *   video is blurred here too (on the CPU), at the same 15Hz as on newer devices.
 * - **The same tint, sheen, border and vibrancy as the live path**, so text over glass keeps the
 *   contrast it was checked at. Only the lens at the rim (Android 13+) is missing.
 */
object GlassFallback {

    /**
     * True to use this path. Defaults to true below Android 12 and false from Android 12 up.
     *
     * Set it true on a newer device to see exactly what an older one shows (the sample app has a
     * switch for this), or for a low-end device where even the GPU capture costs too much. Set it
     * before the first screen is created; screens already showing pick it up on their next frame.
     */
    @JvmStatic
    var enabled: Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S

    /** Floor between two captures of the layers: they rarely change, and a scroll needs none. */
    internal const val LAYERS_INTERVAL_MS = 200L

    /** A view counts as a layer behind everything when it covers this share of the window. */
    private const val COVER = 0.9f

    /**
     * Draw what sits behind everything in [root]'s window into [canvas], which must already be
     * scaled so that view pixels map 1:1. Views [skip] accepts are left out with their children:
     * pass the panes, or every capture would hold the previous one.
     *
     * Drawn: the window background, then every visible view that covers the window - a view
     * group's own background, and a plain view in full (a backdrop ImageView). Children of a
     * covering group are visited; anything that does not cover the window is not drawn, which
     * is what keeps this to a handful of draws. Video surfaces are skipped: a software canvas
     * cannot draw them (see [TexturePreviewBackdrop] for the camera).
     *
     * Returns false if nothing at all was drawn.
     */
    internal fun drawLayers(root: View, canvas: Canvas, skip: (View) -> Boolean): Boolean {
        if (root.width == 0 || root.height == 0) return false
        var drew = false
        root.background?.let { bg ->
            if (bg.bounds.isEmpty) bg.setBounds(0, 0, root.width, root.height)
            drew = runCatching { bg.draw(canvas) }.isSuccess
        }
        if (root is ViewGroup) {
            val rootAt = IntArray(2)
            root.getLocationInWindow(rootAt)
            val at = IntArray(2)
            for (i in 0 until root.childCount) {
                drew = layer(root.getChildAt(i), root, canvas, skip, rootAt, at) || drew
            }
        }
        return drew
    }

    private fun layer(
        v: View,
        root: View,
        canvas: Canvas,
        skip: (View) -> Boolean,
        rootAt: IntArray,
        at: IntArray,
    ): Boolean {
        if (v.visibility != View.VISIBLE || v.alpha <= 0f || skip(v)) return false
        if (v is TextureView || v is SurfaceView) return false
        if (v.width < root.width * COVER || v.height < root.height * COVER) return false
        v.getLocationInWindow(at)
        val x = (at[0] - rootAt[0]).toFloat()
        val y = (at[1] - rootAt[1]).toFloat()
        if (v !is ViewGroup) {
            // draw() expects its parent to have applied the view's own scroll already.
            return runCatching { canvas.withTranslation(x - v.scrollX, y - v.scrollY) { v.draw(this) } }.isSuccess
        }
        var drew = false
        v.background?.let { bg ->
            if (bg.bounds.isEmpty) bg.setBounds(0, 0, v.width, v.height)
            drew = runCatching { canvas.withTranslation(x, y) { bg.draw(this) } }.isSuccess
        }
        for (i in 0 until v.childCount) drew = layer(v.getChildAt(i), root, canvas, skip, rootAt, at) || drew
        return drew
    }

    /**
     * Blur [bmp] into [into] (the same size; by default [bmp] itself) on the CPU. Three box
     * passes approximate a Gaussian closely enough at capture scale, and each pass is a running
     * sum, so the work is linear in pixels rather than in radius. [buffer] must hold at least
     * width x height ints.
     */
    internal fun boxBlur(bmp: Bitmap, buffer: IntArray, radius: Int, into: Bitmap = bmp) {
        val w = bmp.width
        val h = bmp.height
        if (w < 3 || h < 3 || buffer.size < w * h || into.width != w || into.height != h) return
        bmp.getPixels(buffer, 0, w, 0, 0, w, h)
        val r = max(1, min(radius, min(w, h) / 2))
        repeat(3) {
            blurRows(buffer, w, h, r)
            blurColumns(buffer, w, h, r)
        }
        into.setPixels(buffer, 0, w, 0, 0, w, h)
    }

    private fun blurRows(pixels: IntArray, w: Int, h: Int, r: Int) {
        val out = IntArray(w)
        for (y in 0 until h) {
            val row = y * w
            var a = 0; var rr = 0; var g = 0; var b = 0; var n = 0
            for (x in -r..r) {
                val p = pixels[row + x.coerceIn(0, w - 1)]
                a += p ushr 24 and 0xFF; rr += p shr 16 and 0xFF; g += p shr 8 and 0xFF; b += p and 0xFF; n++
            }
            for (x in 0 until w) {
                out[x] = (a / n shl 24) or (rr / n shl 16) or (g / n shl 8) or (b / n)
                val add = pixels[row + (x + r + 1).coerceIn(0, w - 1)]
                val sub = pixels[row + (x - r).coerceIn(0, w - 1)]
                a += (add ushr 24 and 0xFF) - (sub ushr 24 and 0xFF)
                rr += (add shr 16 and 0xFF) - (sub shr 16 and 0xFF)
                g += (add shr 8 and 0xFF) - (sub shr 8 and 0xFF)
                b += (add and 0xFF) - (sub and 0xFF)
            }
            System.arraycopy(out, 0, pixels, row, w)
        }
    }

    private fun blurColumns(pixels: IntArray, w: Int, h: Int, r: Int) {
        val out = IntArray(h)
        for (x in 0 until w) {
            var a = 0; var rr = 0; var g = 0; var b = 0; var n = 0
            for (y in -r..r) {
                val p = pixels[y.coerceIn(0, h - 1) * w + x]
                a += p ushr 24 and 0xFF; rr += p shr 16 and 0xFF; g += p shr 8 and 0xFF; b += p and 0xFF; n++
            }
            for (y in 0 until h) {
                out[y] = (a / n shl 24) or (rr / n shl 16) or (g / n shl 8) or (b / n)
                val add = pixels[(y + r + 1).coerceIn(0, h - 1) * w + x]
                val sub = pixels[(y - r).coerceIn(0, h - 1) * w + x]
                a += (add ushr 24 and 0xFF) - (sub ushr 24 and 0xFF)
                rr += (add shr 16 and 0xFF) - (sub shr 16 and 0xFF)
                g += (add shr 8 and 0xFF) - (sub shr 8 and 0xFF)
                b += (add and 0xFF) - (sub and 0xFF)
            }
            for (y in 0 until h) pixels[y * w + x] = out[y]
        }
    }
}
