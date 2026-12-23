package com.styleuikit.liquidglass.nav

import android.app.Activity
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.google.android.material.behavior.HideViewOnScrollBehavior
import android.content.Intent
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.styleuikit.liquidglass.R
import com.styleuikit.liquidglass.GlassTokens
import com.styleuikit.liquidglass.GlassDrawable

/**
 * The app's four destinations, wired the same way on every screen that shows them.
 *
 * One helper rather than four copies of a when-block: the bar has to behave identically
 * everywhere or it stops being navigation and becomes four buttons that happen to look
 * alike. It also means the selected item is set from one place, so a screen cannot forget
 * to highlight itself - which is the failure that makes a bottom bar feel broken.
 *
 * Navigation reuses the existing task rather than stacking activities: tapping Device from
 * Reports and then Home should leave one Home on the stack, not three screens deep.
 */
object BottomNav {

    /** The horizontal margin the layout asked for, before any centring is added to it. */
    private var baseSide = -1

    /**
     * The floor the bar may not drop under.
     *
     * Forty-eight is Material's minimum for anything a finger is aimed at, and a navigation
     * item is aimed at more often than most. Asserted rather than assumed: Material's own
     * paddings happen to leave about eighty, but a future label style or a larger system
     * font is one change away from that arithmetic, and a bar that quietly drops under the
     * floor is not something anyone notices until they start missing taps.
     */
    private const val TOUCH_FLOOR_DP = 48f

    /**
     * The sizes a label may be drawn at, largest first.
     *
     * Eleven is the style's own. Nine is as small as a label may get and still be a word
     * somebody reads at arm's length rather than a shape they recognise - and it is only
     * reached on a window narrow enough that the alternative is "Diagnosti...".
     */
    // Twelve, eleven, ten - one step up from 11/10/9, which the labels have the room
    // for now that the longest of them is "Reports" rather than "Diagnostics".
    private val LABEL_SIZES = listOf(12f, 11f, 10f)

    /**
     * Wires the bar, marks [current] as selected, and places the window insets.
     *
     * Each inset goes where it belongs, which is the part that was wrong on every screen:
     *
     * - The status bar inset pads the *root*, so content starts below the clock.
     * - The gesture inset pads the *bar itself*, so the bar reaches the bottom edge and its
     *   labels sit above the gesture area.
     *
     * Padding the root's bottom instead - which Device was doing - lifts the whole bar off
     * the bottom edge and leaves a dead band of background beneath it, about 115px on this
     * part. Padding nothing - which the other three were doing - puts the labels underneath
     * the gesture bar. Both look like a layout bug because both are one.
     */
    /**
     * Reserves room under [content] for the bar that now floats over it.
     *
     * The bar stopped occupying a row of its own so the margin around the capsule could
     * show the page rather than a solid plinth. The cost of floating it is that the last
     * card would come to rest underneath it, and a fixed 96dp guess was not enough: it was
     * set against a 1.75-density phone and the same number left "pace" clipped on a
     * 1080x2400 part.
     *
     * Measured instead of guessed - the bar's own height plus its margins, applied once it
     * has been laid out, so it is right on any screen.
     */
    /**
     * Reserve room under [content] for the bar floating over it.
     *
     * [bar] is a plain View, not a Material one: a host may float its own bar over the list, and
     * the body here only ever asks for height, margins, visibility and translation.
     */
    fun inset(bar: android.view.View, content: android.view.View) {
        // Whatever gap the layout already asked for, kept and added to rather than
        // replaced - otherwise the last card stops exactly at the bar with nothing between.
        val gap = content.paddingBottom

        // How much of the window the capsule is covering right now.
        //
        // Its height and margins, less however far it has slid away. Reserving the full
        // height unconditionally is what left a blank band under the last item of a list
        // scrolled to its end while the capsule was hidden: the room was held for a bar that
        // was not on screen. Following the translation gives that space back as the bar
        // leaves and takes it again as the bar returns, so the content never has to account
        // for a bar that is not there.
        var applied = -1
        fun fit() {
            // A window that gave its navigation to the rail has no bar to make room for,
            // and room held for a bar that is not there is a blank band under the last card.
            if (bar.visibility != android.view.View.VISIBLE) {
                if (applied == gap) return
                applied = gap
                content.setPadding(
                    content.paddingLeft, content.paddingTop, content.paddingRight, gap
                )
                return
            }
            val lp = bar.layoutParams as? android.view.ViewGroup.MarginLayoutParams
            val room = bar.height + (lp?.topMargin ?: 0) + (lp?.bottomMargin ?: 0)
            if (room <= 0) return
            val covered = (room - bar.translationY).toInt().coerceIn(0, room)
            val want = covered + gap
            if (want == applied) return
            applied = want
            content.setPadding(
                content.paddingLeft, content.paddingTop, content.paddingRight, want
            )
        }

        // Measured on every layout of the bar rather than once after the first.
        //
        // The bar's bottom margin is the gesture inset, and the listener that sets it can
        // run after a single post has already measured - so the one-shot version reserved
        // the capsule's height and missed the gesture area underneath it, leaving the last
        // card that much short. Re-reading on layout also survives a rotation, where both
        // the inset and the bar's own height change.
        bar.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> fit() }

        // Translation is animated rather than laid out, so a layout listener never sees it.
        // The check is an int compare against what was last applied, and the padding is only
        // written when the number actually changes - which is a few frames while the bar is
        // sliding, and never while it is at rest.
        bar.viewTreeObserver.addOnPreDrawListener {
            fit()
            true
        }
    }

    /**
     * The bar, as a pane of the same glass the cards are.
     *
     * Its face is heavier than theirs, and deliberately. A card has the page behind it and
     * nothing else; the bar has the page *and* whatever is scrolling underneath it, and no
     * blur this app can draw reaches a card sliding past below. At the cards' alpha the
     * edges of those cards read straight through the bar as sharp lines inside a frosted
     * pane, which is the one thing that makes glass look fake. More face mutes them.
     *
     * The plate keeps the 6dp it had under the clay drawable: that margin is what makes the
     * capsule float rather than touch the edges of its own view.
     */
    fun glass(bar: android.view.View, content: android.view.View? = null) {
        val d = bar.resources.displayMetrics.density
        val pane = GlassDrawable(
            tile = GlassDrawable.tile(bar.context),
            faceColor = com.styleuikit.liquidglass.GlassTokens.color(bar.context, com.styleuikit.liquidglass.R.attr.lgColorGlassSurface),
            rimColor = com.styleuikit.liquidglass.GlassTokens.color(bar.context, com.styleuikit.liquidglass.R.attr.lgColorGlassStroke),
            radiusPx = NAV_RADIUS_DP * d,
            rimPx = d,
            stadium = true,
            source = content,
            liquid = com.styleuikit.liquidglass.LiquidLens.Surface(bar.context),
        )
        bar.background = android.graphics.drawable.InsetDrawable(pane, (NAV_PLATE_DP * d).toInt())
        bar.backgroundTintList = null
        // Drawn around the icon and the label, the pane is only square with them if they are
        // where they look like they are. Material's measuring puts them about ten pixels
        // low; this puts them back.
        //
        // The bar, not every navigation view this is handed. The rail is the same glass and
        // the same menu, and the nudge is measured on the bar's axis - see NavInk.keepCentred
        // for what asking a rail for it did.
        (bar as? com.google.android.material.bottomnavigation.BottomNavigationView)
            ?.let { NavInk.keepCentred(it) }
        GlassDrawable.attach(bar, pane)
        // The content behind the bar changes without the bar changing - a list scrolls, a
        // live tile ticks - and a pane that only redraws when it moves would hold a picture
        // of where the list used to be. One invalidate per frame of the window, which is
        // only the frames something else was drawing anyway.
        content?.viewTreeObserver?.addOnPreDrawListener {
            pane.invalidateSelf()
            true
        }
    }

    /**
     * Float the glass bar [elevationDp] over the page: a soft platform shadow under the capsule,
     * drawn by the render thread, so it costs no frame time. Call after [glass]; 0 takes it away.
     * Needs an opaque window background, as the bar's blur already does.
     */
    fun depth(bar: android.view.View, elevationDp: Float) {
        val pane = (bar.background as? android.graphics.drawable.InsetDrawable)?.drawable as? GlassDrawable
            ?: bar.background as? GlassDrawable
            ?: return
        pane.castsShadow = elevationDp > 0f
        bar.outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
        bar.elevation = elevationDp * bar.resources.displayMetrics.density
        bar.invalidateOutline()
    }

    /**
     * The corner the XML placeholder draws with, until the glass pane replaces it.
     *
     * The pane itself is a stadium and takes its corner from its own height; this is only
     * what `bg_nav_pill` has to match so the bar does not change shape as it is attached.
     */
    const val NAV_RADIUS_DP = 28f

    /** The margin the clay plate held for its shadow; the glass keeps it as float. */
    const val NAV_PLATE_DP = 6f

    /**
     * How far the row of destinations starts inside the capsule.
     *
     * Eight was chosen when the capsule's corner was 28dp. The corner is half the bar's
     * height now, which is a much longer curve, and the end destinations sit under more of
     * it: measured on the bench, the lens behind the first destination came within 4dp of
     * the rim while it had 13.9dp above and below it. Twelve buys that back. It is cheaper
     * than it looks - the row loses twice this and five destinations share it, so each one
     * gives up under two - and the labels have a size-fitting pass behind them if a narrow
     * window ever makes it matter.
     */
    const val SIDE_PAD_DP = 12f

    /**
     * Slide the capsule away on a downward scroll - on the screens long enough to earn it.
     *
     * Material's behaviour hides the bar whenever anything under it scrolls down, which is
     * what a report of 164 fields or a list of thirty runs wants: the screen is being read
     * rather than navigated, and the capsule is in the way of the last line of it. On
     * Diagnostics it is the opposite. Two columns of tiles come to about a screen and a
     * half, so a single flick reaches the end - and that flick takes the way out of the
     * screen with it, to recover a strip of background nobody wanted.
     *
     * The split is not a list of destination ids. A tab grows a card and the list is wrong,
     * silently, and nobody thinks to revisit it - the same liability as a hand-maintained
     * count. What actually decides it is whether there is enough to scroll, so that is what
     * is measured: [NavHideBehavior] hides only while the content under the bar runs more
     * than a window past the bottom of the window. Below that a screen keeps its navigation.
     *
     * Re-measured on every layout of the host, because the answer changes without the
     * destination changing - Reports fills in after its directory scan, and a tab that is
     * short today is long once somebody adds to it.
     */
    fun hideOnScroll(bar: BottomNavigationView, host: android.view.View) {
        fun measure() {
            val params = bar.layoutParams as? CoordinatorLayout.LayoutParams ?: return
            val behavior = params.behavior as? NavHideBehavior ?: return
            val scroller = scroller(host)
            val window = scroller?.height ?: 0
            val hides = window > 0 && overflow(scroller!!) > window
            if (behavior.hides == hides) return
            behavior.hides = hides
            // A screen that has just been told not to hide may already be scrolled down with
            // the bar off the bottom - switching the behaviour off would strand it there.
            if (!hides) show(bar)
        }

        host.viewTreeObserver.addOnGlobalLayoutListener { measure() }
        measure()
    }

    /**
     * The first vertical scroller under [v], which is the destination's own content.
     *
     * Found rather than passed in: the shell holds a NavHostFragment and has no idea what
     * the current destination inflated, and asking each fragment to hand its scroller up
     * would be five places to forget.
     */
    private fun scroller(v: android.view.View): android.view.View? = when (v) {
        is androidx.recyclerview.widget.RecyclerView -> v
        is androidx.core.widget.NestedScrollView -> v
        is android.widget.ScrollView -> v
        is android.view.ViewGroup -> (0 until v.childCount)
            .asSequence()
            .mapNotNull { scroller(v.getChildAt(it)) }
            .firstOrNull()
        else -> null
    }

    /**
     * How much further than its own window the content runs.
     *
     * A list is asked, since its children do not exist until they scroll into view; anything
     * else is measured from the one child a scrolling view has.
     */
    private fun overflow(v: android.view.View): Int = when (v) {
        is androidx.recyclerview.widget.RecyclerView -> v.computeVerticalScrollRange() - v.height
        is android.view.ViewGroup ->
            (v.getChildAt(0)?.height ?: 0) + v.paddingTop + v.paddingBottom - v.height
        else -> 0
    }

    /**
     * Bring the bar back.
     *
     * A bar hidden by a scroll stays hidden, which is right while the same screen is being
     * read and wrong the moment it is left. Scroll down the device report, open a meter,
     * come back, and the tabs were gone on a screen nobody had scrolled; it was recoverable
     * by scrolling up, which is not something anybody should have to discover.
     */
    fun show(bar: BottomNavigationView) {
        val params = bar.layoutParams as? CoordinatorLayout.LayoutParams ?: return
        val behavior = params.behavior as? HideViewOnScrollBehavior<*> ?: return
        @Suppress("UNCHECKED_CAST")
        (behavior as HideViewOnScrollBehavior<BottomNavigationView>).slideIn(bar)
    }

    /**
     * The label size that fits the item, rather than the one the style asked for.
     *
     * Five destinations and the longest word among them is "Diagnostics". On a 320dp phone
     * each item gets about 56dp and that word wants more, so the bar did what a bar does
     * and cut it: "Diagnosti...". An ellipsis is not a destination. It is also not rare -
     * a 320dp phone, a split screen, or this phone with the system font turned up all
     * arrive at the same item width from different directions.
     *
     * So the size is measured rather than assumed. The longest title is laid out at each of
     * [LABEL_SIZES] in turn, in the label's own typeface and at the system's own font
     * scale, and the first that fits is the one the bar is told to use. A device with the
     * room never leaves eleven and nothing changes for it.
     *
     * Bold, because the selected label is drawn bold and bold is wider: sizing against the
     * unselected label fits four items and truncates the one the operator is looking at.
     *
     * What has already been applied is read off the label itself rather than remembered. A
     * remembered "already tight" is wrong the moment the window rotates and Material builds
     * the bar again from the style - and the way that failed would be a bar stuck at eleven
     * with its labels cut, which is the thing this is here to prevent.
     */
    fun fitLabels(
        bar: com.google.android.material.navigation.NavigationBarView,
        itemWidth: Int
    ) {
        val sample = labelOf(bar) ?: return
        val metrics = bar.resources.displayMetrics
        // Two density pixels each side, so a label stops short of its neighbour rather
        // than arriving at it.
        val room = itemWidth - 4 * metrics.density
        if (room <= 0f) return

        val titles = (0 until bar.menu.size())
            .map { bar.menu.getItem(it).title?.toString().orEmpty() }
        val paint = android.text.TextPaint(sample.paint).apply {
            typeface = android.graphics.Typeface.create(typeface, android.graphics.Typeface.BOLD)
        }

        fun px(sp: Float) = android.util.TypedValue.applyDimension(
            android.util.TypedValue.COMPLEX_UNIT_SP, sp, metrics
        )

        var chosen = LABEL_SIZES.last()
        for (sp in LABEL_SIZES) {
            paint.textSize = px(sp)
            if (titles.all { paint.measureText(it) <= room }) {
                chosen = sp
                break
            }
        }

        val style = when (LABEL_SIZES.indexOf(chosen)) {
            0 -> R.style.LgNavLabel
            1 -> R.style.LgNavLabel_Compact
            else -> R.style.LgNavLabel_Tight
        }
        /*
         * Applied only when it is not already applied, and judged by the style rather than
         * by the size it produced.
         *
         * This runs from a layout listener, so asking for a text appearance asks for another
         * layout, which runs this again: the comparison is the only thing standing between
         * that and a loop. Comparing measured text sizes was not enough of a comparison -
         * whatever the rounding, the loop ran, and logcat filled with "requestLayout()
         * improperly called ... during second layout pass" at every frame. The visible cost
         * was not the warning: a destination that is re-laid-out between a finger landing on
         * it and lifting never counts as a click, so every tap on the rail did nothing.
         */
        if (bar.getTag(R.id.lg_nav_label_style) == style) return
        bar.setTag(R.id.lg_nav_label_style, style)
        bar.setItemTextAppearanceInactive(style)
        bar.setItemTextAppearanceActive(style)
    }

    /**
     * Any one of the bar's labels, for its paint.
     *
     * Found by walking rather than reached for by id: the label belongs to Material's own
     * item view, and the shape of that view is Material's business to change. A walk that
     * finds nothing costs this a return and the bar keeps the size its style gave it.
     */
    private fun labelOf(v: android.view.View): android.widget.TextView? = when (v) {
        is android.widget.TextView -> v
        is android.view.ViewGroup -> (0 until v.childCount)
            .asSequence()
            .mapNotNull { labelOf(v.getChildAt(it)) }
            .firstOrNull()
        else -> null
    }

    fun shape(activity: Activity, bar: BottomNavigationView) {
        /*
         * The capsule is as wide as its items, not as wide as the screen.
         *
         * NavigationBarView caps each item's width, so on a wide layout three items come to
         * roughly 500dp inside an 860dp bar and sit centred, leaving a third of the capsule
         * empty at each end. It reads as a bar that failed to lay out rather than one that
         * chose to be narrow - and raising the cap is the wrong lever, because a bottom bar
         * stretched across a landscape tablet is poor navigation even when it is full.
         *
         * So the capsule takes the lesser of the space available and what its items want,
         * and centres. On a phone in portrait that is the full width and nothing changes;
         * on anything wider the bar hugs its contents.
         */
        /*
         * The capsule keeps its ends to itself.
         *
         * Items are laid out across the bar's whole width, so with five of them the first and
         * last sat under the 28dp corner radius - and the active indicator, which is drawn to
         * the edge of its item, appeared to burst out through the outline. No indicator width
         * fixes that on its own: it is drawn to the item's edge whatever size it is, and the
         * item is what reaches the corner.
         *
         * Eight each side is what there is to give. "Diagnostics" needs 41 of the 45dp an item
         * gets on a 250dp-wide window, so this is the most that can come off before the labels
         * start truncating instead.
         */
        val sidePad = (SIDE_PAD_DP * activity.resources.displayMetrics.density).toInt()
        bar.setPadding(sidePad, bar.paddingTop, sidePad, bar.paddingBottom)

        /*
         * Measured on every layout of the capsule, not once after the first.
         *
         * A single post reads whatever width the parent had at that moment, and after a
         * rotation that is the width the window used to be: coming back to portrait from
         * landscape left the capsule sized for the wide window - narrow, centred, with
         * every label truncated to "Dia..." - and nothing ever measured it again. The
         * numbers below are computed from the margin the layout asked for rather than from
         * what was last written, so running repeatedly cannot walk the capsule inwards.
         */
        fun fitWidth() {
            val parentWidth = (bar.parent as? android.view.View)?.width ?: return
            val lp = bar.layoutParams as? android.view.ViewGroup.MarginLayoutParams ?: return
            val items = bar.menu.size()
            if (items == 0) return

            // The margin the layout asked for, read once. Everything below is computed from
            // it rather than from whatever was last written, so repeated layouts cannot
            // walk the capsule inward a little further each time.
            if (baseSide < 0) baseSide = lp.marginStart
            val natural = parentWidth - 2 * baseSide
            if (natural <= 0) return

            /*
             * Centred by its own margins, rather than by a gravity flag.
             *
             * Narrowing the capsule to its items only looks deliberate if it then centres,
             * and centring used to be a cast to the parent's LayoutParams type - first
             * LinearLayout, then FrameLayout when the bar began floating over the content.
             * The parent is a CoordinatorLayout now, whose params are neither, so the cast
             * matched nothing and the capsule went back to sitting against the left edge.
             *
             * Equal margins need no cast and no flag: every parent honours them, because
             * they are on MarginLayoutParams rather than on any one subclass. The next
             * parent to come along cannot break this the way the last two did.
             */
            val density = activity.resources.displayMetrics.density
            val perItem = (120 * density).toInt()
            val target = (items * perItem).coerceAtMost(natural)
            val side = baseSide + (natural - target) / 2
            if (lp.marginStart != side || lp.width != android.view.ViewGroup.LayoutParams.MATCH_PARENT) {
                lp.width = android.view.ViewGroup.LayoutParams.MATCH_PARENT
                lp.marginStart = side
                lp.marginEnd = side
                lp.leftMargin = side
                lp.rightMargin = side
                bar.layoutParams = lp
            }

            // Whatever Material's paddings come to, the thing a finger is aimed at stays a
            // target. Set on the bar rather than on the item: the items are laid out to the
            // bar's height, so a floor under the bar is a floor under every one of them.
            val floor = (TOUCH_FLOOR_DP * density).toInt()
            if (bar.minimumHeight != floor) bar.minimumHeight = floor

            /*
             * And the indicator keeps a margin inside its own item.
             *
             * Material's is 64dp wide, which is wider than a whole item on a narrow window,
             * so it ran to the item's edge and the five of them touched each other. On a
             * roomy screen the item is wide enough that this lands on Material's own 64dp
             * and nothing changes.
             */
            val itemWidth = (target - bar.paddingLeft - bar.paddingRight) / items
            val indicator = (itemWidth - (8 * density).toInt())
                .coerceAtMost((64 * density).toInt())
            // Only when it changes. This runs from the parent's layout listener, and the setter
            // re-lays out every item even for the same value; written unconditionally it asked
            // for a layout during layout, the framework posted that to the next frame, that
            // layout ran this again, and the bar re-laid itself out on every frame for as long
            // as the screen was open.
            if (indicator > 0 && bar.itemActiveIndicatorWidth != indicator) {
                bar.itemActiveIndicatorWidth = indicator
            }
            fitLabels(bar, itemWidth)
        }

        bar.post { fitWidth() }
        // The window can change size without this bar being touched - a rotation, a
        // multi-window drag, a foldable opening - and each of those is a layout of the
        // parent. Writing the margins only when they actually change keeps this to an int
        // compare on the layouts where nothing moved.
        (bar.parent as? android.view.View)?.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            fitWidth()
        }

        // android.R.id.content is the framework's own content root, present in every activity.
        // The original looked up R.id.main - an id that happened to exist in the host app's
        // layout, which a library has no business requiring its consumer to declare.
        activity.findViewById<android.view.View>(android.R.id.content)?.let { root ->
            androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
                // The cutout counts as well as the bars. In landscape the notch takes its
                // bite out of the side, which is where these screens put their cards.
                val bars = insets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars() or
                        androidx.core.view.WindowInsetsCompat.Type.displayCutout()
                )
                v.setPadding(bars.left, bars.top, bars.right, 0)
                insets
            }
        }

        /*
         * The capsule owns its own bottom inset, as margin and never as padding.
         *
         * NavigationBarView installs its own inset listener in its constructor and turns
         * the gesture inset into bottom *padding* on itself. That is right for a bar welded
         * to the screen edge and wrong for a floating capsule: the plate grew to 312px on a
         * 1080x2400 phone while its items only filled 195, leaving 117px of dead capsule
         * hanging below the labels. The app:paddingBottomSystemWindowInsets="false"
         * attribute did not suppress it.
         *
         * Setting a listener on the bar replaces Material's, so the padding is never
         * applied and the inset becomes margin instead - the capsule keeps its natural
         * height and simply sits above the gesture area.
         */
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(bar) { v, insets ->
            val bars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, 0)
            (v.layoutParams as? android.view.ViewGroup.MarginLayoutParams)?.let { lp ->
                val gap = (10 * activity.resources.displayMetrics.density).toInt()
                if (lp.bottomMargin != bars.bottom + gap) {
                    lp.bottomMargin = bars.bottom + gap
                    v.layoutParams = lp
                }
            }
            insets
        }
    }
}
