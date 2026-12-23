package com.styleuikit.liquidglass.kit

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RotateDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.res.use
import com.styleuikit.liquidglass.R

/**
 * A floating action button that opens a short column of more actions above it.
 *
 * Its children - usually `GlassFab` with `app:lgFabSize="mini"` - are the actions; the main button
 * is added by the menu itself, at the bottom, with `app:lgFabIcon` (a plus by default) that turns
 * into a cross while the menu is open. Closed, the actions are invisible but keep their place, so
 * opening never moves anything else on the screen, and invisible actions are skipped by TalkBack.
 * The menu itself takes no touches: put it over the content (bottom|end of a FrameLayout or
 * CoordinatorLayout) and the empty space above the main button stays tappable.
 *
 * Close it from each action's click handler with [collapse]; the main button toggles it.
 */
open class GlassFabMenu @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    /** The button that opens and closes the menu. */
    val mainButton = GlassFab(context)

    var isExpanded = false
        private set

    private val icon = RotateDrawable()
    private var iconAnimator: ValueAnimator? = null
    private var listener: ((Boolean) -> Unit)? = null

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        // The actions' shadows reach past their own bounds.
        clipChildren = false
        clipToPadding = false
        dividerDrawable = GradientDrawable().apply { setSize(0, Kit.px(context, GAP_DP)) }
        showDividers = SHOW_DIVIDER_MIDDLE
        var iconRes = R.drawable.lg_ic_plus
        context.obtainStyledAttributes(attrs, R.styleable.GlassFabMenu).use { a ->
            iconRes = a.getResourceId(R.styleable.GlassFabMenu_lgFabIcon, iconRes)
        }
        icon.drawable = AppCompatResources.getDrawable(context, iconRes)
        icon.fromDegrees = 0f
        icon.toDegrees = TURN_DEGREES
        mainButton.setImageDrawable(icon)
        mainButton.contentDescription = context.getString(R.string.lg_cd_fab_menu_open)
        mainButton.setOnClickListener { toggle() }
        super.addView(mainButton, -1, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }

    /** Every child but the main button goes above it, hidden while the menu is closed. */
    override fun addView(child: View, index: Int, params: ViewGroup.LayoutParams) {
        if (child === mainButton) return super.addView(child, index, params)
        val at = indexOfChild(mainButton).let { main -> if (index < 0 || index > main) main else index }
        if (!isExpanded) {
            child.visibility = INVISIBLE
            child.alpha = 0f
        }
        super.addView(child, at, params)
    }

    /** The actions, top to bottom. */
    fun actions(): List<View> = (0 until childCount).map { getChildAt(it) }.filter { it !== mainButton }

    fun setOnExpandedChangeListener(listener: ((expanded: Boolean) -> Unit)?) {
        this.listener = listener
    }

    fun expand() = setExpanded(true)

    fun collapse() = setExpanded(false)

    fun toggle() = setExpanded(!isExpanded)

    fun setExpanded(expanded: Boolean) {
        if (expanded == isExpanded) return
        isExpanded = expanded
        val moving = ValueAnimator.areAnimatorsEnabled()
        val rise = Kit.dp(context, RISE_DP)
        val list = actions()
        list.forEachIndexed { i, v ->
            // The action nearest the main button moves first on the way out and last on the way in.
            val fromMain = list.size - 1 - i
            v.animate().cancel()
            if (expanded) {
                v.visibility = VISIBLE
                if (!moving) {
                    v.alpha = 1f
                    v.translationY = 0f
                } else {
                    v.alpha = 0f
                    v.translationY = rise
                    v.animate().alpha(1f).translationY(0f)
                        .setStartDelay(fromMain * STAGGER_MS)
                        .setDuration(IN_MS)
                        .setInterpolator(DecelerateInterpolator())
                        .start()
                }
            } else if (!moving) {
                v.alpha = 0f
                v.visibility = INVISIBLE
            } else {
                v.animate().alpha(0f).translationY(rise)
                    .setStartDelay(i * STAGGER_MS / 2)
                    .setDuration(OUT_MS)
                    .setInterpolator(AccelerateInterpolator())
                    .withEndAction { if (!isExpanded) v.visibility = INVISIBLE }
                    .start()
            }
        }

        iconAnimator?.cancel()
        val level = if (expanded) MAX_LEVEL else 0
        if (moving) {
            iconAnimator = ValueAnimator.ofInt(icon.level, level).apply {
                duration = IN_MS
                interpolator = DecelerateInterpolator()
                addUpdateListener { icon.level = it.animatedValue as Int }
                start()
            }
        } else {
            icon.level = level
        }
        mainButton.contentDescription = context.getString(
            if (expanded) R.string.lg_cd_fab_menu_close else R.string.lg_cd_fab_menu_open,
        )
        listener?.invoke(expanded)
    }

    override fun onDetachedFromWindow() {
        iconAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    private companion object {
        const val GAP_DP = 12f
        const val RISE_DP = 16f
        const val TURN_DEGREES = 45f
        const val MAX_LEVEL = 10000
        const val STAGGER_MS = 40L
        const val IN_MS = 200L
        const val OUT_MS = 130L
    }
}
