package com.styleuikit.liquidglass.nav

import android.content.Context
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import com.google.android.material.tabs.TabLayout
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * A category strip whose lens can be dragged, the way the bar's can.
 *
 * [Lens] gives the bottom bar three things: it travels on a spring, it stretches as it goes,
 * and it can be pushed along with a finger, ticking as it crosses each destination. The
 * strips built by [LensTabs] had the first two - Material's elastic indicator is close
 * enough that nobody could tell them apart on the device - and not the third. Dragging one
 * scrolled the row of words underneath a lens that stayed where it was.
 *
 * The conflict that made it awkward: a TabLayout *is* a HorizontalScrollView, so a finger
 * travelling along it already means "scroll", and the two gestures are the same gesture.
 * Taking the drag and refusing the scroll would make a strip of ten families unreachable.
 *
 * So the drag does both. The lens follows the finger through
 * [TabLayout.setScrollPosition], which is the method a pager uses while it is being swiped:
 * it puts the indicator at a fractional position *and* scrolls the strip to keep that
 * position in view. Where the row can scroll the words move under a lens that holds the
 * middle; at either end the row is already against its stop, so the lens moves instead. One
 * gesture, and which half of it you see depends on where you are in the list - which is
 * what a dial does, and a strip of categories is a dial.
 *
 * Selection is not changed until the finger lifts. The tab under the lens is *lit* as it is
 * crossed, which is Lens.light's trick and for the same reason: a drag through six
 * categories must not load six screens.
 */
class LensTabLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : TabLayout(context, attrs) {

    /** Where the lens is, in tabs: 0 on the first, 1 on the second. */
    private var place = 0f

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downAt = 0f
    private var lastAt = 0f
    private var downTime = 0L
    private var dragging = false
    private var lastTick = 0

    private val lastSlot: Int get() = (tabCount - 1).coerceAtLeast(0)

    /** Where the lens would come to rest if it were let go now. */
    private val resting: Int get() = place.roundToInt().coerceIn(0, lastSlot)

    /** The row Material lays the tabs out in; the strip itself only scrolls it. */
    private val strip: ViewGroup? get() = getChildAt(0) as? ViewGroup

    /**
     * The width of the tab the lens is over, not an average.
     *
     * In scrollable mode a tab is as wide as its word, and these words are not the same
     * length - "All" against "Thermal & power". Dividing the travel by a mean made the lens
     * outrun the finger over the short ones and lag over the long ones.
     */
    private fun widthAt(index: Int): Float =
        strip?.getChildAt(index.coerceIn(0, lastSlot))?.width?.toFloat() ?: 0f

    /*
     * The drag is taken from the scroll, not from the tabs.
     *
     * Checked before super, deliberately: HorizontalScrollView claims a horizontal gesture
     * at the same threshold, and whichever of the two is asked first keeps it. A tap is
     * never taken - nothing happens until a finger has travelled further than the system's
     * own idea of a drag - so the tabs are still buttons.
     */
    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> down(event)
            MotionEvent.ACTION_MOVE ->
                if (!dragging && abs(event.x - downAt) > slop) {
                    begin()
                    return true
                }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragging = false
        }
        return super.onInterceptTouchEvent(event)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> down(event)
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && abs(event.x - downAt) > slop) begin()
                if (dragging) {
                    move(event)
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                if (dragging) {
                    dragging = false
                    end(event)
                    return true
                }
        }
        return super.onTouchEvent(event)
    }

    private fun down(event: MotionEvent) {
        downAt = event.x
        lastAt = downAt
        downTime = event.eventTime
        // From where the lens is now, which after a flick is not where the selection is.
        place = selectedTabPosition.coerceAtLeast(0).toFloat()
        dragging = false
    }

    private fun begin() {
        dragging = true
        lastTick = resting
        // A strip inside a list: the list must not take the gesture back mid-drag.
        parent?.requestDisallowInterceptTouchEvent(true)
    }

    private fun move(event: MotionEvent) {
        val width = widthAt(resting)
        if (width > 0f) {
            place = (place + (event.x - lastAt) / width).coerceIn(0f, lastSlot.toFloat())
            val lower = floor(place).toInt().coerceIn(0, lastSlot)
            // updateSelectedTabView lights the tab the lens is over without selecting it;
            // updateIndicatorPosition is what moves the lens and scrolls the row with it.
            setScrollPosition(lower, place - lower, true, true)
            if (resting != lastTick) {
                lastTick = resting
                // The only feedback a finger covering the strip can actually get.
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
        lastAt = event.x
    }

    /**
     * A flick carries on into the next category; a slow release stays put.
     *
     * The speed is measured over the whole gesture rather than the last frame, which is
     * [Lens]'s reasoning: a finger that slows to a stop before lifting has a last frame of
     * nothing, and projecting from that is how a deliberate throw lands back where it
     * started.
     */
    private fun end(event: MotionEvent) {
        val width = widthAt(resting)
        val seconds = (event.eventTime - downTime).coerceAtLeast(1) / 1000f
        val velocity = if (width <= 0f) 0f else (event.x - downAt) / width / seconds
        val landing = (place + velocity * PROJECTION_SECONDS).roundToInt().coerceIn(0, lastSlot)
        // Asked for unconditionally. Landing back where it started is a reselect, which is
        // what a tab already does on a second tap: it returns the list to its top.
        getTabAt(landing)?.select()
    }

    private companion object {
        /** How far a flick's speed carries the lens past where it was let go. Lens's number. */
        const val PROJECTION_SECONDS = 0.08f
    }
}
