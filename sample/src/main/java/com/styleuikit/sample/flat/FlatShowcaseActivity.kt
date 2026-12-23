package com.styleuikit.sample.flat

import android.animation.ValueAnimator
import android.os.Bundle
import android.util.Patterns
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.styleuikit.sample.R
import com.styleuikit.sample.databinding.ActivityFlatBinding
import com.styleuikit.sample.home.SampleTheme
import com.styleuikit.sample.home.ScreenKit
import com.styleuikit.core.Ink
import com.styleuikit.core.UiRadioGroup
import com.styleuikit.flat.Flat
import com.styleuikit.flat.FlatDialog
import com.styleuikit.flat.FlatIconButton
import com.styleuikit.flat.FlatListItem
import com.styleuikit.flat.FlatSnackbar
import com.styleuikit.core.R as CoreR
import com.styleuikit.flat.R as FlatR

/** Screen 2 for the Flat Design SDK. */
class FlatShowcaseActivity : AppCompatActivity() {

    private lateinit var b: ActivityFlatBinding
    private var upload: ValueAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        SampleTheme.applySaved(this)
        super.onCreate(savedInstanceState)
        b = ActivityFlatBinding.inflate(layoutInflater)
        setContentView(b.root)
        val dark = SampleTheme.isDark(this)

        ScreenKit.wire(
            this, b.toolbar, b.scroll, b.bottomNav,
            sections = listOf(b.secExample, b.secInput, b.secData, b.secTheme),
            fab = b.fab,
            // White icons over the blue bar; the bottom bar is the page surface.
            lightStatusBar = false,
            lightNavBar = !dark,
        )

        b.heroTitle.text = getString(R.string.ex_welcome, getString(R.string.style_flat))
        b.heroGo.setOnClickListener { b.scroll.smoothScrollTo(0, b.secBasic.top) }
        b.seeAll.setOnClickListener { say(getString(R.string.msg_tapped, getString(R.string.ex_see_all))) }

        quickRow()
        listOf(b.quickList, b.dataList).forEach { list ->
            for (i in 0 until list.childCount) {
                val row = list.getChildAt(i) as? FlatListItem ?: continue
                row.setOnClickListener { say(getString(R.string.msg_tapped, row.title)) }
            }
        }
        b.cardNature.setOnClickListener { say(getString(R.string.msg_tapped, getString(R.string.card_nature))) }
        for (i in 0 until b.iconRow.childCount) {
            val v = b.iconRow.getChildAt(i)
            v.setOnClickListener { say(getString(R.string.msg_tapped, v.contentDescription)) }
        }
        listOf(b.btnFilled, b.btnOutline, b.btnPlay, b.btnText).forEach { btn ->
            btn.setOnClickListener { say(getString(R.string.msg_tapped, btn.text)) }
        }
        b.fab.setOnClickListener { say(getString(R.string.msg_fab)) }

        // Input
        b.search.onSubmit = { q -> say(getString(R.string.msg_search, q)) }
        b.search.onMic = { say(getString(R.string.msg_voice)) }
        b.emailCheck.setOnClickListener {
            val text = b.email.text?.toString().orEmpty()
            if (Patterns.EMAIL_ADDRESS.matcher(text).matches()) {
                b.email.error = null
                say(getString(R.string.msg_email_ok))
            } else {
                b.email.error = getString(R.string.scr_field_email_error)
            }
        }
        UiRadioGroup(listOf(b.radioDaily, b.radioWeekly, b.radioNever))
        b.slider.onValueChange = { _, v, _ -> sliderLabel(v) }
        sliderLabel(b.slider.value)

        // Layout
        b.demoBar.setNavigation(getDrawable(CoreR.drawable.ui_ic_arrow_left), getString(CoreR.string.ui_navigate_up)) {
            say(getString(R.string.msg_tapped, getString(CoreR.string.ui_navigate_up)))
        }
        b.demoBar.addAction(getDrawable(CoreR.drawable.ui_ic_search), getString(R.string.nav_search)) {
            say(getString(R.string.msg_tapped, getString(R.string.nav_search)))
        }
        blocks()

        // Feedback
        b.showDialog.setOnClickListener {
            FlatDialog.show(this, getString(R.string.dlg_title), getString(R.string.dlg_message),
                positive = getString(R.string.act_ok), negative = getString(R.string.act_cancel),
                onPositive = { say(getString(R.string.msg_saved)) })
        }
        b.showSnackbar.setOnClickListener {
            FlatSnackbar.show(b.root, getString(R.string.msg_saved), getString(R.string.act_undo), above = b.bottomNav, lift = listOf(b.fab)) {
                say(getString(R.string.msg_restored))
            }
        }
        b.upload.setOnClickListener { startUpload() }

        // Theme
        // Its state is the theme itself, so it must not restore an old value after a recreate.
        b.darkSwitch.isSaveEnabled = false
        b.darkSwitch.setChecked(dark, animate = false)
        b.darkSwitch.onCheckedChange = { _, _ -> SampleTheme.toggle(this) }
        palette()
    }

    override fun onDestroy() {
        upload?.cancel()
        super.onDestroy()
    }

    private fun say(text: CharSequence) = FlatSnackbar.show(b.root, text, above = b.bottomNav, lift = listOf(b.fab))

    private fun sliderLabel(v: Float) {
        b.sliderLabel.text = getString(R.string.scr_slider_volume, v.toInt())
    }

    /** Four quick actions: a coloured round button over a label, as in the reference phone. */
    private fun quickRow() {
        val items = listOf(
            Triple(CoreR.drawable.ui_ic_home, R.string.ex_home, FlatR.color.flat_blue),
            Triple(CoreR.drawable.ui_ic_chart, R.string.ex_stats, FlatR.color.flat_green),
            Triple(CoreR.drawable.ui_ic_heart, R.string.ex_like, FlatR.color.flat_red),
            Triple(CoreR.drawable.ui_ic_settings, R.string.ex_settings, FlatR.color.flat_orange),
        )
        items.forEach { (icon, label, color) ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
            }
            val name = getString(label)
            cell.addView(FlatIconButton(this).apply {
                setImageResource(icon)
                this.color = getColor(color)
                contentDescription = name
                setOnClickListener { say(getString(R.string.msg_tapped, name)) }
            }, LinearLayout.LayoutParams(Ink.px(this, 56f), Ink.px(this, 56f)))
            cell.addView(TextView(this).apply {
                text = name
                setTextColor(Flat.ink(context))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = Ink.px(this@FlatShowcaseActivity, 6f) })
            b.quickRow.addView(cell, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }

    /** A 3 x 2 grid of solid colour blocks: how flat layouts separate content. */
    private fun blocks() {
        val colors = listOf(
            FlatR.color.flat_blue to "Blue", FlatR.color.flat_green to "Green", FlatR.color.flat_orange to "Orange",
            FlatR.color.flat_red to "Red", FlatR.color.flat_purple to "Purple", FlatR.color.flat_slate to "Slate",
        )
        val gap = Ink.px(this, 8f)
        b.blocks.post {
            val cell = (b.blocks.width - gap * 2) / 3
            colors.forEachIndexed { i, (color, name) ->
                val fill = getColor(color)
                b.blocks.addView(TextView(this).apply {
                    text = name
                    gravity = Gravity.BOTTOM or Gravity.START
                    setPadding(gap + gap / 2, 0, 0, gap + gap / 2)
                    setTextColor(Ink.inkOn(fill))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    paint.isFakeBoldText = true
                    background = Flat.rounded(fill, Ink.dp(context, 12f))
                }, GridLayout.LayoutParams().apply {
                    width = cell
                    height = Ink.px(this@FlatShowcaseActivity, 72f)
                    if (i % 3 != 2) marginEnd = gap
                    if (i < 3) bottomMargin = gap
                })
            }
        }
    }

    private fun palette() {
        val colors = listOf(FlatR.color.flat_blue, FlatR.color.flat_green, FlatR.color.flat_orange,
            FlatR.color.flat_red, FlatR.color.flat_purple, FlatR.color.flat_slate)
        val size = Ink.px(this, 40f)
        colors.forEachIndexed { i, c ->
            b.palette.addView(View(this).apply {
                background = Flat.oval(getColor(c))
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(size, size).apply { if (i > 0) marginStart = Ink.px(this@FlatShowcaseActivity, 12f) })
        }
    }

    /** A pretend upload: the button is disabled while the bar fills, then a message. */
    private fun startUpload() {
        b.upload.isEnabled = false
        b.uploadProgress.setProgress(0f, animate = false)
        upload?.cancel()
        upload = ValueAnimator.ofFloat(0f, 100f).apply {
            duration = 2500L
            addUpdateListener { b.uploadProgress.setProgress(it.animatedValue as Float, animate = false) }
            doOnEndCompat {
                b.upload.isEnabled = true
                say(getString(R.string.msg_uploaded))
            }
            start()
        }
    }

    private fun ValueAnimator.doOnEndCompat(block: () -> Unit) {
        addListener(object : android.animation.AnimatorListenerAdapter() {
            private var cancelled = false
            override fun onAnimationCancel(animation: android.animation.Animator) { cancelled = true }
            override fun onAnimationEnd(animation: android.animation.Animator) { if (!cancelled) block() }
        })
    }
}
