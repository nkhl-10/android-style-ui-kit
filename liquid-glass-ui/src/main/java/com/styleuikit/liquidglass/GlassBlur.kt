package com.styleuikit.liquidglass

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.view.TextureView
import android.view.View
import android.view.ViewOutlineProvider
import android.view.ViewTreeObserver
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import java.lang.ref.WeakReference
import java.util.WeakHashMap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A surface that wants frosted glass behind it. Implemented by [GlassBlurView] and by [AppTopBar],
 * which is its own header and so paints the glass itself rather than sitting on a separate pane.
 */
interface GlassPane {
    /** The pane's own view. */
    val paneView: View

    /** True while the tree is being captured, so a pane leaves itself out of its own blur. */
    var capturing: Boolean

    /** Called when a fresh blur is ready. */
    fun onGlassReady()
}

/**
 * What sits behind the panes when the view tree cannot draw it.
 *
 * The camera screen is the case: its preview is a [TextureView], and a software canvas draws
 * nothing at all for one, so a capture of the tree comes back with a hole where the video is. A
 * backdrop replaces the tree draw for that window - the icons over a preview want the video
 * blurred behind them, which is the only thing there anyway.
 */
interface GlassBackdrop {
    /** Draw into [canvas], which is already scaled so view pixels map 1:1. False if no frame yet. */
    fun drawInto(canvas: Canvas): Boolean

    /**
     * False once whatever it reads has gone, so the source can drop it. A backdrop that outlives
     * its screen is what froze the home screen under a blurred camera frame: the capture kept
     * failing, the panes kept their last picture, and that picture was the camera.
     */
    val isLive: Boolean
        get() = true
}

/**
 * One blurred snapshot of a window, shared by every pane in it.
 *
 * Android has no "blur what is behind this view" API for a view inside your own window:
 * `View.setRenderEffect` blurs the view's own content, `decorView.setRenderEffect` blurs the whole
 * window including the bars, and `Window.setBackgroundBlurRadius` applies to a separate window,
 * which a bar inside a fragment is not. So this captures the window beneath the panes, blurs the
 * capture once, and each pane paints the slice of it that falls inside its own bounds.
 *
 * Sharing matters: the capture is a full software draw of the view tree, so a per-pane capture
 * would cost a whole extra tree draw for every bar on screen. One source per root keeps the cost
 * flat however many surfaces wear glass.
 *
 * Two rules the implementation cannot break, both learned by breaking them:
 *
 *  - **Capture into a Bitmap, never into a RenderNode.** Recording `root.draw()` into a node puts a
 *    node inside the tree that contains it; hwui recurses through `RenderNode::prepareTreeImpl`
 *    until the stack overflows and the process dies with no Java exception. RenderEffect is still
 *    used on API 31+, but on a node holding only the finished bitmap, which is acyclic.
 *  - **Leave the panes out of the capture**, or every frame blurs the previous one and the glass
 *    washes to white within seconds.
 */
class GlassSource private constructor(root: View) {

    /**
     * The window root, held weakly - and it has to be.
     *
     * [sources] is a WeakHashMap keyed on this very view, and a WeakHashMap holds only its
     * KEYS weakly; values are strong. A source that held its root in a strong field was
     * therefore a strong path from the map straight back to its own key, which is the one
     * thing that stops an entry ever being collected. Every destroyed fragment left its whole
     * view tree pinned for the life of the process, reported as a leak of the root FrameLayout.
     *
     * [unregister] already dropped the entry on the way out, but only when the last pane
     * unregistered while still attached - a view torn down without that happening kept the
     * tree alive regardless. Weak here means correctness does not depend on the teardown
     * running.
     */
    private val rootRef = WeakReference(root)

    private val panes = mutableListOf<WeakReference<GlassPane>>()

    /**
     * What the panes draw from: the capture itself on the live path (its node does the blur), or
     * on the fallback a blurred copy, so that a capture that turns out unchanged never replaces a
     * blurred picture with a sharp one.
     */
    var bitmap: Bitmap? = null
        private set
    var node: RenderNode? = null
        private set

    /** The capture target. */
    private var shot: Bitmap? = null

    /** Fallback only: the blurred copy of [shot] that [bitmap] points at. */
    private var blurred: Bitmap? = null

    /**
     * Set to blur something the view tree cannot draw - see [GlassBackdrop]. Clear it when that
     * source goes away, or the next screen blurs a frame that is no longer on it.
     */
    var backdrop: GlassBackdrop? = null
        set(value) {
            if (field === value) return
            field = value
            dirty = true
            // Ask for a frame rather than waiting for one. The screen a backdrop is cleared on is
            // usually static, and with the idle skip in place nothing else would trigger a capture
            // - which is how the home screen ended up sitting under a blurred camera frame long
            // after the camera was gone.
            panes.mapNotNull { it.get() }.forEach { it.paneView.invalidate() }
        }

    /** Screen pixels per capture pixel, measured rather than assumed: the bitmap is rounded. */
    var scaleX = DOWNSCALE.toFloat()
        private set
    var scaleY = DOWNSCALE.toFloat()
        private set

    private var canvas: Canvas? = null
    private var attached = false
    private var pixels: IntArray? = null
    private var lastBackdropAt = 0L
    private var lastLayersAt = 0L
    private var lastSignature = 0L
    private var dirty = true

    /** Fallback only: where each pane was at the last frame, to redraw the ones that moved. */
    private val drawnAt = WeakHashMap<GlassPane, Long>()
    private val location = IntArray(2)

    /** Fallback only: a capture skipped by the interval is retried once it has passed. */
    private var recapturePending = false
    private val recapture = Runnable {
        recapturePending = false
        capture()
    }

    private val preDraw = ViewTreeObserver.OnPreDrawListener {
        capture()
        true
    }

    fun register(pane: GlassPane) {
        panes.removeAll { it.get() == null || it.get() === pane }
        panes += WeakReference(pane)
        dirty = true
        if (!attached) {
            // Gone already: nothing to capture, and nothing to attach a listener to.
            val root = rootRef.get() ?: return
            root.viewTreeObserver.addOnPreDrawListener(preDraw)
            attached = true
        }
    }

    fun unregister(pane: GlassPane) {
        panes.removeAll { it.get() == null || it.get() === pane }
        if (panes.isEmpty() && attached) {
            val root = rootRef.get()
            root?.viewTreeObserver?.removeOnPreDrawListener(preDraw)
            root?.removeCallbacks(recapture)
            recapturePending = false
            drawnAt.clear()
            attached = false
            shot?.recycle()
            blurred?.recycle()
            shot = null
            blurred = null
            bitmap = null
            canvas = null
            pixels = null
            node = null
            // Still dropped eagerly so the bitmap goes now rather than at the next GC. A null
            // root means the map has already cleared the entry itself.
            if (root != null) sources.remove(root)
        }
    }

    private fun capture() {
        val live = panes.mapNotNull { it.get() }
        if (live.isEmpty()) return
        // Nothing on screen to blur behind: skip the tree draw entirely rather than burn a frame
        // on a screen whose bars are hidden.
        if (live.none { it.paneView.isShown }) return
        val root = rootRef.get() ?: return
        if (root.width == 0 || root.height == 0) return
        val fallback = GlassFallback.enabled
        if (fallback) redrawMoved(live)

        // A backdrop is live video: it changes every frame, so the fingerprint below can never stop
        // it and the rate has to be capped instead. Icons sit over the picture rather than in it -
        // 15Hz of blur behind them is indistinguishable from 60 and costs a quarter as much.
        var source = backdrop
        if (source != null && !source.isLive) {
            backdrop = null
            source = null
        }
        if (source != null) {
            val now = SystemClock.uptimeMillis()
            if (now - lastBackdropAt < BACKDROP_INTERVAL_MS) return
            lastBackdropAt = now
        } else if (fallback) {
            // The layers behind everything rarely change, and a pane that scrolls over them is
            // redrawn by redrawMoved() without a new capture.
            val now = SystemClock.uptimeMillis()
            val wait = GlassFallback.LAYERS_INTERVAL_MS - (now - lastLayersAt)
            if (!dirty && wait > 0) {
                if (!recapturePending) {
                    recapturePending = true
                    root.postDelayed(recapture, wait)
                }
                return
            }
            lastLayersAt = now
        }

        val w = (root.width / DOWNSCALE).coerceAtLeast(1)
        val h = (root.height / DOWNSCALE).coerceAtLeast(1)
        var bmp = shot
        if (bmp == null || bmp.width != w || bmp.height != h) {
            bmp?.recycle()
            // Dropped, not recycled: a pane's last frame may still be drawing it.
            blurred = null
            bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            shot = bmp
            bitmap = null
            canvas = Canvas(bmp)
            pixels = IntArray(w * h)
            dirty = true
        }
        val c = canvas ?: return
        scaleX = root.width.toFloat() / w
        scaleY = root.height.toFloat() / h

        live.forEach { it.capturing = true }
        c.save()
        c.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        c.scale(1f / scaleX, 1f / scaleY)
        // A software canvas cannot draw hardware-only content. Let it come out blank rather than
        // take the screen down - and if the backdrop has nothing to give, draw the tree instead of
        // leaving the panes on a stale picture.
        var drew = false
        if (fallback) {
            // No tree draw here (see GlassFallback): the layers behind everything, then the video.
            drew = GlassFallback.drawLayers(root, c) { v -> live.any { it.paneView === v } }
            if (source != null) drew = runCatching { source.drawInto(c) }.getOrDefault(false) || drew
        } else {
            drew = source != null && runCatching { source.drawInto(c) }.getOrDefault(false)
            if (!drew) drew = runCatching { root.draw(c) }.isSuccess
        }
        c.restore()
        live.forEach { it.capturing = false }
        if (!drew) return

        // Redrawing the panes would schedule another traversal, which would fire this listener
        // again: left unchecked the glass keeps a 24/7 kiosk at a permanent full frame rate for no
        // visible change. So stop at the capture unless what is behind the panes actually moved.
        val signature = signature(bmp)
        if (!dirty && signature == lastSignature) return
        dirty = false
        lastSignature = signature

        if (!fallback && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            prepareGpuBlur(bmp)
            bitmap = bmp
        } else {
            // Without a node the panes draw the bitmap itself: the blurred copy.
            node = null
            val out = blurred ?: createBitmap(w, h).also { blurred = it }
            pixels?.let { GlassFallback.boxBlur(bmp, it, BLUR_RADIUS, out) }
            bitmap = out
        }
        live.forEach { it.onGlassReady() }
    }

    /**
     * Redraw every pane that moved since the last frame. On the live path a pane that scrolls
     * changes the capture, which redraws it; the fallback's capture is of layers that stay put,
     * so without this a card would carry its slice of the backdrop along as it scrolled.
     */
    private fun redrawMoved(live: List<GlassPane>) {
        for (pane in live) {
            val v = pane.paneView
            v.getLocationInWindow(location)
            val at = (location[0].toLong() shl 32) or (location[1].toLong() and 0xFFFFFFFFL)
            val before = drawnAt.put(pane, at)
            if (before != null && before != at) v.invalidate()
        }
    }

    /**
     * A cheap "has this changed" fingerprint, sampled rather than complete: at capture scale a
     * stride of 11 still lands on every part of the screen, and the whole check is a few thousand
     * reads against a software draw of the entire view tree.
     */
    private fun signature(bmp: Bitmap): Long {
        val buf = pixels ?: return 0L
        bmp.getPixels(buf, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        var h = 1125899906842597L
        var i = 0
        while (i < buf.size) {
            h = h * 31 + buf[i]
            i += 11
        }
        return h
    }

    /** The finished capture, wrapped in a node so RenderEffect can blur it on the GPU. */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.S)
    private fun prepareGpuBlur(bmp: Bitmap) {
        val n = node ?: RenderNode("glass").also { node = it }
        n.setPosition(0, 0, bmp.width, bmp.height)
        // Blurred, then saturated: see LiquidLens for why a plain blur reads as a white card.
        n.setRenderEffect(LiquidLens.vibrantBlur(BLUR_RADIUS.toFloat()))
        val rc = n.beginRecording(bmp.width, bmp.height)
        rc.drawBitmap(bmp, 0f, 0f, null)
        n.endRecording()
    }

    companion object {
        /** Capture at an eighth: the blur then runs over 1/64th of the pixels. */
        const val DOWNSCALE = 8

        /** In capture pixels, so 8 here is a 64px blur on screen. */
        const val BLUR_RADIUS = 6

        /** Floor between captures of a live backdrop: 15Hz. */
        private const val BACKDROP_INTERVAL_MS = 66L

        private val sources = WeakHashMap<View, GlassSource>()

        fun of(root: View): GlassSource = sources.getOrPut(root) { GlassSource(root) }
    }
}

/**
 * The pane side of the effect: keeps a view attached to its window's [GlassSource] and paints the
 * slice of the shared blur that falls behind it.
 *
 * Paint from `dispatchDraw`, not `onDraw`: a ViewGroup with nothing of its own to draw is flagged
 * SKIP_DRAW and never reaches `onDraw`.
 */
class GlassBlur(private val pane: GlassPane) {

    private val host: View get() = pane.paneView

    /** The CPU-blurred picture (GlassFallback), saturated as the GPU path's is. */
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = LiquidLens.vibrancy()
    }
    private val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bounds = RectF()
    private val src = Rect()
    private val clip = Path()
    private val location = IntArray(2)
    private val rootLocation = IntArray(2)

    private var source: GlassSource? = null
    private var inWindow = false

    /**
     * Liquid glass rather than plain frost: the lens at the rim (Android 13+), the sheen and the
     * specular edge - see [LiquidLens]. On by default; off leaves the blur, the tint and the edge.
     * The specular edge is the [GlassBorder] rim, drawn only when the pane has no [edge] of its own.
     */
    var liquid: Boolean = true
        set(value) {
            field = value
            host.invalidate()
        }

    private val density get() = host.resources.displayMetrics.density
    private val material by lazy { LiquidLens.Surface(host.context) }
    private var paneNode: RenderNode? = null

    /** A LiquidLens.Lens, typed loosely so this class still loads below Android 13. */
    private var lens: Any? = null

    /**
     * Whether this surface is glass at all. A pane that is switched off costs nothing: it drops out
     * of the shared capture, so a screen whose only pane is hidden stops capturing altogether.
     */
    var enabled: Boolean = true
        set(value) {
            if (field == value) return
            field = value
            sync()
            host.invalidate()
        }

    /**
     * Clip radius, so the blur takes the shape of the panel in front of it. Setting this sets all
     * four corners; [cornerRadiusTop] then overrides the top two, which is what a bar that meets
     * the top of the screen needs - rounding there would leave two slivers of background above it.
     */
    var cornerRadius: Float = 0f
        set(value) {
            field = value
            if (!topSet) cornerRadiusTop = value
        }

    /** The top two corners, when they differ from the rest. */
    var cornerRadiusTop: Float = 0f
        set(value) {
            field = value
            topSet = true
        }

    private var topSet = false
    private val radii = FloatArray(8)

    /** Painted over the blur: without it a blur reads as a smear, not a surface. */
    var tintColor: Int = Color.TRANSPARENT

    /**
     * The press glow, 0 to 1: a white wash over the tint while the pane is held. [GlassPress]
     * animates it; nothing else needs to.
     */
    var glow: Float = 0f
        set(value) {
            if (field == value) return
            field = value
            host.invalidate()
        }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    /**
     * How far the pane floats over the page, in px: a soft shadow under it, drawn by the platform
     * (the render thread casts it, so it costs no frame time here). 0, the default, is no shadow.
     *
     * A platform shadow is cast by the whole shape and shows through anything translucent on top
     * of it, which a glass face is. It is only right under a pane that has its blurred picture
     * down, because that picture is opaque, so the outline is solid only while it is - see
     * [getOutline]. That needs an opaque window background, which every glass screen has.
     */
    var elevation: Float = 0f
        set(value) {
            field = value
            host.elevation = value
            host.outlineProvider = if (value > 0f) outlineProvider else ViewOutlineProvider.BACKGROUND
        }
    private val outlineProvider = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) = this@GlassBlur.getOutline(outline)
    }
    private var outlineSolid = false
    private val outlinePath = Path()
    private val outlineBox = RectF()

    /**
     * The edge and sheen, drawn over the frost and under the pane's own content. It cannot be the
     * view's background: a background is drawn before `dispatchDraw`, so the blur would cover it.
     *
     * Set, it IS the pane's edge, and the liquid material leaves its [GlassBorder] rim out: two
     * 1dp lines a pixel apart read as one thick border. A host's edge can carry meaning (a green
     * stroke for an attentive driver), so it wins. Leave it unset for the GlassBorder rim.
     */
    var edge: Drawable? = null

    fun onAttachedToWindow() {
        inWindow = true
        sync()
    }

    fun onDetachedFromWindow() {
        inWindow = false
        sync()
    }

    private fun sync() {
        // Every device joins: below API 31 the source captures only the cheap layers behind
        // everything, never the whole tree (see GlassFallback).
        val wanted = inWindow && enabled
        if (wanted && source == null) {
            val root = host.rootView ?: return
            source = GlassSource.of(root).also { it.register(pane) }
        } else if (!wanted && source != null) {
            source?.unregister(pane)
            source = null
        }
        refreshOutline()
    }

    /** Whether the opaque blurred picture is what this pane draws first. */
    private val backdropDown: Boolean get() = enabled && source?.bitmap != null

    /**
     * Re-asks the outline when the backdrop has come or gone. Panes call this from
     * `onGlassReady`; it costs nothing on a pane without [elevation].
     */
    fun refreshOutline() {
        if (elevation <= 0f) return
        if (backdropDown != outlineSolid) host.invalidateOutline()
    }

    /** The pane's own rounded shape, solid only while the backdrop is down (see [elevation]). */
    fun getOutline(outline: Outline) {
        val w = host.width
        val h = host.height
        outlineSolid = backdropDown
        if (cornerRadiusTop == cornerRadius) {
            outline.setRoundRect(0, 0, w, h, cornerRadius)
        } else {
            outlineBox.set(0f, 0f, w.toFloat(), h.toFloat())
            val r = floatArrayOf(
                cornerRadiusTop, cornerRadiusTop, cornerRadiusTop, cornerRadiusTop,
                cornerRadius, cornerRadius, cornerRadius, cornerRadius,
            )
            outlinePath.reset()
            outlinePath.addRoundRect(outlineBox, r, Path.Direction.CW)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                outline.setPath(outlinePath)
            } else {
                @Suppress("DEPRECATION")
                outline.setConvexPath(outlinePath)
            }
        }
        outline.alpha = if (outlineSolid) 1f else 0f
    }

    fun draw(canvas: Canvas) {
        if (!enabled || pane.capturing) return
        if (host.width == 0 || host.height == 0) return
        val root = host.rootView
        val s = source
        val bmp = s?.bitmap

        var left = 0f
        var top = 0f
        if (bmp != null && root != null) {
            host.getLocationInWindow(location)
            root.getLocationInWindow(rootLocation)
            left = (location[0] - rootLocation[0]).toFloat()
            top = (location[1] - rootLocation[1]).toFloat()
        }

        bounds.set(0f, 0f, host.width.toFloat(), host.height.toFloat())
        radii[0] = cornerRadiusTop; radii[1] = cornerRadiusTop   // top-left
        radii[2] = cornerRadiusTop; radii[3] = cornerRadiusTop   // top-right
        radii[4] = cornerRadius; radii[5] = cornerRadius         // bottom-right
        radii[6] = cornerRadius; radii[7] = cornerRadius         // bottom-left
        clip.reset()
        clip.addRoundRect(bounds, radii, Path.Direction.CW)

        val save = canvas.save()
        canvas.clipPath(clip)

        val node = s?.node
        if (bmp == null) {
            // No capture yet (the first frame, or nothing behind could be drawn). The tint and
            // the edge still go down, so the surface keeps its material, without the picture.
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && node != null &&
            node.hasDisplayList() && canvas.isHardwareAccelerated
        ) {
            if (liquid && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                drawLensed(canvas, s, node, left, top)
            } else {
                // The node holds the whole window at capture scale, so scale it back up and shift
                // the pane's own corner to the origin.
                canvas.save()
                canvas.scale(s.scaleX, s.scaleY)
                canvas.translate(-left / s.scaleX, -top / s.scaleY)
                canvas.drawRenderNode(node)
                canvas.restore()
            }
        } else if (s != null) {
            src.set(
                (left / s.scaleX).roundToInt().coerceIn(0, bmp.width),
                (top / s.scaleY).roundToInt().coerceIn(0, bmp.height),
                ((left + host.width) / s.scaleX).roundToInt().coerceIn(0, bmp.width),
                ((top + host.height) / s.scaleY).roundToInt().coerceIn(0, bmp.height),
            )
            if (!src.isEmpty) canvas.drawBitmap(bmp, src, bounds, bitmapPaint)
        }

        tintPaint.color = tintColor
        canvas.drawPath(clip, tintPaint)
        if (glow > 0f) {
            glowPaint.color = ColorUtils.setAlphaComponent(Color.WHITE, (GLOW_ALPHA * glow).toInt())
            canvas.drawPath(clip, glowPaint)
        }
        canvas.restoreToCount(save)

        // Sheen and specular rim: the surface of the glass, over the tint and under the content.
        if (liquid) material.draw(canvas, bounds, radii, rim = edge == null)

        // The edge goes down after the clip is lifted. It is a stroke ON the rounded rect the clip
        // is made of, so half of it lies outside that path - which cost every pane its corner arcs:
        // the straight runs survived, the four curves were clipped away, and a card read as a top
        // rule that stopped short of its own corner. Nothing here draws past the bounds, so there
        // is nothing for the clip to protect.
        edge?.let {
            it.setBounds(0, 0, host.width, host.height)
            it.draw(canvas)
        }
    }

    /**
     * The pane's slice of the shared blur, drawn through the pane's own lens. The slice is
     * recorded into a node the size of the pane, because the lens works in the pane's
     * coordinates: its rim is the pane's rim.
     */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun drawLensed(canvas: Canvas, s: GlassSource, node: RenderNode, left: Float, top: Float) {
        val w = host.width
        val h = host.height
        val pn = paneNode ?: RenderNode("glass-pane").also { paneNode = it }
        pn.setPosition(0, 0, w, h)
        val rc = pn.beginRecording(w, h)
        rc.scale(s.scaleX, s.scaleY)
        rc.translate(-left / s.scaleX, -top / s.scaleY)
        rc.drawRenderNode(node)
        pn.endRecording()
        val l = lens as? LiquidLens.Lens ?: LiquidLens.Lens(density).also { lens = it }
        pn.setRenderEffect(l.effect(w.toFloat(), h.toFloat(), cornerRadiusTop, cornerRadius))
        canvas.drawRenderNode(pn)
    }

    private companion object {
        /** The press glow at full strength: white at 18%, enough to read as light, not as a tint. */
        const val GLOW_ALPHA = 0x2E
    }
}

/**
 * The camera preview as a backdrop, read straight off the TextureView.
 *
 * `getBitmap` is a GPU readback, which is why it is taken at capture scale - a bar-sized bitmap
 * rather than a screen-sized one - and why [GlassSource] caps how often it runs.
 */
class TexturePreviewBackdrop(
    private val preview: TextureView,
    private val root: View,
) : GlassBackdrop {

    private var frame: Bitmap? = null
    private val location = IntArray(2)
    private val rootLocation = IntArray(2)
    private val dest = RectF()
    private val transform = Matrix()
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)

    override val isLive: Boolean
        get() = preview.isAttachedToWindow

    override fun drawInto(canvas: Canvas): Boolean {
        if (!preview.isAvailable || preview.width == 0 || preview.height == 0) return false
        val w = (preview.width / GlassSource.DOWNSCALE).coerceAtLeast(1)
        val h = (preview.height / GlassSource.DOWNSCALE).coerceAtLeast(1)
        var f = frame
        if (f == null || f.width != w || f.height != h) {
            f?.recycle()
            f = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            frame = f
        }
        val shot = runCatching { preview.getBitmap(f) }.getOrNull() ?: return false

        preview.getLocationInWindow(location)
        root.getLocationInWindow(rootLocation)
        val left = (location[0] - rootLocation[0]).toFloat()
        val top = (location[1] - rootLocation[1]).toFloat()

        // getBitmap hands back the surface as the camera produced it. What is on screen is that
        // surface run through the view's transform - the rotation and aspect correction the camera
        // path sets - so without it the blur shows a different part of the frame than the pixels it
        // is sitting on, which reads as the wrong colour under a button rather than as a blur.
        preview.getTransform(transform)
        canvas.save()
        canvas.translate(left, top)
        canvas.concat(transform)
        dest.set(0f, 0f, preview.width.toFloat(), preview.height.toFloat())
        canvas.drawBitmap(shot, null, dest, paint)
        canvas.restore()
        return true
    }

    fun release() {
        frame?.recycle()
        frame = null
    }
}
