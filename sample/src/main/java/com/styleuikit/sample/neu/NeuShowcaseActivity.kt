package com.styleuikit.sample.neu

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.os.Bundle
import android.util.Patterns
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.styleuikit.sample.R
import com.styleuikit.sample.databinding.ActivityNeuBinding
import com.styleuikit.sample.home.SampleTheme
import com.styleuikit.sample.home.ScreenKit
import com.styleuikit.core.Ink
import com.styleuikit.neumorphic.Neu
import com.styleuikit.neumorphic.NeumorphicCard
import com.styleuikit.neumorphic.NeumorphicDialog
import com.styleuikit.neumorphic.NeumorphicIconButton
import com.styleuikit.neumorphic.NeumorphicSnackbar
import com.styleuikit.core.R as CoreR

/** Screen 2 for the Neumorphism SDK. */
class NeuShowcaseActivity : AppCompatActivity() {

    private lateinit var b: ActivityNeuBinding
    private var upload: ValueAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        SampleTheme.applySaved(this)
        super.onCreate(savedInstanceState)
        b = ActivityNeuBinding.inflate(layoutInflater)
        setContentView(b.root)
        val dark = SampleTheme.isDark(this)

        ScreenKit.wire(
            this, b.toolbar, b.scroll, b.bottomNav,
            sections = listOf(b.secExample, b.secInput, b.secData, b.secTheme),
            fab = b.fab,
            // The bars are the page surface, so the system icons follow the theme.
            lightStatusBar = !dark,
            lightNavBar = !dark,
        )

        b.hero.setOnClickListener { say(getString(R.string.msg_tapped, getString(R.string.neu_morning))) }
        quickRow()
        effectsRow()
        statesRow()
        shapesRow()
        listOf(b.btnPlay, b.btnSave).forEach { btn ->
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
        b.slider.onValueChange = { _, v, _ -> sliderLabel(v) }
        sliderLabel(b.slider.value)

        // Data
        metricsRow()

        // Layout
        b.cardNature.setOnClickListener { say(getString(R.string.msg_tapped, getString(R.string.card_nature))) }
        b.demoBar.setNavigation(getDrawable(CoreR.drawable.ui_ic_arrow_left), getString(CoreR.string.ui_navigate_up)) {
            say(getString(R.string.msg_tapped, getString(CoreR.string.ui_navigate_up)))
        }
        b.demoBar.addAction(getDrawable(CoreR.drawable.ui_ic_more), getString(R.string.ex_settings)) {
            say(getString(R.string.msg_tapped, getString(R.string.ex_settings)))
        }

        // Feedback
        b.showDialog.setOnClickListener {
            NeumorphicDialog.show(this, getString(R.string.dlg_title), getString(R.string.dlg_message),
                positive = getString(R.string.act_ok), negative = getString(R.string.act_cancel),
                onPositive = { say(getString(R.string.msg_saved)) })
        }
        b.showSnackbar.setOnClickListener {
            NeumorphicSnackbar.show(b.root, getString(R.string.msg_saved), getString(R.string.act_undo),
                above = b.bottomNav, lift = listOf(b.fab)) { say(getString(R.string.msg_restored)) }
        }
        b.upload.setOnClickListener { startUpload() }

        // Theme
        // Its state is the theme itself, so it must not restore an old value after a recreate.
        b.darkSwitch.isSaveEnabled = false
        b.darkSwitch.setChecked(dark, animate = false)
        b.darkSwitch.onCheckedChange = { _, _ -> SampleTheme.toggle(this) }
    }

    override fun onDestroy() {
        upload?.cancel()
        super.onDestroy()
    }

    private fun say(text: CharSequence) =
        NeumorphicSnackbar.show(b.root, text, above = b.bottomNav, lift = listOf(b.fab))

    private fun sliderLabel(v: Float) {
        b.sliderLabel.text = getString(R.string.scr_slider_volume, v.toInt())
    }

    private fun label(text: CharSequence, size: Float = 13f, muted: Boolean = false) = TextView(this).apply {
        this.text = text
        gravity = Gravity.CENTER_HORIZONTAL
        setTextColor(if (muted) Neu.muted(context) else Neu.ink(context))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    /** A cell of a row: [top] centred over a label. */
    private fun cell(row: LinearLayout, top: View, name: CharSequence, topParams: LinearLayout.LayoutParams) {
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        cell.addView(top, topParams)
        cell.addView(label(name), LinearLayout.LayoutParams(-2, -2).apply { topMargin = Ink.px(this@NeuShowcaseActivity, 2f) })
        row.addView(cell, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun iconButton(icon: Int, name: CharSequence, pinned: Boolean = false) =
        NeumorphicIconButton(this).apply {
            setImageResource(icon)
            contentDescription = name
            this.pinned = pinned
        }

    /** Four round actions as in the reference phone: the current one is pressed in. */
    private fun quickRow() {
        val items = listOf(
            CoreR.drawable.ui_ic_home to R.string.nav_home,
            CoreR.drawable.ui_ic_search to R.string.nav_search,
            CoreR.drawable.ui_ic_heart to R.string.ex_like,
            CoreR.drawable.ui_ic_user to R.string.nav_profile,
        )
        val buttons = mutableListOf<NeumorphicIconButton>()
        items.forEachIndexed { i, (icon, label) ->
            val name = getString(label)
            val button = iconButton(icon, name, pinned = i == 0)
            buttons += button
            button.setOnClickListener {
                buttons.forEach { it.pinned = it === button }
                say(getString(R.string.msg_tapped, name))
            }
            cell(b.quickRow, button, name, LinearLayout.LayoutParams(-2, -2))
        }
    }

    /** The five core effects, one tile each. */
    private fun effectsRow() {
        val tiles = listOf(
            R.layout.neu_tile_inset to R.string.neu_fx_inner,
            R.layout.neu_tile_raised to R.string.neu_fx_outer,
            R.layout.neu_tile_combined to R.string.neu_fx_combined,
            R.layout.neu_tile_convex to R.string.neu_fx_convex,
            R.layout.neu_tile_accent to R.string.neu_fx_color,
        )
        val size = Ink.px(this, 72f)
        tiles.forEach { (layout, name) ->
            val tile = layoutInflater.inflate(layout, b.fxRow, false)
            cell(b.fxRow, tile, getString(name), LinearLayout.LayoutParams(size, size))
        }
    }

    /** One icon button in each state: normal, pressed (held in), disabled and active (accent). */
    private fun statesRow() {
        val normal = iconButton(CoreR.drawable.ui_ic_home, getString(R.string.neu_state_normal))
        val pressed = iconButton(CoreR.drawable.ui_ic_home, getString(R.string.neu_state_pressed), pinned = true)
        val disabled = iconButton(CoreR.drawable.ui_ic_home, getString(R.string.neu_state_disabled)).apply { isEnabled = false }
        val active = layoutInflater.inflate(R.layout.neu_icon_accent, b.statesRow, false) as NeumorphicIconButton
        active.contentDescription = getString(R.string.neu_state_active)
        listOf(normal to R.string.neu_state_normal, pressed to R.string.neu_state_pressed,
            disabled to R.string.neu_state_disabled, active to R.string.neu_state_active).forEach { (v, name) ->
            if (v.isEnabled) v.setOnClickListener { say(getString(R.string.msg_tapped, getString(name))) }
            cell(b.statesRow, v, getString(name), LinearLayout.LayoutParams(-2, -2))
        }
    }

    /** The same raised surface as a square, a circle and a capsule. */
    private fun shapesRow() {
        val shapes = listOf(
            R.layout.neu_shape_square to R.string.neu_shape_square,
            R.layout.neu_shape_circle to R.string.neu_shape_circle,
            R.layout.neu_shape_capsule to R.string.neu_shape_capsule,
        )
        val h = Ink.px(this, 76f)
        shapes.forEach { (layout, name) ->
            val v = layoutInflater.inflate(layout, b.shapesRow, false)
            val w = if (layout == R.layout.neu_shape_capsule) Ink.px(this, 116f) else h
            cell(b.shapesRow, v, getString(name), LinearLayout.LayoutParams(w, h))
        }
    }

    /** Three metrics, each in an inset well inside the raised dashboard card. */
    private fun metricsRow() {
        val metrics = listOf(
            Triple(CoreR.drawable.ui_ic_chart, R.string.neu_steps, R.string.neu_steps_value),
            Triple(CoreR.drawable.ui_ic_moon, R.string.neu_sleep, R.string.neu_sleep_value),
            Triple(CoreR.drawable.ui_ic_heart, R.string.neu_heart, R.string.neu_heart_value),
        )
        metrics.forEach { (icon, name, value) ->
            val well = layoutInflater.inflate(R.layout.neu_metric, b.metricsRow, false) as NeumorphicCard
            well.findViewById<android.widget.ImageView>(R.id.metric_icon).setImageResource(icon)
            well.findViewById<TextView>(R.id.metric_value).text = getString(value)
            well.findViewById<TextView>(R.id.metric_name).text = getString(name)
            well.contentDescription = getString(R.string.neu_metric_desc, getString(name), getString(value))
            b.metricsRow.addView(well, LinearLayout.LayoutParams(0, -2, 1f))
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
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) { cancelled = true }
                override fun onAnimationEnd(animation: Animator) {
                    if (cancelled) return
                    b.upload.isEnabled = true
                    say(getString(R.string.msg_uploaded))
                }
            })
            start()
        }
    }
}
