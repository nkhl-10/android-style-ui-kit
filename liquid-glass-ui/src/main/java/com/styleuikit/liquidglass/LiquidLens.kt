package com.styleuikit.liquidglass

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.ColorInt
import androidx.annotation.RequiresApi
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withClip
import kotlin.math.min

/**
 * What turns a frosted pane into liquid glass: the parts of the material that are not the blur.
 *
 * - **Vibrancy.** The blurred backdrop is saturated, the way light through real glass keeps its
 *   colour. A plain blur greys colours out, and a grey smear under a white veil reads as a white
 *   card rather than glass.
 * - **Lens (Android 13+).** Near the rim the pane bends what is behind it, as a thick convex edge
 *   does, with a slight colour split. This is the cue that the surface has thickness.
 * - **Sheen and rim.** A soft highlight across the top, and a [GlassRim] lit from the top left:
 *   light on two corners, shade on the other two. Without them the pane has no surface.
 *
 * One [Lens] per pane: its uniforms are the pane's own size and corners.
 */
object LiquidLens {

    /** How much the blurred backdrop is saturated. 1 is unchanged. */
    private const val SATURATION = 1.8f

    /** The colour filter that gives the blurred backdrop its vibrancy. */
    fun vibrancy(): ColorMatrixColorFilter =
        ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(SATURATION) })

    /** A blur followed by the vibrancy filter. */
    @RequiresApi(Build.VERSION_CODES.S)
    fun vibrantBlur(radius: Float): RenderEffect = RenderEffect.createColorFilterEffect(
        vibrancy(),
        RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP),
    )

    /**
     * The rim: a signed-distance rounded rectangle (separate top and bottom corners, as a bar that
     * meets the screen edge has), and a circular bezel profile, so the bend rises steeply only in
     * the last few pixels before the edge, as on a real rounded slab. Samples are pulled inward,
     * which magnifies the band next to the rim; red and blue are pulled by slightly different
     * amounts for the colour fringe.
     */
    private const val AGSL = """
        uniform shader content;
        uniform float2 size;
        uniform float rTop;
        uniform float rBot;
        uniform float bezel;
        uniform float strength;
        uniform float dispersion;

        float sdBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + float2(r, r);
            return length(max(q, float2(0.0, 0.0))) + min(max(q.x, q.y), 0.0) - r;
        }

        float sd(float2 xy) {
            float2 c = size * 0.5;
            float2 p = xy - c;
            float r = p.y < 0.0 ? rTop : rBot;
            r = min(r, min(c.x, c.y));
            return sdBox(p, c, r);
        }

        half4 main(float2 xy) {
            float inside = -sd(xy);
            float t = clamp(1.0 - inside / bezel, 0.0, 1.0);
            if (t <= 0.0) {
                return content.eval(xy);
            }
            float2 g = float2(sd(xy + float2(1.0, 0.0)) - sd(xy - float2(1.0, 0.0)),
                              sd(xy + float2(0.0, 1.0)) - sd(xy - float2(0.0, 1.0)));
            float len = length(g);
            float2 n = len > 0.0001 ? g / len : float2(0.0, 0.0);
            float k = 1.0 - sqrt(1.0 - t * t);
            float2 off = -n * strength * k;
            half4 base = content.eval(xy + off);
            half red = content.eval(xy + off * (1.0 + dispersion)).r;
            half blue = content.eval(xy + off * (1.0 - dispersion)).b;
            return half4(red, base.g, blue, base.a);
        }
    """

    /** The bend for one pane. Cheap to keep; [effect] only rebuilds when the shape changes. */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    class Lens(private val density: Float) {
        private val shader = RuntimeShader(AGSL)
        private var effect: RenderEffect? = null
        private var key = FloatArray(4)

        /** The lens for a pane of [width] x [height] px with these corner radii. */
        fun effect(width: Float, height: Float, radiusTop: Float, radiusBottom: Float): RenderEffect {
            val cached = effect
            if (cached != null && key[0] == width && key[1] == height &&
                key[2] == radiusTop && key[3] == radiusBottom
            ) return cached
            key = floatArrayOf(width, height, radiusTop, radiusBottom)
            // The bezel is a fixed physical width, but never more than a third of a small pane, so
            // a chip-sized pane is not all rim.
            val bezel = min(BEZEL_DP * density, min(width, height) / 3f).coerceAtLeast(1f)
            shader.setFloatUniform("size", width, height)
            shader.setFloatUniform("rTop", radiusTop)
            shader.setFloatUniform("rBot", radiusBottom)
            shader.setFloatUniform("bezel", bezel)
            shader.setFloatUniform("strength", bezel * STRENGTH)
            shader.setFloatUniform("dispersion", DISPERSION)
            return RenderEffect.createRuntimeShaderEffect(shader, "content").also { effect = it }
        }

        private companion object {
            const val BEZEL_DP = 18f
            const val STRENGTH = 0.6f
            const val DISPERSION = 0.12f
        }
    }

    /**
     * Sheen and rim, drawn over the tint: a soft highlight across the top of the pane, gone by its
     * middle so it never sits behind body text, and the [GlassRim] lit from the top left.
     * The sheen colour is lgColorGlassHighlight; the rim's colours and thickness are in [GlassBorder].
     */
    class Surface(context: Context) {
        @ColorInt private val highlight = GlassTokens.color(context, R.attr.lgColorGlassHighlight)
        private val rim = GlassRim(context)
        private val sheen = Paint(Paint.ANTI_ALIAS_FLAG)
        private val shape = Path()
        private var w = -1f
        private var h = -1f
        private var top = Float.NaN

        /** [rim] false draws the sheen only, for a pane that brings its own edge. */
        fun draw(canvas: Canvas, bounds: RectF, radii: FloatArray, rim: Boolean = true) {
            if (android.graphics.Color.alpha(highlight) != 0) {
                if (bounds.width() != w || bounds.height() != h || bounds.top != top) {
                    w = bounds.width()
                    h = bounds.height()
                    top = bounds.top
                    sheen.shader = LinearGradient(
                        0f, bounds.top, 0f, bounds.top + h * 0.55f,
                        intArrayOf(
                            ColorUtils.setAlphaComponent(highlight, (android.graphics.Color.alpha(highlight) * 0.28f).toInt()),
                            highlight and 0x00FFFFFF,
                        ),
                        null, Shader.TileMode.CLAMP,
                    )
                }
                shape.reset()
                shape.addRoundRect(bounds, radii, Path.Direction.CW)
                canvas.withClip(shape) { drawRect(bounds, sheen) }
            }
            if (rim) this.rim.draw(canvas, bounds, radii)
        }
    }
}
