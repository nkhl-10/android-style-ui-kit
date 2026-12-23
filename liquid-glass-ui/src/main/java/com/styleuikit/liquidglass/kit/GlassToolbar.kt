package com.styleuikit.liquidglass.kit

import android.content.Context
import android.graphics.Color
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatImageButton
import androidx.core.content.res.use
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import com.styleuikit.liquidglass.GlassBar
import com.styleuikit.liquidglass.R

/**
 * A top app bar on real frosted glass: optional navigation button, title and subtitle, then any
 * actions. Children declared inside it in XML, or added with [addAction], line up at the end.
 *
 * For a bar that runs under the status bar set `android:fitsSystemWindows="true"`, which
 * [GlassBar] turns into top padding so the content clears the status icons.
 */
open class GlassToolbar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : GlassBar(context, attrs, defStyleAttr) {

    private val navButton: AppCompatImageButton
    private val titleView = GlassTextView(context).apply {
        role = GlassTextView.Role.TITLE
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }
    private val subtitleView = GlassTextView(context).apply {
        role = GlassTextView.Role.CAPTION
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        isVisible = false
    }
    private val titles = LinearLayout(context).apply { orientation = VERTICAL }

    var title: CharSequence?
        get() = titleView.text
        set(value) {
            titleView.text = value
        }

    var subtitle: CharSequence?
        get() = subtitleView.text
        set(value) {
            subtitleView.text = value
            subtitleView.isVisible = !value.isNullOrEmpty()
        }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = Kit.px(context, 64f)
        val side = Kit.px(context, 4f)
        setPaddingRelative(side, paddingTop, side, paddingBottom)

        var navIcon = 0
        context.obtainStyledAttributes(attrs, R.styleable.GlassToolbar).use { a ->
            titleView.text = a.getText(R.styleable.GlassToolbar_lgTitle)
            subtitle = a.getText(R.styleable.GlassToolbar_lgSubtitle)
            navIcon = a.getResourceId(R.styleable.GlassToolbar_lgLeadingIcon, 0)
        }
        navButton = Kit.iconButton(context, if (navIcon != 0) navIcon else R.drawable.lg_ic_arrow_left, null, Kit.onGlass(context))
        navButton.isVisible = navIcon != 0
        addView(navButton, LayoutParams(Kit.px(context, 48f), Kit.px(context, 48f)))

        titles.addView(titleView)
        titles.addView(subtitleView)
        addView(titles, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        ViewCompat.setAccessibilityHeading(titleView, true)
        alignTitle()

        if (glassEdge == null) {
            glassEdge = Kit.rounded(Color.TRANSPARENT, glassCornerRadius, Kit.stroke(context), Kit.strokeWidth(context))
        }
    }

    fun setNavigationIcon(@DrawableRes icon: Int, contentDescription: CharSequence?) {
        navButton.setImageDrawable(Kit.icon(context, icon, Kit.onGlass(context)))
        navButton.contentDescription = contentDescription
        navButton.isVisible = true
        alignTitle()
    }

    fun setNavigationOnClickListener(listener: View.OnClickListener?) = navButton.setOnClickListener(listener)

    /** Adds a 48dp icon action at the end of the bar. */
    fun addAction(@DrawableRes icon: Int, contentDescription: CharSequence, onClick: (View) -> Unit): AppCompatImageButton =
        Kit.iconButton(context, icon, contentDescription, Kit.onGlass(context)).also { button ->
            button.setOnClickListener(onClick)
            addView(button, LayoutParams(Kit.px(context, 48f), Kit.px(context, 48f)))
        }

    private fun alignTitle() {
        (titles.layoutParams as LayoutParams).marginStart =
            if (navButton.isVisible) Kit.px(context, 4f) else Kit.px(context, 16f)
        titles.requestLayout()
    }
}
