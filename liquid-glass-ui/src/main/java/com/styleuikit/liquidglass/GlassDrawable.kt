package com.styleuikit.liquidglass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.core.graphics.withSave

/**
 * A card face you can see the page through, blurred.
 *
 * Android has no backdrop blur for a view inside a scrolling layout: `setRenderEffect`
 * blurs the view's own content, and `Window.setBackgroundBlurRadius` applies to a window
 * behind a floating one, neither of which is a card in a list. The usual workaround -
 * screenshotting what is behind and blurring that every frame - costs a readback per frame
 * and is the reason most Android "glass" is a flat grey panel pretending.
 *
 * It is not needed here. What is behind every card is one fixed, tiled pattern, so the blur
 * can be done once, at build time, and what each card has to do is draw that blurred tile
 * *at the page's own origin* rather than at its own. [originX] and [originY] carry the
 * card's position in the window, the shader is translated back by it, and the result lines
 * up with the sharp pattern around the card exactly as frosted glass over a wall does.
 *
 * Three layers, in the order glass works: the blurred backdrop, a translucent face that
 * holds the contrast for the text on top of it, and a hairline rim that gives the pane an
 * edge. The face is not optional - the text on these cards is secondary ink at small sizes,
 * and over bare pattern it would be reading against whatever trace happened to pass under
 * it.
 */
class GlassDrawable(
    tile: Bitmap,
    /** Translucent surface over the blur. Its alpha is what the text's contrast rests on. */
    private val faceColor: Int,
    private val rimColor: Int,
    private val radiusPx: Float,
    private val rimPx: Float,
    /**
     * Rounded to half its own short side, whatever height it ends up.
     *
     * A fixed corner has to be chosen against a height, and the bar's height is not ours to
     * choose: it is Material's item height plus whatever the system font size does to the
     * label. Chosen at 28dp against an 80dp bar it read as a rounded rectangle rather than
     * a capsule, and it would read as a different shape again on a device whose text is
     * larger. Asking for a stadium asks for the shape instead of for a number.
     */
    private val stadium: Boolean = false,
    /**
     * The view whose pixels are behind this pane, where there is one.
     *
     * A card has only the page behind it and the page is a fixed tile, so the pre-blurred
     * tile is the whole truth. The bottom bar has the page *and* a list scrolling under it,
     * and muting that list with a heavier face does not make it glass - a sharp heading
     * showing through a frosted pane is the one thing that gives the trick away. Given a
     * source, the pane draws that source's own pixels, blurred, instead of the tile.
     */
    private val source: View? = null,
    /**
     * Liquid glass (see [LiquidLens]): the lens at the rim, the sheen and the lit [GlassRim] in
     * place of the single-colour hairline. Null, the default, leaves the pane as it was: the
     * blur, the face and the hairline only.
     */
    private val liquid: LiquidLens.Surface? = null,
) : Drawable() {

    private val shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    private val matrix = Matrix()

    private val backdrop = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = this@GlassDrawable.shader }
    private val face = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = faceColor }
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = rimPx
        color = rimColor
    }

    private val path = android.graphics.Path()
    private var shot: Bitmap? = null
    private var node: RenderNode? = null

    /** Fallback only: the box blur's working buffer, and the paint that saturates its result. */
    private var pixels: IntArray? = null
    private val shotPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = LiquidLens.vibrancy()
    }

    /**
     * Fallback only: [shot] holds a finished blur, taken at [layersAt] with the pane's corner at
     * [layersX], [layersY]. Reused until the pane moves or [GlassFallback.LAYERS_INTERVAL_MS]
     * passes; a draw skipped by the interval posts [refresh] so the last change still lands.
     */
    private var layersReady = false
    private var layersX = 0f
    private var layersY = 0f
    private var layersAt = 0L
    private var refreshPending = false
    private val refresh = Runnable {
        refreshPending = false
        invalidateSelf()
    }

    private val density = android.content.res.Resources.getSystem().displayMetrics.density
    private val radii = FloatArray(8)

    /** A LiquidLens.Lens, typed loosely so this class still loads below Android 13. */
    private var lens: Any? = null

    /** Guards against the source drawing this pane again while this pane is drawing it. */
    private var capturing = false

    /** Where this card sits in the window, so the tile can be drawn at the page's origin. */
    var originX: Float = 0f
    var originY: Float = 0f

    fun moveTo(x: Float, y: Float) {
        if (x == originX && y == originY) return
        originX = x
        originY = y
        invalidateSelf()
    }

    /** The corner this pane draws with, which a stadium takes from its own bounds. */
    fun radiusFor(r: RectF): Float =
        if (stadium) minOf(r.width(), r.height()) / 2f else radiusPx

    override fun draw(canvas: Canvas) {
        val r = RectF(bounds)
        val radius = radiusFor(r)
        if (!drawCapturedBackdrop(canvas, r)) {
            matrix.setTranslate(-originX, -originY)
            shader.setLocalMatrix(matrix)
            canvas.drawRoundRect(r, radius, radius, backdrop)
        }
        canvas.drawRoundRect(r, radius, radius, face)
        if (liquid != null) {
            radii.fill(radius)
            liquid.draw(canvas, r, radii)
            return
        }
        val half = rimPx / 2f
        r.inset(half, half)
        canvas.drawRoundRect(r, radius - half, radius - half, rim)
    }

    /**
     * Draw what is actually behind this pane, blurred.
     *
     * The source is redrawn into a bitmap a fifth of the size, which is both the cheap part
     * and most of the blur: scaling down and back up is a box filter, and the RenderEffect
     * on top of it only has to soften what is left. Everything is in a try: this is a second
     * draw pass over a view tree that has already drawn, and a pane that throws while
     * drawing itself would take the window down - a bar that falls back to its tile is a far
     * better failure.
     *
     * Returns false when there is nothing to capture; the pre-blurred tile is used instead.
     * Below API 31 (or with [GlassFallback] switched on) see [drawLayersBackdrop].
     */
    private fun drawCapturedBackdrop(canvas: Canvas, r: RectF): Boolean {
        val src = source ?: return false
        if (GlassFallback.enabled) return drawLayersBackdrop(canvas, r, src)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        if (!canvas.isHardwareAccelerated) return false
        if (capturing) return false
        val w = (bounds.width() * SCALE).toInt().coerceAtLeast(1)
        val h = (bounds.height() * SCALE).toInt().coerceAtLeast(1)
        return runCatching {
            val small = shot?.takeIf { it.width == w && it.height == h }
                ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { shot = it }
            small.eraseColor(0)
            val at = IntArray(2)
            src.getLocationInWindow(at)
            // The window's own corner of this pane. originX/Y is the view's corner; the pane
            // can sit inset inside it (the bar's plate), and a capture taken from the view's
            // corner would show the page shifted by that inset.
            val paneX = originX + bounds.left
            val paneY = originY + bounds.top
            capturing = true
            try {
                Canvas(small).apply {
                    scale(SCALE, SCALE)
                    // The window background first. The source is usually transparent between
                    // its cards, and a capture with holes in it lets the sharp page under the
                    // pane show straight through the blur - which is the giveaway this pane
                    // exists to avoid.
                    src.rootView?.background?.let { bg ->
                        withSave {
                            translate(-paneX, -paneY)
                            bg.draw(this)
                        }
                    }
                    // Our own position, expressed in the source's coordinates. draw() does not
                    // apply the source's own scroll (its parent does that), so a ScrollView
                    // would otherwise always hand back the top of its content.
                    translate(at[0] - paneX - src.scrollX, at[1] - paneY - src.scrollY)
                    src.draw(this)
                }
            } finally {
                capturing = false
            }

            val node = node ?: RenderNode("glass").also { node = it }
            node.setPosition(0, 0, bounds.width(), bounds.height())
            // Blurred and saturated, then bent at the rim where the platform can (Android 13+).
            val blur = LiquidLens.vibrantBlur(BLUR_PX)
            node.setRenderEffect(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && liquid != null) {
                    val l = lens as? LiquidLens.Lens ?: LiquidLens.Lens(density).also { lens = it }
                    val rad = radiusFor(r)
                    RenderEffect.createChainEffect(
                        l.effect(bounds.width().toFloat(), bounds.height().toFloat(), rad, rad),
                        blur,
                    )
                } else {
                    blur
                }
            )
            node.beginRecording().apply {
                drawBitmap(small, null, RectF(0f, 0f, bounds.width().toFloat(), bounds.height().toFloat()), null)
            }
            node.endRecording()

            val save = canvas.save()
            path.reset()
            val radius = radiusFor(r)
            path.addRoundRect(r, radius, radius, android.graphics.Path.Direction.CW)
            canvas.clipPath(path)
            canvas.translate(r.left, r.top)
            canvas.drawRenderNode(node)
            canvas.restoreToCount(save)
            true
        }.getOrDefault(false)
    }


    /**
     * The fallback's capture (see [GlassFallback]): not the source's own pixels, which would take
     * a software draw of the whole list, but the layers behind everything - the window background
     * and any full-window backdrop view - blurred on the CPU, at a fifth of the bar's size.
     *
     * Those layers stay put while the page scrolls, so the blur is kept and drawn again until
     * the bar moves (it slides away on scroll) or the interval passes. Redoing it on every draw
     * cost 2.6 ms of every frame on an Android 11 phone (RMX2001): the bar is invalidated on each
     * frame of the window, and the software draw of a full-screen photo is the expensive part,
     * not the blur. The list under the bar is hidden rather than blurred.
     */
    private fun drawLayersBackdrop(canvas: Canvas, r: RectF, src: View): Boolean {
        if (capturing) return false
        val root = src.rootView ?: return false
        val w = (bounds.width() * SCALE).toInt().coerceAtLeast(1)
        val h = (bounds.height() * SCALE).toInt().coerceAtLeast(1)
        val x = originX + bounds.left
        val y = originY + bounds.top
        return runCatching {
            val cached = shot?.takeIf { it.width == w && it.height == h }
            val now = android.os.SystemClock.uptimeMillis()
            val wait = GlassFallback.LAYERS_INTERVAL_MS - (now - layersAt)
            val small = if (cached != null && layersReady && x == layersX && y == layersY && wait > 0) {
                if (!refreshPending) {
                    refreshPending = true
                    src.postDelayed(refresh, wait)
                }
                cached
            } else {
                val bmp = cached ?: createBitmap(w, h).also { shot = it }
                val buffer = pixels?.takeIf { it.size >= w * h } ?: IntArray(w * h).also { pixels = it }
                bmp.eraseColor(0)
                layersReady = false
                capturing = true
                val drew = try {
                    Canvas(bmp).run {
                        scale(SCALE, SCALE)
                        translate(-x, -y)
                        GlassFallback.drawLayers(root, this) { false }
                    }
                } finally {
                    capturing = false
                }
                if (!drew) return@runCatching false
                GlassFallback.boxBlur(bmp, buffer, FALLBACK_BLUR)
                layersReady = true
                layersX = x
                layersY = y
                layersAt = now
                bmp
            }

            val radius = radiusFor(r)
            path.reset()
            path.addRoundRect(r, radius, radius, android.graphics.Path.Direction.CW)
            canvas.withClip(path) { drawBitmap(small, null, r, shotPaint) }
            true
        }.getOrDefault(false)
    }

    /**
     * Whether the pane casts the platform shadow of the view it is the background of (that view's
     * elevation). Off by default. The pane always draws an opaque picture first - the blurred
     * backdrop or the tile - so the shadow, which a platform casts under the whole shape, never
     * shows through it. See [BottomNav.depth].
     */
    var castsShadow: Boolean = false
        set(value) {
            field = value
            invalidateSelf()
        }

    override fun getOutline(outline: android.graphics.Outline) {
        if (!castsShadow) return super.getOutline(outline)
        val radius = radiusFor(RectF(bounds))
        outline.setRoundRect(bounds, radius)
        outline.alpha = 1f
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Drawable", ReplaceWith("PixelFormat.TRANSLUCENT"))
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        /** The backdrop is captured at a fifth, which is most of the blur and all of the speed. */
        private const val SCALE = 0.2f

        /** On the downscaled capture, so about five times this on screen. */
        private const val BLUR_PX = 11f

        /** The fallback's box radius at the same scale: three passes of it come close to BLUR_PX. */
        private const val FALLBACK_BLUR = 6

        /** One decode for every pane on screen, cards and the bar alike. */
        @Volatile
        private var blurred: Bitmap? = null

        fun tile(context: android.content.Context): Bitmap =
            blurred ?: synchronized(this) {
                blurred ?: android.graphics.BitmapFactory.decodeResource(
                    context.resources, com.styleuikit.liquidglass.R.drawable.lg_tile_circuit_blur
                ).also { blurred = it }
            }

        /**
         * A pane that keeps itself aligned with the page as its view moves.
         *
         * Every glass surface needs this, and a view that forgets it is a pane whose
         * backdrop slides against the wall behind it - which is exactly what the bottom bar
         * would do as it hides on scroll.
         */
        fun attach(view: android.view.View, pane: GlassDrawable) {
            val at = IntArray(2)
            view.viewTreeObserver.addOnPreDrawListener {
                view.getLocationInWindow(at)
                pane.moveTo(at[0].toFloat(), at[1].toFloat())
                true
            }
        }
    }
}
