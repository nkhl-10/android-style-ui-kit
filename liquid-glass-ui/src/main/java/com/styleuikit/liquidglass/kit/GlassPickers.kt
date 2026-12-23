package com.styleuikit.liquidglass.kit

import android.content.Context
import android.text.format.DateFormat
import android.util.TypedValue
import androidx.annotation.ColorInt
import androidx.fragment.app.FragmentActivity
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.styleuikit.liquidglass.R

/**
 * Date, time and colour pickers in the kit's accent.
 *
 * Date and time are Material's own pickers (calendar and clock, with keyboard entry built in),
 * themed rather than re-implemented: they already handle locales, 12/24-hour clocks and
 * accessibility. The Material 3 look is used on Material 3 hosts and the Material 2 one on older
 * hosts, which lack the colours the newer pickers read. Colour uses [GlassColorPicker] in a
 * [GlassDialog]. For files, see [GlassFilePicker].
 */
object GlassPickers {

    /** Shows a calendar; [onPicked] gets the chosen day as UTC milliseconds at midnight. */
    @JvmStatic
    @JvmOverloads
    fun date(
        activity: FragmentActivity,
        title: CharSequence,
        selection: Long? = null,
        onPicked: (Long) -> Unit,
    ): MaterialDatePicker<Long> {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(title)
            .setSelection(selection ?: MaterialDatePicker.todayInUtcMilliseconds())
            .setTheme(overlay(activity, R.style.ThemeOverlay_LiquidGlass_DatePicker, R.style.ThemeOverlay_LiquidGlass_DatePickerM2))
            .build()
        picker.addOnPositiveButtonClickListener { onPicked(it) }
        picker.show(activity.supportFragmentManager, "lg_date_picker")
        return picker
    }

    /** Shows a clock; [onPicked] gets hour (0-23) and minute. Follows the device's 12/24h setting. */
    @JvmStatic
    @JvmOverloads
    fun time(
        activity: FragmentActivity,
        title: CharSequence,
        hour: Int,
        minute: Int,
        is24Hour: Boolean = DateFormat.is24HourFormat(activity),
        onPicked: (hour: Int, minute: Int) -> Unit,
    ): MaterialTimePicker {
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(if (is24Hour) TimeFormat.CLOCK_24H else TimeFormat.CLOCK_12H)
            .setHour(hour)
            .setMinute(minute)
            .setTitleText(title)
            .setTheme(overlay(activity, R.style.ThemeOverlay_LiquidGlass_TimePicker, R.style.ThemeOverlay_LiquidGlass_TimePickerM2))
            .build()
        picker.addOnPositiveButtonClickListener { onPicked(picker.hour, picker.minute) }
        picker.show(activity.supportFragmentManager, "lg_time_picker")
        return picker
    }

    /** Shows a palette in a glass dialog; [onPicked] runs when the user confirms a colour. */
    @JvmStatic
    @JvmOverloads
    fun color(
        context: Context,
        title: CharSequence,
        colors: IntArray = GlassColorPicker.DEFAULT_COLORS,
        names: Array<String>? = GlassColorPicker.DEFAULT_NAMES,
        @ColorInt selected: Int? = null,
        onPicked: (Int) -> Unit,
    ): GlassDialog {
        var chosen = selected
        val palette = GlassColorPicker(context).apply {
            setColors(colors, names)
            select(selected)
            onColorSelected = { chosen = it }
        }
        return GlassDialog.Builder(context)
            .setIcon(R.drawable.lg_ic_palette)
            .setTitle(title)
            .setView(palette)
            .setNegativeButton(context.getString(R.string.lg_cancel))
            .setPositiveButton(context.getString(R.string.lg_select)) { chosen?.let(onPicked) }
            .show()
    }

    private fun overlay(context: Context, material3: Int, material2: Int): Int {
        val tv = TypedValue()
        val m3 = context.theme.resolveAttribute(
            com.google.android.material.R.attr.colorSurfaceContainerHigh, tv, true,
        )
        return if (m3) material3 else material2
    }
}
