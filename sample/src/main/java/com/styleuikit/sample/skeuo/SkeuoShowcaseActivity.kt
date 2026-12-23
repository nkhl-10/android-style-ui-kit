package com.styleuikit.sample.skeuo

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.styleuikit.sample.R
import com.styleuikit.sample.home.SampleTheme
import com.styleuikit.sample.databinding.ActivitySkeuoBinding
import com.styleuikit.sample.home.ScreenKit
import com.styleuikit.core.Ink
import com.styleuikit.core.UiRadioGroup
import com.styleuikit.skeuo.Skeuo
import com.styleuikit.skeuo.SkeuoButton
import com.styleuikit.skeuo.SkeuoCard
import com.styleuikit.skeuo.SkeuoCheckbox
import com.styleuikit.skeuo.SkeuoDialog
import com.styleuikit.skeuo.SkeuoIconButton
import com.styleuikit.skeuo.SkeuoMaterial
import com.styleuikit.skeuo.SkeuoSnackbar
import com.styleuikit.core.R as CoreR
import com.styleuikit.skeuo.R as SkeuoR

/** Screen 2 for the Skeuomorphism SDK. */
class SkeuoShowcaseActivity : AppCompatActivity() {

    private lateinit var b: ActivitySkeuoBinding
    private var upload: ValueAnimator? = null
    private val pin = StringBuilder()

    override fun onCreate(savedInstanceState: Bundle?) {
        SampleTheme.applySaved(this)
        super.onCreate(savedInstanceState)
        // Textures build on a background thread while the layout inflates.
        Skeuo.prewarm(this)
        b = ActivitySkeuoBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.root.background = Skeuo.page(this)
        val dark = SampleTheme.isDark(this)

        // Leather bars at top and bottom: light system icons in both themes.
        ScreenKit.wire(
            this, b.toolbar, b.scroll, b.bottomNav,
            sections = listOf(b.secExample, b.secInput, b.secData, b.secTheme),
            lightStatusBar = false,
            lightNavBar = false,
        )

        // Example
        b.walletIcon.isClickable = false
        b.walletIcon.isFocusable = false
        b.walletSettings.setOnClickListener { say(getString(R.string.msg_tapped, getString(R.string.ex_settings))) }
        b.balance.setOnClickListener { say(getString(R.string.msg_tapped, getString(R.string.skeuo_balance))) }
        b.balanceGo.setOnClickListener { b.scroll.smoothScrollTo(0, b.secBasic.top) }
        quickRow()
        plan()

        // Basic
        buttonGrid()
        iconRow()

        // Input
        UiRadioGroup(listOf(b.radioDaily, b.radioWeekly, b.radioNever))
        b.slider.onValueChange = { _, v, _ -> b.sliderLabel.text = getString(R.string.scr_slider_volume, v.toInt()) }
        b.sliderLabel.text = getString(R.string.scr_slider_volume, b.slider.value.toInt())
        b.knob.onValueChange = { _, v, _ -> b.knobLabel.text = getString(R.string.skeuo_knob_value, v.toInt()) }
        b.knobLabel.text = getString(R.string.skeuo_knob_value, b.knob.value.toInt())
        keypad()

        // Data
        b.battery.color = 0xFFFFB300.toInt()
        ledger()

        // Layout
        materials()
        b.demoBar.setNavigation(getDrawable(CoreR.drawable.ui_ic_arrow_left), getString(CoreR.string.ui_navigate_up)) {
            say(getString(R.string.msg_tapped, getString(CoreR.string.ui_navigate_up)))
        }
        b.demoBar.addAction(getDrawable(CoreR.drawable.ui_ic_bell), getString(R.string.ex_notifications)) {
            say(getString(R.string.msg_tapped, getString(R.string.ex_notifications)))
        }

        // Feedback
        b.showDialog.setOnClickListener {
            SkeuoDialog.show(this, getString(R.string.dlg_title), getString(R.string.dlg_message),
                positive = getString(R.string.act_ok), negative = getString(R.string.act_cancel),
                onPositive = { say(getString(R.string.msg_saved)) })
        }
        b.showSnackbar.setOnClickListener {
            SkeuoSnackbar.show(b.root, getString(R.string.msg_saved), getString(R.string.act_undo), above = b.bottomNav) {
                say(getString(R.string.msg_restored))
            }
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

    private fun say(text: CharSequence) = SkeuoSnackbar.show(b.root, text, above = b.bottomNav)

    private fun pageLabel(text: CharSequence) = TextView(this).apply {
        this.text = text
        gravity = Gravity.CENTER_HORIZONTAL
        setTextColor(Skeuo.pageInk(context))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun cell(row: LinearLayout, top: View, name: CharSequence?) {
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        cell.addView(top, LinearLayout.LayoutParams(-2, -2))
        if (name != null) cell.addView(pageLabel(name), LinearLayout.LayoutParams(-2, -2))
        row.addView(cell, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun iconButton(icon: Int, name: CharSequence, material: SkeuoMaterial, round: Boolean = false) =
        SkeuoIconButton(this, null, 0, material, defaultRound = round).apply {
            setImageResource(icon)
            contentDescription = name
            setOnClickListener { say(getString(R.string.msg_tapped, name)) }
        }

    /** Four quick actions as in the reference phone: wood, paper, leather and metal tiles. */
    private fun quickRow() {
        listOf(
            Triple(CoreR.drawable.ui_ic_home, R.string.ex_home, SkeuoMaterial.WOOD),
            Triple(CoreR.drawable.ui_ic_chart, R.string.ex_stats, SkeuoMaterial.PAPER),
            Triple(CoreR.drawable.ui_ic_wallet, R.string.skeuo_wallet_tab, SkeuoMaterial.LEATHER),
            Triple(CoreR.drawable.ui_ic_settings, R.string.ex_settings, SkeuoMaterial.METAL),
        ).forEach { (icon, label, material) ->
            val name = getString(label)
            cell(b.quickRow, iconButton(icon, name, material), name)
        }
    }

    /** Today's plan: paper checkboxes in paper ink, one already ticked. */
    private fun plan() {
        listOf(R.string.skeuo_plan_1, R.string.skeuo_plan_2, R.string.skeuo_plan_3).forEachIndexed { i, res ->
            b.plan.addView(SkeuoCheckbox(this).apply {
                text = getString(res)
                labelInk = getColor(SkeuoR.color.skeuo_paper_ink)
                setChecked(i == 0, animate = false)
            }, LinearLayout.LayoutParams(-1, -2))
        }
    }

    /** One button per material, two to a row; the last is glossy green plastic with a phone icon. */
    private fun buttonGrid() {
        val items = listOf(
            R.string.mat_leather to SkeuoMaterial.LEATHER,
            R.string.mat_metal to SkeuoMaterial.METAL,
            R.string.mat_wood to SkeuoMaterial.WOOD,
            R.string.mat_paper to SkeuoMaterial.PAPER,
            R.string.mat_glass to SkeuoMaterial.GLASS,
            R.string.skeuo_call to SkeuoMaterial.PLASTIC,
        )
        items.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { (label, material) ->
                val btn = SkeuoButton(this, null, 0, material).apply {
                    text = getString(label)
                    if (material == SkeuoMaterial.PLASTIC) {
                        setCompoundDrawablesRelativeWithIntrinsicBounds(ContextCompat.getDrawable(context, CoreR.drawable.ui_ic_phone), null, null, null)
                    }
                    setOnClickListener { say(getString(R.string.msg_tapped, text)) }
                }
                row.addView(btn, LinearLayout.LayoutParams(0, -2, 1f))
            }
            b.buttonGrid.addView(row, LinearLayout.LayoutParams(-1, -2))
        }
    }

    /** Round and square icon buttons in different materials; the last one disabled. */
    private fun iconRow() {
        val list = listOf(
            iconButton(CoreR.drawable.ui_ic_star, getString(R.string.ex_favorites), SkeuoMaterial.METAL, round = true),
            iconButton(CoreR.drawable.ui_ic_camera, getString(R.string.skeuo_camera), SkeuoMaterial.GLASS, round = true),
            iconButton(CoreR.drawable.ui_ic_home, getString(R.string.ex_home), SkeuoMaterial.WOOD, round = true),
            iconButton(CoreR.drawable.ui_ic_heart, getString(R.string.ex_like), SkeuoMaterial.LEATHER),
            iconButton(CoreR.drawable.ui_ic_lock, getString(R.string.act_disabled), SkeuoMaterial.METAL).apply { isEnabled = false },
        )
        list.forEach { cell(b.iconRow, it, null) }
    }

    /** A PIN entry: digits show as dots in the steel window; Done reads the code back. */
    private fun keypad() {
        fun show() {
            b.pin.text = if (pin.isEmpty()) getString(R.string.skeuo_pin_hint) else "● ".repeat(pin.length).trim()
            b.pin.alpha = if (pin.isEmpty()) 0.75f else 1f
            b.pin.typeface = if (pin.isEmpty()) android.graphics.Typeface.DEFAULT else android.graphics.Typeface.MONOSPACE
        }
        b.keypad.onKey = { d -> if (pin.length < 6) pin.append(d); show() }
        b.keypad.onDelete = { if (pin.isNotEmpty()) pin.deleteCharAt(pin.lastIndex); show() }
        b.keypad.onDone = {
            if (pin.isNotEmpty()) say(getString(R.string.skeuo_pin_done))
            pin.clear()
            show()
        }
        show()
    }

    /** Three ruled rows on paper: a person, a support line and storage. */
    private fun ledger() {
        val rows = listOf(
            Triple(CoreR.drawable.ui_ic_user, R.string.row_person, R.string.row_person_sub),
            Triple(CoreR.drawable.ui_ic_phone, R.string.row_support, R.string.row_support_sub),
            Triple(CoreR.drawable.ui_ic_file, R.string.row_storage, R.string.row_storage_sub),
        )
        val ink = getColor(SkeuoR.color.skeuo_paper_ink)
        rows.forEachIndexed { i, (icon, title, sub) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = Ink.px(context, 64f)
                isClickable = true
                isFocusable = true
                val t = getString(title)
                setOnClickListener { say(getString(R.string.msg_tapped, t)) }
            }
            row.addView(android.widget.ImageView(this).apply {
                setImageResource(icon)
                setColorFilter(ink)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(Ink.px(this, 24f), Ink.px(this, 24f)))
            val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            texts.addView(TextView(this).apply {
                text = getString(title)
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                paint.isFakeBoldText = true
            })
            texts.addView(TextView(this).apply {
                text = getString(sub)
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            })
            row.addView(texts, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = Ink.px(this@SkeuoShowcaseActivity, 16f) })
            b.ledger.addView(row, LinearLayout.LayoutParams(-1, -2))
            if (i < rows.lastIndex) {
                // A ruled line, as in a notebook.
                b.ledger.addView(View(this).apply { setBackgroundColor(Ink.withAlpha(0xFF6B8FB5.toInt(), 0.45f)) },
                    LinearLayout.LayoutParams(-1, Ink.px(this, 1f)))
            }
        }
    }

    /** One card per material with its name in that material's ink: three, then two and a note. */
    private fun materials() {
        val list = listOf(
            R.string.mat_leather to SkeuoMaterial.LEATHER,
            R.string.mat_paper to SkeuoMaterial.PAPER,
            R.string.mat_wood to SkeuoMaterial.WOOD,
            R.string.mat_metal to SkeuoMaterial.METAL,
            R.string.mat_glass to SkeuoMaterial.GLASS,
        )
        list.chunked(3).forEach { chunk ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            chunk.forEach { (label, material) ->
                val card = SkeuoCard(this, null, 0, material)
                card.addView(TextView(this).apply {
                    text = getString(label)
                    gravity = Gravity.CENTER
                    setTextColor(Skeuo.inkOn(context, material))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    paint.isFakeBoldText = true
                    minHeight = Ink.px(context, 56f)
                })
                row.addView(card, LinearLayout.LayoutParams(0, -2, 1f))
            }
            if (chunk.size < 3) row.addView(pageLabel(getString(R.string.skeuo_textures_note)).apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                setTextColor(Skeuo.pageMuted(context))
                setPadding(Ink.px(context, 8f), 0, 0, 0)
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { gravity = Gravity.CENTER_VERTICAL })
            b.materials.addView(row, LinearLayout.LayoutParams(-1, -2))
        }
    }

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
