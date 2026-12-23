package com.styleuikit.sample.home

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import com.styleuikit.sample.R
import com.styleuikit.sample.ShowcaseActivity
import com.styleuikit.sample.databinding.ActivityStylesBinding
import com.styleuikit.sample.databinding.ItemStyleCardBinding
import com.styleuikit.sample.clay.ClayShowcaseActivity
import com.styleuikit.sample.skeuo.SkeuoShowcaseActivity
import com.styleuikit.sample.flat.FlatShowcaseActivity
import com.styleuikit.sample.neu.NeuShowcaseActivity

/**
 * Screen 1: one card per style SDK. A card opens that style's own showcase (screen 2), which is
 * the only place its components are created, so the app runs one style at a time.
 *
 * A style whose SDK is not built yet still has its card, shown disabled with the reason.
 */
class StylesActivity : AppCompatActivity() {

    /** One style SDK as the picker shows it. [screen] is null until the style is built. */
    class Style(
        @StringRes val name: Int,
        @StringRes val description: Int,
        val components: Int,
        @DrawableRes val preview: Int,
        val screen: Class<out Activity>?,
    )

    private val styles = listOf(
        Style(R.string.style_liquid, R.string.style_liquid_desc, 41, R.drawable.preview_liquid, ShowcaseActivity::class.java),
        Style(R.string.style_flat, R.string.style_flat_desc, 18, R.drawable.preview_flat, FlatShowcaseActivity::class.java),
        Style(R.string.style_neu, R.string.style_neu_desc, 15, R.drawable.preview_neu, NeuShowcaseActivity::class.java),
        Style(R.string.style_clay, R.string.style_clay_desc, 17, R.drawable.preview_clay, ClayShowcaseActivity::class.java),
        Style(R.string.style_skeuo, R.string.style_skeuo_desc, 15, R.drawable.preview_skeuo, SkeuoShowcaseActivity::class.java),
    )

    private lateinit var binding: ActivityStylesBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        SampleTheme.applySaved(this)
        super.onCreate(savedInstanceState)
        binding = ActivityStylesBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val dark = SampleTheme.isDark(this)
        SampleTheme.edgeToEdge(this, lightBackground = !dark, top = binding.stylesContent)
        statusBarScrim()

        ViewCompat.setAccessibilityHeading(binding.homeTitle, true)
        binding.themeToggle.apply {
            setImageResource(if (dark) com.styleuikit.core.R.drawable.ui_ic_sun else com.styleuikit.core.R.drawable.ui_ic_moon)
            contentDescription = getString(if (dark) R.string.home_theme_light else R.string.home_theme_dark)
            setOnClickListener { SampleTheme.toggle(this@StylesActivity) }
        }

        styles.forEach { style -> binding.styleList.addView(card(style)) }
    }

    private fun card(style: Style): View {
        val card = ItemStyleCardBinding.inflate(layoutInflater, binding.styleList, false)
        val name = getString(style.name)
        val ready = style.screen != null
        card.styleName.text = name
        card.styleDesc.text = getString(style.description)
        card.styleTag.text = getString(if (ready) R.string.home_ready else R.string.home_coming)
        card.styleCount.text = if (ready) resources.getQuantityString(R.plurals.home_components, style.components, style.components)
            else getString(R.string.home_coming_desc, name)
        if (style.preview != 0) card.stylePreview.setImageResource(style.preview)
        else card.stylePreview.setBackgroundColor(getColor(R.color.home_stroke))
        card.styleChevron.visibility = if (ready) View.VISIBLE else View.INVISIBLE

        card.root.contentDescription = if (ready) getString(R.string.home_open, name) + ". " + getString(style.description)
            else getString(R.string.home_coming_desc, name)
        card.root.isEnabled = ready
        card.root.isClickable = ready
        card.root.alpha = if (ready) 1f else 0.55f
        style.screen?.let { screen ->
            card.root.setOnClickListener { startActivity(Intent(this, screen)) }
        }
        return card.root
    }

    /**
     * The list scrolls under the transparent status bar (edge to edge); this strip of page colour
     * behind the bar keeps the clock and icons readable over the cards.
     */
    private fun statusBarScrim() {
        val content = findViewById<android.widget.FrameLayout>(android.R.id.content)
        val scrim = View(this).apply {
            setBackgroundColor(com.styleuikit.core.Ink.withAlpha(getColor(R.color.home_bg), 0.94f))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        content.addView(scrim, android.widget.FrameLayout.LayoutParams(android.widget.FrameLayout.LayoutParams.MATCH_PARENT, 0, android.view.Gravity.TOP))
        ViewCompat.setOnApplyWindowInsetsListener(scrim) { v, insets ->
            val top = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars()).top
            if (v.layoutParams.height != top) v.layoutParams = v.layoutParams.apply { height = top }
            insets
        }
    }
}
