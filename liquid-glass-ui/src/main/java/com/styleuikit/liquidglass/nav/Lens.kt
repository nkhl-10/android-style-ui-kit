package com.styleuikit.liquidglass.nav

import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.MaterialColors
import com.google.android.material.navigation.NavigationBarView
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * The drop of glass that travels to whatever is selected.
 *
 * Material's active indicator does not move: it fades out behind one destination and fades
 * in behind another, and nothing joins the two. On a bar of five that is a reader being
 * asked to notice that a shape is somewhere else now, which is the one thing a cross-fade
 * is bad at. This is the lens from the Flutter app on the same bench, and it travels.
 *
 * Three behaviours, all of them that app's:
 *
 *  - it moves on a spring rather than a curve, so it arrives with one small overshoot and
 *    settles rather than stopping dead;
 *  - it stretches along the way. Speed lengthens it along its travel and thins it across by
 *    the square root of what it gained, so its area stays roughly put - which is what the
 *    eye reads as one body of liquid moving rather than two shapes in two frames;
 *  - it can be dragged, ticking as it crosses into each destination, with a flick carrying
 *    on into the next one.
 *
 * Written against [NavigationBarView] rather than against the bar, and with an axis, because
 * the bar and the rail are the same five destinations laid out at right angles: the bar
 * travels across and is thinner than it is long, the rail travels down and is wider than it
 * is tall. Everything else - the spring, the stretch, the drag, the glass - is one copy.
 */
internal class Lens(
    private val host: LensHost,
    /** True on the rail, where the destinations are stacked and the lens travels down. */
    private val vertical: Boolean
) {

    private val view: android.view.View get() = host.view

    private val dark =
        view.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES

    private val density = view.resources.displayMetrics.density

    /** Where the lens is, in destinations: 0 on the first, 1 on the second. */
    private var place = 0f

    /** Longer along its travel and thinner across while it is moving; 1 at rest. */
    private var stretch = 1f

    /** A little larger under a finger. */
    private var swell = 1f

    /** Whether the lens has been put somewhere yet. */
    private var placed = false

    private val spring = Spring(STIFFNESS, DAMPING_RATIO) { value, velocity ->
        place = value
        // Speed in destinations per second; a one-destination hop peaks around eight.
        stretch = 1f + min(abs(velocity) * STRETCH_PER_SPEED, STRETCH_CEILING)
        view.invalidate()
    }

    // ---- what it is made of ---------------------------------------------------------------

    private val face = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
    }

    private val themePrimary =
        MaterialColors.getColor(view, androidx.appcompat.R.attr.colorPrimary)

    /**
     * The brand colour in the glow, which a multi-tenant host sets at runtime.
     *
     * The theme attribute is only the default: an app that paints itself per tenant knows its
     * mark colour long after the theme was resolved. This reaches the glow only - never the
     * lens face - so a tenant cannot brand its way into an unreadable label.
     */
    var accent: Int = themePrimary
        set(value) {
            if (field == value) return
            field = value
            view.invalidate()
        }

    private val primary: Int get() = accent

    /**
     * The colour the lens is tinted with, which is not the brand colour.
     *
     * The bar this is copied from washes its lens with its own primary, and that app's
     * primary is a soft blue a label can be read on. This app's is the brand amber, and the
     * first dark-mode recording showed what that costs: the label of the destination the
     * lens was passing over went grey-on-gold while it passed.
     *
     * The container colour is the one Material pairs the selected label with - the label is
     * already drawn in onSecondaryContainer - so taking the lens from the same pair keeps
     * the contrast that pairing exists to guarantee, in both themes, without anybody having
     * to re-check it when the palette moves. The brand is still in the glow, which falls
     * outside the lens and so outside the text.
     */
    private val wash = MaterialColors.getColor(
        view, com.google.android.material.R.attr.colorSecondaryContainer, themePrimary
    )

    /** The label's own colour, and in the light theme the rim's: see draw(). */
    private val ink = MaterialColors.getColor(
        view, com.google.android.material.R.attr.colorOnSecondaryContainer, themePrimary
    )

    private val top = ColorUtils.compositeColors(
        tint(wash, if (dark) 0.55f else 0.42f),
        tint(WHITE, if (dark) 0.16f else 0.72f)
    )
    private val bottom = ColorUtils.compositeColors(
        tint(wash, if (dark) 0.70f else 0.58f),
        tint(WHITE, if (dark) 0.06f else 0.42f)
    )

    private val rect = RectF()
    private val capsule = RectF()
    private val tube = Path()

    // ---- where it is allowed to be ----------------------------------------------------------

    private val slots: Int get() = host.slots
    private val lastSlot: Int get() = (slots - 1).coerceAtLeast(0)

    /**
     * The row of destinations Material laid out, wherever it put it.
     *
     * Everything below is measured from these views rather than from the bar's own padding
     * box, because on the rail the two are not the same box: the rail centres its menu in
     * its height, so a lens that divided the rail's height by five sat on the first
     * destination and nowhere near the fifth. The bar fills its box and gets the same
     * answer either way.
     */
    private fun menuView(): ViewGroup? = host.row

    private fun itemAt(index: Int): View? = menuView()?.let { menu ->
        if (index in 0 until menu.childCount) menu.getChildAt(index) else null
    }

    /** The middle of a destination, along the axis the lens travels. */
    private fun centreOf(index: Int): Float =
        /*
         * The item's untranslated middle, which is exactly where its content is drawn.
         *
         * The row is nudged so that the icon and the label land on this point - that is what
         * the nudge is computed to do - so the translation must not be added again here.
         * Added anyway, the lens travelled to where the item's *box* had moved to while the
         * icon and label stayed where they were.
         */
        host.centre(index.coerceIn(0, lastSlot), vertical) ?: 0f

    /** The length of one destination along that axis. */
    private fun extent(): Float {
        val item = itemAt(0) ?: return 0f
        return (if (vertical) item.height else item.width).toFloat()
    }

    /**
     * Where the lens is on screen, for a position that is rarely a whole destination.
     *
     * Interpolated between the two it lies between, and extrapolated past the ends, so a
     * spring that overshoots the last destination overshoots along the same line the rest
     * of the travel used.
     */
    private fun lead(): Float {
        if (slots == 0) return 0f
        val lower = floor(place).toInt().coerceIn(0, (lastSlot - 1).coerceAtLeast(0))
        val from = centreOf(lower)
        val to = centreOf(lower + 1)
        val step = if (lastSlot == 0) 0f else to - from
        return from + step * (place - lower)
    }

    /** The band the checked item's icon and label occupy, across the lens's travel. */
    private fun band(): FloatArray? =
        host.band(host.checked, vertical)

    /*
     * The row is nudged after it is laid out, and the lens has to be nudged with it.
     *
     * NavInk measures the children where the layout put them, deliberately: a correction
     * computed from its own result would walk the row a little further on every frame. The
     * drawing is the other way round - it has to land where the icon and the label are
     * actually drawn - so the translation is added back here, on whichever axis it falls.
     */
    private fun crossShift(): Float = menuView()
        ?.let { if (vertical) it.translationX else it.translationY } ?: 0f

    // ---- being told where to go --------------------------------------------------------------

    fun settleOn(index: Int, velocity: Float = Float.NaN) {
        // The first destination is arrived at rather than travelled to. Launching onto
        // Reports would otherwise open with the lens sliding in from Home, which announces
        // a journey nobody made.
        if (!placed) {
            placed = true
            place = index.toFloat()
            view.invalidate()
            return
        }
        spring.to(place, index.toFloat(), velocity)
    }

    /** Where the lens would come to rest if it were let go now. */
    private val resting: Int get() = place.roundToInt().coerceIn(0, lastSlot)

    // ---- the gesture ---------------------------------------------------------------------------

    private val slop = ViewConfiguration.get(view.context).scaledTouchSlop
    private var downAt = 0f
    private var lastAt = 0f
    private var downTime = 0L
    private var dragging = false
    private var lastTick = 0

    private fun along(event: MotionEvent) = if (vertical) event.y else event.x

    /**
     * A drag is taken from the items; a tap is left to them.
     *
     * The destinations are buttons and have to stay buttons, so nothing is taken until a
     * finger has travelled further along the bar than the system's own threshold for "this
     * is a drag, not a tap". Past that the view takes the gesture and the item never sees
     * the up event, which is what stops a drag that ends over another destination from also
     * being a tap on it.
     */
    fun onIntercept(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> down(event)
            MotionEvent.ACTION_MOVE ->
                if (!dragging && abs(along(event) - downAt) > slop) {
                    begin()
                    return true
                }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                swell = 1f
                view.invalidate()
            }
        }
        return false
    }

    /** Returns true when the gesture was the lens's and the view should not look further. */
    fun onTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> down(event)
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && abs(along(event) - downAt) > slop) begin()
                if (dragging) {
                    val slot = extent()
                    if (slot > 0f) {
                        place = (place + (along(event) - lastAt) / slot)
                            .coerceIn(0f, lastSlot.toFloat())
                        // A tick each time the lens passes into another destination, which
                        // is the only feedback a finger covering the bar can actually get.
                        if (resting != lastTick) {
                            lastTick = resting
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            light(resting)
                        }
                        view.invalidate()
                    }
                    lastAt = along(event)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                swell = 1f
                if (dragging) {
                    dragging = false
                    end(event)
                    return true
                }
                view.invalidate()
            }
        }
        return false
    }

    private fun down(event: MotionEvent) {
        downAt = along(event)
        lastAt = downAt
        downTime = event.eventTime
        swell = SWELL
        view.invalidate()
    }

    private fun begin() {
        dragging = true
        lastTick = resting
        spring.stop()
        view.parent?.requestDisallowInterceptTouchEvent(true)
    }

    /**
     * A flick carries on into the next destination; a slow release stays put.
     *
     * The speed is measured over the whole gesture rather than the last frame: a finger
     * that slows to a stop before lifting has a last frame of nothing, and projecting from
     * that is how a deliberate throw lands back where it started.
     */
    private fun end(event: MotionEvent) {
        val slot = extent()
        val seconds = (event.eventTime - downTime).coerceAtLeast(1) / 1000f
        val velocity = if (slot <= 0f) 0f else (along(event) - downAt) / slot / seconds
        val landing = (place + velocity * PROJECTION_SECONDS).roundToInt().coerceIn(0, lastSlot)
        if (slots > landing) {
            /*
             * Asked for unconditionally, not only when the destination differs.
             *
             * The lit destination during a drag is set directly on the menu item, so by the
             * time the finger lifts the item the lens landed on already reports itself as
             * checked - and a guard on "is it already selected" skipped the navigation every
             * time, leaving a bar whose highlight had moved and whose screen had not. Asking
             * anyway also gives the gesture what a tap on the current destination has, which
             * is to return it to its own root.
             */
            host.commit(landing)
        }
        settleOn(landing, velocity)
    }

    /** Lights a destination without navigating to it, for the length of a drag. */
    private fun light(index: Int) {
        if (index >= slots) return
        host.light(index)
    }

    // ---- drawing ------------------------------------------------------------------------------

    fun draw(canvas: Canvas) {
        val slot = extent()
        if (slot <= 0f) return

        val plate = BottomNav.NAV_PLATE_DP * density
        capsule.set(plate, plate, view.width - plate, view.height - plate)
        if (capsule.width() <= 0f || capsule.height() <= 0f) return

        /*
         * As thick as what it is lighting, plus a constant breath.
         *
         * Tied to the icon and the label rather than to the bar's height, so the lens is the
         * same shape whatever padding Material gives an item and whatever the system font
         * size does to the label - and so it is centred on its destination rather than on
         * the bar it happens to be in.
         */
        val breath = BREATH_DP * density
        val content = band()
        val acrossStart: Float
        val acrossEnd: Float
        if (vertical) {
            /*
             * On the rail the lens is as wide as the rail, less a margin.
             *
             * Taken from the item's own ink instead, it would be as wide as that
             * destination's word - and the words are not the same length, so the lens would
             * swell and shrink as it travelled from Home to Diagnostics and back. Width that
             * depends on where it is reads as a shape that cannot make its mind up; the bar
             * has the same property for the same reason, where it is the item's width that
             * is constant and the ink that varies.
             */
            acrossStart = capsule.left + breath
            acrossEnd = capsule.right - breath
        } else if (content != null) {
            val shift = crossShift()
            acrossStart = content[0] + shift - breath
            acrossEnd = content[1] + shift + breath
        } else {
            acrossStart = capsule.top
            acrossEnd = capsule.bottom
        }
        val acrossMid = (acrossStart + acrossEnd) / 2f
        val thickness = (acrossEnd - acrossStart) * swell / sqrt(stretch)

        /*
         * Longer along its travel, thinner across, by measures that cancel.
         *
         * Length alone makes the lens look pulled apart; taking the thickness back by the
         * square root of what the length gained keeps its area roughly where it was, which
         * is what reads as one body of liquid rather than two different shapes.
         */
        /*
         * How long the lens is before any stretch.
         *
         * A destination's width on the bar, because five of them fill the bar and a lens the
         * width of one is a lens that reads as "this one". A rail destination is not like
         * that: it is as tall as an icon, a label and whatever room Material left over, and a
         * lens filling it stood a long way above the icon and below the word with nothing in
         * between. So down the rail it is the icon and the label that set the length, and the
         * leftover room stays leftover.
         */
        val travelBand = if (vertical) {
            host.band(host.checked, vertical = false)
        } else {
            null
        }
        val base = if (travelBand != null) {
            travelBand[1] - travelBand[0] + 2 * breath
        } else {
            /*
             * A little short of a whole destination, for two reasons.
             *
             * The capsule's ends are round, and a lens's corners are not where its sides
             * are: drawn the full width of a destination, the first and last lens put their
             * top and bottom corners outside that curve and the clip cut them off square -
             * one shape at the ends of the bar and another in the middle of it. Four each
             * side clears the curve, and it also stops the lens arriving at its neighbour,
             * which is what lets it read as sitting behind one destination rather than
             * filling a cell.
             */
            slot - 2 * INSET_DP * density
        }
        val length = base * stretch * swell
        val lead = lead()

        if (vertical) {
            rect.set(
                acrossMid - thickness / 2f, lead - length / 2f,
                acrossMid + thickness / 2f, lead + length / 2f
            )
        } else {
            rect.set(
                lead - length / 2f, acrossMid - thickness / 2f,
                lead + length / 2f, acrossMid + thickness / 2f
            )
        }
        val radius = min(rect.width(), rect.height()) / 2f


        /*
         * Drawn inside the capsule and nowhere else.
         *
         * The lens is as long as a destination and the end destinations run to the ends, so
         * unclipped it put its rounded corner outside the capsule's own - a drop of glass
         * sitting on the rim rather than in it. Stretch makes it worse: a flick throws the
         * lens 42% past a destination's length, and all of that overhang lands outside.
         */
        val tubeRadius = min(capsule.width(), capsule.height()) / 2f
        tube.reset()
        tube.addRoundRect(capsule, tubeRadius, tubeRadius, Path.Direction.CW)
        val clip = canvas.save()
        canvas.clipPath(tube)

        // The glow, as rings rather than a blur: a mask filter is the obvious way and the
        // one that is not drawn on every hardware canvas this app has to run on.
        val reach = GLOW_DP * density
        glow.color = tint(primary, (if (dark) GLOW_DARK else GLOW_LIGHT) / GLOW_RINGS)
        for (ring in GLOW_RINGS downTo 1) {
            val spread = reach * ring / GLOW_RINGS
            canvas.drawRoundRect(
                rect.left - spread, rect.top - spread,
                rect.right + spread, rect.bottom + spread,
                radius + spread, radius + spread, glow
            )
        }

        face.shader = LinearGradient(
            0f, rect.top, 0f, rect.bottom, top, bottom, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, face)

        // The rim is what says "edge of a lens" rather than "lighter patch": stronger above,
        // fainter below, the way a curved surface catches the room.
        /*
         * In the dark theme the rim is light; in the light theme it has to be dark.
         *
         * It was white in both - 0.85 at the top falling to 0.25 - which is the right
         * instinct for a lit edge and the wrong colour for a pale plate. White on
         * #E8E6F3 is very nearly nothing: the selected pill lost its outline entirely and
         * was left reading as a faint tint, while the same pill in the dark theme had a
         * crisp edge. The two are meant to be one control.
         *
         * So the light theme draws the rim in the ink the lens's own label is drawn in -
         * onSecondaryContainer, the other half of the pair the wash comes from - and keeps
         * the same tonal shape the dark theme has: more of it along the top edge, less
         * along the bottom. Dark-on-light and light-on-dark are the same gesture.
         *
         * Mid, not full. At 0.50 the rim measured 3.22:1 against the plate and read as a
         * drawn outline round the drop rather than as its edge. 0.38 is about 2.4:1, under
         * what WCAG 1.4.11 asks of a component boundary - which is acceptable here and only
         * here, because the boundary is not what tells a reader which tab is selected: the
         * lens is filled, and its label is drawn in a different colour from its neighbours'.
         * Nothing in this control is carried by the rim alone.
         */
        rim.shader = LinearGradient(
            0f, rect.top, 0f, rect.bottom,
            if (dark) tint(WHITE, 0.30f) else tint(ink, 0.38f),
            if (dark) tint(WHITE, 0.06f) else tint(ink, 0.16f),
            Shader.TileMode.CLAMP
        )
        val half = rim.strokeWidth / 2f
        rect.inset(half, half)
        canvas.drawRoundRect(rect, radius - half, radius - half, rim)
        canvas.restoreToCount(clip)
    }

    private fun tint(color: Int, alpha: Float) =
        ColorUtils.setAlphaComponent(color, (alpha * 255).toInt().coerceIn(0, 255))

    /**
     * A spring, integrated here rather than taken as a dependency.
     *
     * What is wanted is a position *and* the speed it is moving at, because the speed is
     * what the stretch is drawn from. Writing the two lines of physics gives both, costs
     * nothing at rest - the frame callback is only posted while it is moving - and keeps a
     * library out of the build for a dozen lines of arithmetic.
     */
    private class Spring(
        stiffness: Float,
        ratio: Float,
        private val onFrame: (value: Float, velocity: Float) -> Unit
    ) {
        private val k = stiffness
        private val c = 2f * ratio * sqrt(stiffness)
        private var value = 0f
        private var velocity = 0f
        private var target = 0f
        private var last = 0L
        private var running = false

        private val choreographer = Choreographer.getInstance()
        private val frame = Choreographer.FrameCallback { now -> step(now) }

        fun to(start: Float, destination: Float, startVelocity: Float) {
            // Where the lens is, which after a drag is not where the spring left it.
            value = start
            target = destination
            if (!startVelocity.isNaN()) velocity = startVelocity
            if (!running) {
                running = true
                last = 0L
                choreographer.postFrameCallback(frame)
            }
        }

        fun stop() {
            running = false
            velocity = 0f
            choreographer.removeFrameCallback(frame)
        }

        private fun step(now: Long) {
            if (!running) return
            if (last == 0L) last = now
            // Clamped, because a frame dropped behind a layout pass must not be integrated
            // as a real sixteenth of a second of acceleration.
            val dt = min((now - last) / 1_000_000_000f, MAX_STEP)
            last = now
            velocity += (-k * (value - target) - c * velocity) * dt
            value += velocity * dt
            onFrame(value, velocity)
            if (abs(value - target) < REST_PLACE && abs(velocity) < REST_SPEED) {
                value = target
                velocity = 0f
                running = false
                onFrame(value, 0f)
                return
            }
            choreographer.postFrameCallback(frame)
        }

        private companion object {
            const val MAX_STEP = 1f / 30f
            const val REST_PLACE = 0.001f
            const val REST_SPEED = 0.01f
        }
    }

    private companion object {

        /**
         * Quick, with one small wobble - liquid, not bouncy.
         *
         * The numbers are the other app's, kept rather than re-tuned: the two bars are meant
         * to feel like the same control, and a spring that is nearly the same is worse than
         * one that is either the same or plainly different.
         */
        const val STIFFNESS = 420f
        const val DAMPING_RATIO = 0.68f

        /** A one-destination hop peaks around eight destinations a second. */
        const val STRETCH_PER_SPEED = 0.05f
        const val STRETCH_CEILING = 0.42f

        /** Under a finger it swells a little, the way a drop does when it is touched. */
        const val SWELL = 1.06f

        /** How far a flick's speed is allowed to carry the lens past where it was let go. */
        const val PROJECTION_SECONDS = 0.08f

        /** How far short of a whole destination the lens stops, at each end. */
        const val INSET_DP = 4f

        /**
         * What the lens keeps around the icon and label it is behind.
         *
         * Small, because the band it is added to is already generous: an icon view is
         * twenty-four of padding around a drawable that does not fill it, and a label view
         * is a line box rather than the height of the word in it. Ten each side on top of
         * that drew a lens as tall as a destination is wide - a bubble rather than a
         * capsule - which was the shape the bar was reported for.
         */
        const val BREATH_DP = 4f

        const val GLOW_DP = 5f
        const val GLOW_RINGS = 5
        const val GLOW_LIGHT = 0.18f
        const val GLOW_DARK = 0.35f

        const val WHITE = 0xFFFFFFFF.toInt()
    }
}
