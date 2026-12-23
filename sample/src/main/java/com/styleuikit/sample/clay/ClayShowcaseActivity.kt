package com.styleuikit.sample.clay

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatDialog
import androidx.appcompat.app.AppCompatActivity
import com.styleuikit.sample.R
import com.styleuikit.sample.databinding.ActivityClayBinding
import com.styleuikit.sample.home.SampleTheme
import com.styleuikit.sample.home.ScreenKit
import com.styleuikit.clay.Clay
import com.styleuikit.clay.ClayBottomSheet
import com.styleuikit.clay.ClayDialog
import com.styleuikit.clay.ClayIconButton
import com.styleuikit.clay.ClayMiniButton
import com.styleuikit.clay.ClaySnackbar
import com.styleuikit.core.Ink
import com.styleuikit.clay.R as ClayR
import com.styleuikit.core.R as CoreR

/** Screen 2 for the Claymorphism SDK. */
class ClayShowcaseActivity : AppCompatActivity() {

    private lateinit var b: ActivityClayBinding
    private var upload: ValueAnimator? = null
    private var sheet: AppCompatDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        SampleTheme.applySaved(this)
        super.onCreate(savedInstanceState)
        b = ActivityClayBinding.inflate(layoutInflater)
        setContentView(b.root)
        val dark = SampleTheme.isDark(this)

        ScreenKit.wire(
            this, b.toolbar, b.scroll, b.bottomNav,
            sections = listOf(b.secExample, b.secInput, b.secData, b.secTheme),
            fab = b.fab,
            lightStatusBar = !dark,
            lightNavBar = !dark,
        )

        // Example
        b.hero.setOnClickListener { say(getString(R.string.msg_tapped, getString(R.string.clay_welcome))) }
        b.heroGoSlot.addView(ClayMiniButton(this, 0xFFFFFFFF.toInt(), 44f).apply {
            setImageResource(CoreR.drawable.ui_ic_chevron_right)
            setColorFilter(Clay.accentInk(context))
            contentDescription = getString(R.string.ex_open)
            setOnClickListener { b.scroll.smoothScrollTo(0, b.secBasic.top) }
        })
        quickRow()

        // Basic
        listOf(b.btnPlay, b.btnCancel).forEach { btn -> btn.setOnClickListener { say(getString(R.string.msg_tapped, btn.text)) } }
        iconRow()
        b.fab.setOnClickListener { say(getString(R.string.msg_fab)) }

        // Input
        b.search.onSubmit = { q -> say(getString(R.string.msg_search, q)) }
        b.search.onMic = { say(getString(R.string.msg_voice)) }
        b.slider.onValueChange = { _, v, _ -> sliderLabel(v) }
        sliderLabel(b.slider.value)

        // Data + Layout
        b.cardUpdate.setOnClickListener { say(getString(R.string.msg_tapped, getString(R.string.clay_update))) }
        b.cardTip.setOnClickListener { say(getString(R.string.msg_tapped, getString(R.string.clay_tip))) }
        b.progressSleep.color = getColor(ClayR.color.clay_mint_ink)
        b.demoBar.setNavigation(getDrawable(CoreR.drawable.ui_ic_arrow_left), getString(CoreR.string.ui_navigate_up)) {
            say(getString(R.string.msg_tapped, getString(CoreR.string.ui_navigate_up)))
        }
        b.demoBar.addAction(getDrawable(CoreR.drawable.ui_ic_bell), getString(R.string.ex_notifications)) {
            say(getString(R.string.msg_tapped, getString(R.string.ex_notifications)))
        }

        // Feedback
        b.showDialog.setOnClickListener {
            ClayDialog.show(this, getString(R.string.dlg_title), getString(R.string.dlg_message),
                positive = getString(R.string.act_ok), negative = getString(R.string.act_cancel),
                onPositive = { say(getString(R.string.msg_saved)) })
        }
        b.showSnackbar.setOnClickListener {
            ClaySnackbar.show(b.root, getString(R.string.msg_saved), getString(R.string.act_undo),
                above = b.bottomNav, lift = listOf(b.fab)) { say(getString(R.string.msg_restored)) }
        }
        b.showSheet.setOnClickListener { showSheet() }
        b.upload.setOnClickListener { startUpload() }

        // Theme
        // Its state is the theme itself, so it must not restore an old value after a recreate.
        b.darkSwitch.isSaveEnabled = false
        b.darkSwitch.setChecked(dark, animate = false)
        b.darkSwitch.onCheckedChange = { _, _ -> SampleTheme.toggle(this) }
    }

    override fun onDestroy() {
        upload?.cancel()
        sheet?.dismiss()
        super.onDestroy()
    }

    private fun say(text: CharSequence) = ClaySnackbar.show(b.root, text, above = b.bottomNav, lift = listOf(b.fab))

    private fun sliderLabel(v: Float) {
        b.sliderLabel.text = getString(R.string.scr_slider_volume, v.toInt())
    }

    private fun label(text: CharSequence) = TextView(this).apply {
        this.text = text
        gravity = Gravity.CENTER_HORIZONTAL
        setTextColor(Clay.ink(context))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun cell(row: LinearLayout, top: View, name: CharSequence?) {
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        cell.addView(top, LinearLayout.LayoutParams(-2, -2))
        if (name != null) cell.addView(label(name), LinearLayout.LayoutParams(-2, -2))
        row.addView(cell, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun tile(icon: Int, name: CharSequence, ink: Int, fill: Int? = null) =
        ClayIconButton(this, null, 0, defaultFill = fill).apply {
            setImageResource(icon)
            this.ink = ink
            contentDescription = name
            setOnClickListener { say(getString(R.string.msg_tapped, name)) }
        }

    /** Four quick actions as in the reference phone: white clay tiles with coloured icons. */
    private fun quickRow() {
        listOf(
            Triple(CoreR.drawable.ui_ic_home, R.string.ex_home, ClayR.color.clay_orange_ink),
            Triple(CoreR.drawable.ui_ic_chart, R.string.ex_stats, ClayR.color.clay_blue_ink),
            Triple(CoreR.drawable.ui_ic_heart, R.string.ex_like, ClayR.color.clay_pink_ink),
            Triple(CoreR.drawable.ui_ic_settings, R.string.ex_settings, ClayR.color.clay_purple_ink),
        ).forEach { (icon, label, ink) ->
            val name = getString(label)
            cell(b.quickRow, tile(icon, name, getColor(ink)), name)
        }
    }

    /** Icon buttons on pastel clay, each icon in the ink of its tile's hue; the last one disabled. */
    private fun iconRow() {
        listOf(
            Triple(CoreR.drawable.ui_ic_home, ClayR.color.clay_blue, ClayR.color.clay_blue_ink),
            Triple(CoreR.drawable.ui_ic_heart, ClayR.color.clay_pink, ClayR.color.clay_pink_ink),
            Triple(CoreR.drawable.ui_ic_settings, ClayR.color.clay_yellow, ClayR.color.clay_yellow_ink),
            Triple(CoreR.drawable.ui_ic_camera, ClayR.color.clay_mint, ClayR.color.clay_mint_ink),
        ).forEachIndexed { i, (icon, fill, ink) ->
            val names = listOf(R.string.ex_home, R.string.ex_like, R.string.ex_settings, R.string.act_disabled)
            val v = tile(icon, getString(names[i]), getColor(ink), getColor(fill))
            if (i == 3) v.isEnabled = false
            cell(b.iconRow, v, null)
        }
    }

    /** A share sheet: four clay tiles and a soft cancel button. */
    private fun showSheet() {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        lateinit var dialog: AppCompatDialog
        listOf(
            Triple(CoreR.drawable.ui_ic_mail, R.string.clay_share_mail, ClayR.color.clay_blue_ink),
            Triple(CoreR.drawable.ui_ic_image, R.string.clay_share_photos, ClayR.color.clay_pink_ink),
            Triple(CoreR.drawable.ui_ic_file, R.string.clay_share_files, ClayR.color.clay_orange_ink),
            Triple(CoreR.drawable.ui_ic_phone, R.string.clay_share_phone, ClayR.color.clay_mint_ink),
        ).forEach { (icon, label, ink) ->
            val name = getString(label)
            val t = ClayIconButton(this).apply {
                setImageResource(icon)
                this.ink = getColor(ink)
                contentDescription = name
                setOnClickListener {
                    dialog.dismiss()
                    say(getString(R.string.msg_shared, name))
                }
            }
            cell(row, t, name)
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(row, LinearLayout.LayoutParams(-1, -2).apply {
                marginStart = Ink.px(this@ClayShowcaseActivity, -8f)
                marginEnd = Ink.px(this@ClayShowcaseActivity, -8f)
            })
            addView(com.styleuikit.clay.ClayButton(this@ClayShowcaseActivity, defaultSoft = true).apply {
                text = getString(R.string.act_cancel)
                setOnClickListener { dialog.dismiss() }
            }, LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = Ink.px(this@ClayShowcaseActivity, 12f)
                marginStart = Ink.px(this@ClayShowcaseActivity, -8f)
                marginEnd = Ink.px(this@ClayShowcaseActivity, -8f)
            })
        }
        dialog = ClayBottomSheet.show(this, getString(R.string.clay_share), box)
        sheet = dialog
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
