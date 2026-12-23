package com.styleuikit.skeuo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.View
import androidx.annotation.ColorInt
import com.styleuikit.core.Ink
import com.styleuikit.core.Motion
import com.styleuikit.core.PressFeel
import com.styleuikit.core.ShadowLayer
import com.styleuikit.core.SoftSurfaceDrawable
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

/** The real-world materials a skeuomorphic part can be made of. */
enum class SkeuoMaterial { LEATHER, PAPER, WOOD, METAL, GLASS, PLASTIC }

/**
 * Skeuomorphic materials, textures and surfaces.
 *
 * Every material is drawn from a small texture made in code once (no image assets, nothing to
 * download) and cached, then lit like a real object: a light top edge and a dark bottom edge (the
 * bevel), a soft light-to-shade gradient across the face, and a short, dark contact shadow plus a
 * wider ambient one below. A press is physical: the shadows shrink, the light flips (the face now
 * faces away from it) and the label drops by a pixel or two. Leather is stitched; metal has a
 * specular band; glass and plastic have a gloss on their top half.
 *
 * Shadows need room: every skeuo view keeps [SIDE], [TOP] and [BOTTOM] inside its bounds;
 * `@dimen/skeuo_bleed` is minus the side room.
 */
object Skeuo {

    const val SIDE = 8f
    const val TOP = 4f
    const val BOTTOM = 12f

    @ColorInt fun pageInk(c: Context) = Ink.color(c, R.attr.skeuoColorPageInk, R.color.skeuo_page_ink)
    @ColorInt fun pageMuted(c: Context) = Ink.color(c, R.attr.skeuoColorPageMuted, R.color.skeuo_page_muted)
    @ColorInt fun brass(c: Context) = Ink.color(c, R.attr.skeuoColorBrass, R.color.skeuo_brass)
    @ColorInt fun led(c: Context) = Ink.color(c, R.attr.skeuoColorLed, R.color.skeuo_led)
    @ColorInt fun danger(c: Context) = c.getColor(R.color.skeuo_red)

    fun isDark(c: Context) = c.resources.getBoolean(R.bool.skeuo_dark)

    /** The material's own colour (its average, for ink and tints). */
    @ColorInt fun baseOf(c: Context, m: SkeuoMaterial): Int = c.getColor(when (m) {
        SkeuoMaterial.LEATHER -> R.color.skeuo_leather
        SkeuoMaterial.PAPER -> R.color.skeuo_paper
        SkeuoMaterial.WOOD -> R.color.skeuo_wood
        SkeuoMaterial.METAL -> R.color.skeuo_metal
        SkeuoMaterial.GLASS -> R.color.skeuo_glass
        SkeuoMaterial.PLASTIC -> R.color.skeuo_plastic
    })

    /** Ink for text and icons on [m] (or on a plastic [tint]); every pair is at least 4.5:1. */
    @ColorInt fun inkOn(c: Context, m: SkeuoMaterial, @ColorInt tint: Int? = null): Int = when (m) {
        SkeuoMaterial.LEATHER, SkeuoMaterial.WOOD -> c.getColor(R.color.skeuo_cream)
        SkeuoMaterial.PAPER -> c.getColor(R.color.skeuo_paper_ink)
        SkeuoMaterial.METAL -> c.getColor(R.color.skeuo_metal_ink)
        SkeuoMaterial.GLASS -> pageInk(c)
        SkeuoMaterial.PLASTIC -> Ink.inkOn(tint ?: baseOf(c, m))
    }

    /** A pressed-in letter look: a light line under dark ink, a dark one under light ink. */
    fun emboss(view: android.widget.TextView, @ColorInt ink: Int) {
        val light = Ink.isLight(ink)
        view.setShadowLayer(Ink.dp(view.context, 1f), 0f, Ink.dp(view.context, if (light) -0.8f else 0.8f),
            if (light) Ink.withAlpha(Color.BLACK, 0.55f) else Ink.withAlpha(Color.WHITE, 0.6f))
    }

    // ---- Surfaces ----

    /**
     * A part made of [m]: textured face, lighting, bevel, stitching (leather), and the contact +
     * ambient shadows, with a pressed state the view cross-fades to via [SoftSurfaceDrawable.fraction].
     * [inset] makes a recess (a slot, a well) instead of a raised part.
     */
    fun surfaceOf(
        c: Context,
        m: SkeuoMaterial,
        radius: Float,
        pressable: Boolean = false,
        inset: Boolean = false,
        stitched: Boolean = m == SkeuoMaterial.LEATHER,
        @ColorInt tint: Int? = null,
    ): SoftSurfaceDrawable {
        val d = SoftSurfaceDrawable()
        val dp = c.resources.displayMetrics.density
        val black = Color.BLACK
        if (inset) {
            d.rest = SoftSurfaceDrawable.Depth(
                outer = listOf(ShadowLayer(0f, 1f * dp, 1f * dp, Ink.withAlpha(Color.WHITE, if (isDark(c)) 0.08f else 0.25f))),
                inner = listOf(ShadowLayer(0f, 3f * dp, 5f * dp, Ink.withAlpha(black, 0.6f))),
            )
        } else {
            d.rest = SoftSurfaceDrawable.Depth(outer = listOf(
                ShadowLayer(0f, 1.2f * dp, 1.6f * dp, Ink.withAlpha(black, 0.5f)),
                ShadowLayer(0f, 4f * dp, 7f * dp, Ink.withAlpha(black, 0.35f)),
            ))
            if (pressable) d.pressed = SoftSurfaceDrawable.Depth(outer = listOf(
                ShadowLayer(0f, 0.5f * dp, 1f * dp, Ink.withAlpha(black, 0.45f)),
            ))
        }
        d.faceColor = tint ?: baseOf(c, m)
        d.facePainter = MaterialPainter(c, m, tint)
        d.overlayPainter = LightPainter(c, m, d, inset, stitched)
        d.cornerRadius = radius
        d.setInsets(SIDE * dp, TOP * dp, SIDE * dp, BOTTOM * dp)
        return d
    }

    /** The desk the page sits on: wood, darker towards the edges. Use as a screen's background. */
    fun page(c: Context): Drawable = PageDrawable(c)

    /**
     * Builds the desk and material textures on a background thread, so a screen's first frame does
     * not wait for them. Call it early: in `Application.onCreate`, or before `setContentView`. A part
     * that needs a texture still being built waits for that one only. Safe to call more than once.
     */
    fun prewarm(c: Context) {
        // The colours depend on the theme (light or dark), so read them from the caller's context.
        val page = c.getColor(R.color.skeuo_page_light) to c.getColor(R.color.skeuo_page_dark)
        val bases = SkeuoMaterial.entries.associateWith { baseOf(c, it) }
        Thread({
            Textures.pageOf(page.first, page.second)
            for (m in listOf(SkeuoMaterial.LEATHER, SkeuoMaterial.PAPER, SkeuoMaterial.WOOD, SkeuoMaterial.METAL)) {
                Textures.ofBase(m, bases.getValue(m))
            }
        }, "skeuo-textures").apply { priority = Thread.NORM_PRIORITY - 1 }.start()
    }

    /** The skeuo press: fast down like a real switch, a little give on the way back, no scaling. */
    fun press(view: View, onFraction: (Float) -> Unit) = PressFeel(view, onFraction).apply {
        sinkDp = 0f
        downMs = 60L
        upMs = Motion.SHORT + 40
        upInterpolator = Motion.Spring(bounce = 0.06f, wobbles = 1f)
    }

    fun padInside(view: View, content: IntArray) {
        val c = view.context
        view.setPaddingRelative(Ink.px(c, SIDE) + content[0], Ink.px(c, TOP) + content[1],
            Ink.px(c, SIDE) + content[2], Ink.px(c, BOTTOM) + content[3])
    }

    fun userPadding(view: View) = intArrayOf(view.paddingStart, view.paddingTop, view.paddingEnd, view.paddingBottom)

    // ---- Painters ----

    /** Fills the face with the material's texture (or, for glass and plastic, its tint). */
    private class MaterialPainter(c: Context, private val m: SkeuoMaterial, tint: Int?) : SoftSurfaceDrawable.FacePainter {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tint ?: baseOf(c, m) }
        private val matrix = Matrix()
        private val base = tint ?: baseOf(c, m)
        // Fetched at the first draw, not at inflation: by then Skeuo.prewarm has usually built it.
        private var fetched = false

        override fun paint(canvas: Canvas, face: RectF, path: Path, radius: Float) {
            if (!fetched) {
                fetched = true
                Textures.ofBase(m, base)?.let { paint.shader = BitmapShader(it, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
            }
            paint.shader?.let {
                matrix.setTranslate(face.left, face.top)
                it.setLocalMatrix(matrix)
            }
            canvas.drawPath(path, paint)
        }
    }

    /** Lighting, bevel, gloss and stitching over the face; flips when pressed. */
    private class LightPainter(
        c: Context,
        private val m: SkeuoMaterial,
        private val d: SoftSurfaceDrawable,
        private val inset: Boolean,
        private val stitched: Boolean,
    ) : SoftSurfaceDrawable.FacePainter {
        private val dp = c.resources.displayMetrics.density
        private val shade = Paint(Paint.ANTI_ALIAS_FLAG)
        private val gloss = Paint(Paint.ANTI_ALIAS_FLAG)
        private val bevel = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f * dp }
        private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f * dp
            color = Ink.withAlpha(Color.BLACK, if (m == SkeuoMaterial.GLASS) 0.25f else 0.45f)
        }
        private val stitch = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.3f * dp
            strokeCap = Paint.Cap.ROUND
            pathEffect = DashPathEffect(floatArrayOf(5f * dp, 3.5f * dp), 0f)
            color = Ink.withAlpha(c.getColor(R.color.skeuo_stitch), 0.85f)
        }
        private val stitchShadow = Paint(stitch).apply { color = Ink.withAlpha(Color.BLACK, 0.45f) }
        private val r = RectF()
        private var lastH = -1f
        private var lastF = -1f

        override fun paint(canvas: Canvas, face: RectF, path: Path, radius: Float) {
            val f = if (inset) 1f else d.fraction
            // Light from above: lighter top, darker bottom. Pressed, the face tilts away: it flips.
            if (face.height() != lastH || f != lastF) {
                lastH = face.height(); lastF = f
                // Leather and wood carry light ink: a soft top light keeps it at 4.5:1 or more.
                val top = when (m) { SkeuoMaterial.GLASS -> 0.22f; SkeuoMaterial.LEATHER, SkeuoMaterial.WOOD -> 0.08f; else -> 0.16f }
                val bottom = 0.22f
                val a = Ink.withAlpha(Color.WHITE, top * (1f - f))
                val b = Ink.withAlpha(Color.BLACK, bottom * (1f - f) + 0.1f * f)
                val a2 = Ink.withAlpha(Color.BLACK, 0.18f * f)
                shade.shader = LinearGradient(0f, face.top, 0f, face.bottom,
                    intArrayOf(if (f > 0.5f) a2 else a, Color.TRANSPARENT, b), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
                bevel.shader = LinearGradient(0f, face.top, 0f, face.bottom,
                    if (inset) intArrayOf(Ink.withAlpha(Color.BLACK, 0.55f), Ink.withAlpha(Color.WHITE, 0.25f))
                    else intArrayOf(Ink.withAlpha(Color.WHITE, 0.55f * (1f - f)), Ink.withAlpha(Color.BLACK, 0.35f)),
                    null, Shader.TileMode.CLAMP)
                if (m == SkeuoMaterial.GLASS || m == SkeuoMaterial.PLASTIC || m == SkeuoMaterial.METAL) {
                    val strength = when (m) { SkeuoMaterial.METAL -> 0.32f; SkeuoMaterial.GLASS -> 0.45f; else -> 0.4f } * (1f - 0.6f * f)
                    gloss.shader = if (m == SkeuoMaterial.METAL)
                        LinearGradient(0f, face.top, 0f, face.bottom,
                            intArrayOf(Color.TRANSPARENT, Ink.withAlpha(Color.WHITE, strength), Color.TRANSPARENT, Color.TRANSPARENT),
                            floatArrayOf(0f, 0.28f, 0.55f, 1f), Shader.TileMode.CLAMP)
                    else LinearGradient(0f, face.top, 0f, face.top + face.height() * 0.5f,
                        Ink.withAlpha(Color.WHITE, strength), Ink.withAlpha(Color.WHITE, 0.04f), Shader.TileMode.CLAMP)
                }
            }
            canvas.drawPath(path, shade)
            if (gloss.shader != null) {
                if (m == SkeuoMaterial.METAL) canvas.drawPath(path, gloss)
                else {
                    // The gloss is the top half of a slightly smaller shape: a reflection, not paint.
                    val inset2 = 2f * dp
                    r.set(face.left + inset2, face.top + inset2, face.right - inset2, face.centerY())
                    val rr = (radius - inset2).coerceAtLeast(0f)
                    canvas.drawRoundRect(r, rr, rr, gloss)
                }
            }
            if (stitched && face.height() > 28f * dp) {
                val s = 5.5f * dp
                r.set(face.left + s, face.top + s, face.right - s, face.bottom - s)
                val rr = (radius - s).coerceAtLeast(0f)
                canvas.save()
                canvas.translate(0f, 0.9f * dp)
                canvas.drawRoundRect(r, rr, rr, stitchShadow)
                canvas.restore()
                canvas.drawRoundRect(r, rr, rr, stitch)
            }
            val half = bevel.strokeWidth / 2f + 0.8f * dp
            r.set(face.left + half, face.top + half, face.right - half, face.bottom - half)
            val rb = (radius - half).coerceAtLeast(0f)
            canvas.drawRoundRect(r, rb, rb, bevel)
            val o = outline.strokeWidth / 2f
            r.set(face.left + o, face.top + o, face.right - o, face.bottom - o)
            val ro = (radius - o).coerceAtLeast(0f)
            canvas.drawRoundRect(r, ro, ro, outline)
        }
    }

    /** The wood desk under a whole screen, with a soft vignette. */
    private class PageDrawable(c: Context) : Drawable() {
        private val paint = Paint().apply {
            shader = BitmapShader(Textures.page(c), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        }
        private val vignette = Paint()

        override fun onBoundsChange(bounds: android.graphics.Rect) {
            val cx = bounds.exactCenterX()
            val cy = bounds.exactCenterY()
            val radius = maxOf(bounds.width(), bounds.height()) * 0.75f
            vignette.shader = RadialGradient(cx, cy, radius, intArrayOf(Color.TRANSPARENT, Ink.withAlpha(Color.BLACK, 0.35f)),
                floatArrayOf(0.55f, 1f), Shader.TileMode.CLAMP)
        }

        override fun draw(canvas: Canvas) {
            canvas.drawRect(bounds, paint)
            canvas.drawRect(bounds, vignette)
        }

        override fun setAlpha(alpha: Int) { paint.alpha = alpha }
        override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.OPAQUE
    }
}

/**
 * Material textures, made in code from tileable value noise and cached for the process (a few
 * hundred kilobytes each). Same seed, same texture. Each one is built once, on whichever thread
 * asks first; [Skeuo.prewarm] builds them on a background thread so the first frame does not wait.
 */
internal object Textures {

    private val cache = ConcurrentHashMap<String, Lazy<Bitmap>>()

    private fun cached(key: String, build: () -> Bitmap): Bitmap =
        cache.computeIfAbsent(key) { lazy(LazyThreadSafetyMode.SYNCHRONIZED, build) }.value

    fun of(c: Context, m: SkeuoMaterial, tint: Int? = null): Bitmap? = ofBase(m, tint ?: Skeuo.baseOf(c, m))

    fun ofBase(m: SkeuoMaterial, base: Int): Bitmap? {
        if (m == SkeuoMaterial.GLASS || m == SkeuoMaterial.PLASTIC) return null
        return cached("$m-$base") {
            when (m) {
                SkeuoMaterial.LEATHER -> leather(base)
                SkeuoMaterial.PAPER -> paper(base)
                SkeuoMaterial.WOOD -> wood(Ink.shade(base, -0.06f), Ink.shade(base, 0.25f), 256, 12, 1f)
                SkeuoMaterial.METAL -> metal(base)
                else -> error("no texture")
            }
        }
    }

    fun page(c: Context): Bitmap = pageOf(c.getColor(R.color.skeuo_page_light), c.getColor(R.color.skeuo_page_dark))

    fun pageOf(light: Int, dark: Int): Bitmap = cached("page-$light-$dark") { wood(light, dark, 384, 9, 1.4f) }

    /** A float in 0..1 from a pixel and a seed: cheap white noise, the same on every run. */
    private fun hash(x: Int, y: Int, seed: Int): Float {
        var h = x * 374761393 + y * 668265263 + seed * 144269504
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0xFFFFFF) / 16777216f
    }

    /** Tileable value noise with [px] x [py] lattice cells across the texture. */
    private class Noise(seed: Int, private val px: Int, private val py: Int) {
        private val v = FloatArray(px * py) { hash(it % px, it / px, seed) }

        /** [x] and [y] in lattice units, never negative. */
        fun at(x: Float, y: Float): Float {
            val xi = x.toInt()
            val yi = y.toInt()
            val fx = x - xi
            val fy = y - yi
            val sx = fx * fx * (3 - 2 * fx)
            val sy = fy * fy * (3 - 2 * fy)
            val x0 = xi % px
            val x1 = if (x0 + 1 == px) 0 else x0 + 1
            val r0 = (yi % py) * px
            val r1 = (if (yi % py + 1 == py) 0 else yi % py + 1) * px
            val a = v[r0 + x0] + (v[r0 + x1] - v[r0 + x0]) * sx
            val b = v[r1 + x0] + (v[r1 + x1] - v[r1 + x0]) * sx
            return a + (b - a) * sy
        }
    }

    private inline fun build(w: Int, h: Int, pixel: (Int, Int) -> Int): Bitmap {
        val px = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) px[y * w + x] = pixel(x, y)
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }

    /** [color] darkened (positive) or lightened (negative) by [amount]: [Ink.shade] without allocation. */
    private fun shade(color: Int, amount: Float): Int {
        val target = if (amount >= 0f) 0 else 255
        val t = abs(amount).coerceAtMost(1f)
        fun ch(c: Int) = (c + (target - c) * t).toInt()
        return (0xFF shl 24) or (ch(color shr 16 and 0xFF) shl 16) or (ch(color shr 8 and 0xFF) shl 8) or ch(color and 0xFF)
    }

    private fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(s: Int) = ((a shr s and 0xFF) + ((b shr s and 0xFF) - (a shr s and 0xFF)) * t).toInt()
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    private fun leather(base: Int): Bitmap {
        val s = 192
        val pebble = Noise(11, 28, 28)
        val tone = Noise(12, 6, 6)
        val k = 28f / s
        val kt = 6f / s
        return build(s, s) { x, y ->
            val n = pebble.at(x * k, y * k)
            // Creases run where the noise crosses its middle: the gaps between the pebbles.
            val c = 1f - (abs(n - 0.5f) / 0.09f).coerceAtMost(1f)
            val t = (tone.at(x * kt, y * kt) - 0.5f) * 0.14f
            shade(base, c * c * 0.22f + t + (hash(x, y, 13) - 0.5f) * 0.05f)
        }
    }

    private fun paper(base: Int): Bitmap {
        val s = 192
        val low = Noise(21, 4, 4)
        val mid = Noise(22, 24, 24)
        val kl = 4f / s
        val km = 24f / s
        return build(s, s) { x, y ->
            val a = (low.at(x * kl, y * kl) - 0.5f) * 0.05f
            val b = (mid.at(x * km, y * km) - 0.5f) * 0.03f
            shade(base, a + b + (hash(x, y, 23) - 0.5f) * 0.045f)
        }
    }

    /** Wood: [rings] bands down the texture, bent by noise, with fine streaks along the grain. */
    private fun wood(light: Int, dark: Int, s: Int, rings: Int, contrast: Float): Bitmap {
        val warp = Noise(31, 3, 6)
        val streak = Noise(32, 6, 96)
        // The ring profile over one period, looked up instead of sin and pow per pixel.
        val steps = 512
        val profile = FloatArray(steps) { (0.5f + 0.5f * sin(2.0 * PI * it / steps).toFloat()).pow(1.6f) }
        val kx = 3f / s
        val ky = 6f / s
        val sx = 6f / s
        val sy = 96f / s
        return build(s, s) { x, y ->
            val w = warp.at(x * kx, y * ky)
            val t = y.toFloat() / s * rings + w * 1.1f
            val g = profile[((t - floor(t)) * steps).toInt().coerceIn(0, steps - 1)]
            val k = (streak.at(x * sx, y * sy) - 0.5f) * 0.5f
            val m = (g * 0.65f * contrast + 0.15f + k * 0.4f + (hash(x, y, 33) - 0.5f) * 0.06f).coerceIn(0f, 1f)
            mix(light, dark, m)
        }
    }

    /** Brushed metal: fine streaks along x, varying from row to row. */
    private fun metal(base: Int): Bitmap {
        val w = 256
        val h = 64
        val row = Noise(41, 2, 64)
        val fine = Noise(42, 24, 64)
        return build(w, h) { x, y ->
            val a = (row.at(x * 2f / w, y * 64f / h) - 0.5f) * 0.18f
            val b = (fine.at(x * 24f / w, y * 64f / h) - 0.5f) * 0.08f
            shade(base, a + b + (hash(x, y, 43) - 0.5f) * 0.03f)
        }
    }
}
