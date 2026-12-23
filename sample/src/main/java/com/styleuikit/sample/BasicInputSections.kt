package com.styleuikit.sample

import android.util.Patterns
import androidx.core.widget.doAfterTextChanged
import com.styleuikit.liquidglass.kit.GlassChip
import com.styleuikit.sample.databinding.SectionBasicBinding
import com.styleuikit.sample.databinding.SectionInputBinding
import com.styleuikit.liquidglass.R as LgR

/** 01 Basic views: wires the buttons and paints the two images. */
internal class BasicSection(private val host: ShowcaseActivity, private val b: SectionBasicBinding) {

    fun bind() {
        listOf(b.btnContinue, b.btnShare, b.btnDetails, b.btnSkip, b.btnDelete).forEach { button ->
            button.setOnClickListener { host.toast(host.getString(R.string.tapped, button.text)) }
        }
        // Loading state: the button ignores taps while its spinner runs.
        b.btnSave.setOnClickListener {
            b.btnSave.isLoading = true
            b.btnSave.postDelayed({
                b.btnSave.isLoading = false
                host.toast(host.getString(R.string.saved), LgR.drawable.lg_ic_check)
            }, LOADING_MS)
        }
        listOf(b.fabCreate, b.fabEdit).forEach { fab ->
            fab.setOnClickListener { host.toast(host.getString(R.string.tapped, fab.contentDescription)) }
        }
        listOf(b.fabRowPhotos, b.fabRowReceipts, b.fabRowNotes).forEach { row ->
            row.setOnClickListener { host.toast(host.getString(R.string.tapped, row.title)) }
        }
        // Each action closes the menu as it runs.
        listOf(b.fabMenuPhoto, b.fabMenuImage, b.fabMenuFile).forEach { action ->
            action.setOnClickListener {
                b.fabMenu.collapse()
                host.toast(host.getString(R.string.tapped, action.contentDescription))
            }
        }
        b.imageRounded.setImageBitmap(host.sceneBitmap(night = false, widthDp = 320, heightDp = 200))
        b.imageCircle.setImageBitmap(host.sceneBitmap(night = true, widthDp = 160, heightDp = 160))
    }

    private companion object {
        const val LOADING_MS = 1_600L
    }
}

/** 02 Input views: validation, the theme switch, dropdown, live search and sliders. */
internal class InputSection(private val host: ShowcaseActivity, private val b: SectionInputBinding) {

    private val fruits: List<String> by lazy { host.resources.getStringArray(R.array.fruits).toList() }

    fun bind() {
        val field = b.fieldEmail
        b.btnCheck.setOnClickListener {
            if (Patterns.EMAIL_ADDRESS.matcher(field.text.trim()).matches()) {
                field.error = null
                host.toast(host.getString(R.string.field_ok), LgR.drawable.lg_ic_check)
            } else {
                field.error = host.getString(R.string.field_email_error)
                field.editText.requestFocus()
            }
        }
        // The error goes as soon as the user starts fixing it, not on the next press of Check.
        field.editText.doAfterTextChanged { if (field.error != null) field.error = null }

        // The theme is the state; the switch only shows it. Left to save itself, the switch came
        // back from the theme change's own recreate with its old value, after this listener was
        // set, and switched the theme straight back.
        b.switchDark.isSaveEnabled = false
        b.switchDark.isChecked = host.isDark
        b.switchDark.setOnCheckedChangeListener { _, on -> host.setDark(on) }

        b.dropdownCaption.text = host.getString(R.string.dropdown_none)
        b.dropdownCity.onItemSelected = { _, item ->
            b.dropdownCaption.text = host.getString(R.string.dropdown_selected, item)
        }

        b.searchBar.onQueryChanged = ::filter
        filter("")

        b.sliderVolume.addOnChangeListener { _, value, _ -> showVolume(value) }
        showVolume(b.sliderVolume.value)
        b.sliderVolume.setLabelFormatter { host.getString(R.string.slider_percent, it.toInt()) }
        b.sliderSteps.addOnChangeListener { _, value, _ -> showSteps(value) }
        showSteps(b.sliderSteps.value)
        b.sliderSteps.setLabelFormatter { host.getString(R.string.slider_percent, it.toInt()) }
    }

    private fun showVolume(value: Float) {
        b.sliderVolumeValue.text = host.getString(R.string.slider_percent, value.toInt())
    }

    private fun showSteps(value: Float) {
        b.sliderStepsValue.text = host.getString(R.string.slider_percent, value.toInt())
    }

    private fun filter(query: String) {
        val matches = fruits.filter { it.contains(query.trim(), ignoreCase = true) }
        b.searchResults.removeAllViews()
        matches.forEach { name ->
            b.searchResults.addView(GlassChip(host).apply {
                text = name
                isClickable = false
                isFocusable = false
            })
        }
        b.searchCount.text = host.resources.getQuantityString(R.plurals.search_results, matches.size, matches.size)
    }
}
