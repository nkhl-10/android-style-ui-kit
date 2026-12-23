package com.styleuikit.sample

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.text.TextUtils
import android.text.format.Formatter
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.styleuikit.liquidglass.GlassTokens
import com.styleuikit.liquidglass.kit.GlassButton
import com.styleuikit.liquidglass.kit.GlassChip
import com.styleuikit.liquidglass.kit.GlassColorPicker
import com.styleuikit.liquidglass.kit.GlassFilePicker
import com.styleuikit.liquidglass.kit.GlassGridItem
import com.styleuikit.liquidglass.kit.GlassIcon
import com.styleuikit.liquidglass.kit.GlassIcons
import com.styleuikit.liquidglass.kit.GlassPickers
import com.styleuikit.liquidglass.kit.GlassSpacingDecoration
import com.styleuikit.liquidglass.kit.GlassTextView
import com.styleuikit.sample.databinding.SectionDataBinding
import com.styleuikit.sample.databinding.SectionPickersBinding
import com.styleuikit.sample.databinding.SectionThemeBinding
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import com.styleuikit.liquidglass.R as LgR

/** 05 Data views: a RecyclerView, list rows, grid tiles, chips and the empty state. */
internal class DataSection(private val host: ShowcaseActivity, private val b: SectionDataBinding) {

    fun bind() {
        val titles = host.resources.getStringArray(R.array.recent_titles)
        val subtitles = host.resources.getStringArray(R.array.recent_subtitles)
        val icons = listOf(
            LgR.drawable.lg_ic_file, LgR.drawable.lg_ic_image, LgR.drawable.lg_ic_layers,
            LgR.drawable.lg_ic_play, LgR.drawable.lg_ic_folder, LgR.drawable.lg_ic_grid,
            LgR.drawable.lg_ic_camera, LgR.drawable.lg_ic_palette,
        )
        val items = titles.indices.map { Recent(icons[it % icons.size], titles[it], subtitles[it]) }
        b.recentList.layoutManager = LinearLayoutManager(host, RecyclerView.HORIZONTAL, false)
        b.recentList.addItemDecoration(GlassSpacingDecoration(host.dp(12), horizontal = true, edge = host.dp(16)))
        b.recentList.adapter = RecentAdapter(items) { host.toast(host.getString(R.string.tapped, it)) }

        listOf(b.itemWifi, b.itemNotifications).forEach { row ->
            row.isClickable = true
            row.setOnClickListener { host.toast(host.getString(R.string.tapped, row.title)) }
        }
        b.itemBackup.isClickable = true
        b.itemBackup.setOnClickListener { b.itemBackupSwitch.toggle() }

        listOf(b.gridPhotos, b.gridMusic, b.gridFiles, b.gridShared).forEach { tile ->
            tile.setOnClickListener { host.toast(host.getString(R.string.tapped, tile.title)) }
        }

        val check = AppCompatResources.getDrawable(host, LgR.drawable.lg_ic_check)
        var firstId = View.NO_ID
        host.resources.getStringArray(R.array.chip_filters).forEach { name ->
            val chip = GlassChip(host).apply {
                id = View.generateViewId()
                text = name
                isCheckable = true
                checkedIcon = check
                isCheckedIconVisible = true
            }
            if (firstId == View.NO_ID) firstId = chip.id
            b.chipFilters.addView(chip)
        }
        b.chipFilters.setOnCheckedStateChangeListener { group, ids ->
            val chip = ids.firstOrNull()?.let { group.findViewById<Chip>(it) } ?: return@setOnCheckedStateChangeListener
            b.chipCaption.text = host.getString(R.string.chip_showing, chip.text)
        }
        b.chipFilters.check(firstId)

        host.resources.getStringArray(R.array.chip_tags).forEach { tag ->
            b.chipTags.addView(GlassChip(host).apply {
                text = tag
                isCloseIconVisible = true
                closeIcon = AppCompatResources.getDrawable(host, LgR.drawable.lg_ic_close)
                setOnCloseIconClickListener {
                    b.chipTags.removeView(this)
                    host.toast(host.getString(R.string.chip_removed, tag))
                }
            })
        }

        b.emptyState.setAction(host.getString(R.string.empty_action)) {
            host.toast(host.getString(R.string.tapped, host.getString(R.string.empty_action)))
        }
    }

    private data class Recent(val icon: Int, val title: String, val subtitle: String)

    private class RecentAdapter(
        private val items: List<Recent>,
        private val onClick: (String) -> Unit,
    ) : RecyclerView.Adapter<RecentAdapter.Holder>() {

        class Holder(val tile: GlassGridItem) : RecyclerView.ViewHolder(tile)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val width = (150 * parent.resources.displayMetrics.density).toInt()
            return Holder(GlassGridItem(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT)
                isClickable = true
                isFocusable = true
            })
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            holder.tile.setIcon(item.icon)
            holder.tile.title = item.title
            holder.tile.subtitle = item.subtitle
            holder.tile.setOnClickListener { onClick(item.title) }
        }

        override fun getItemCount() = items.size
    }
}

/** 06 Pickers: each row opens its picker and then shows what was picked. */
internal class PickersSection(private val host: ShowcaseActivity, private val b: SectionPickersBinding) {

    private var date: Long? = null
    private var hour = 9
    private var minute = 30
    private var timeChosen = false
    // Starts on the first swatch so the inline picker shows its selected state straight away.
    private var color: Int? = GlassColorPicker.DEFAULT_COLORS.first()
    private var file: GlassFilePicker.FileInfo? = null

    fun bind() {
        b.pickDate.isClickable = true
        b.pickDate.setOnClickListener {
            GlassPickers.date(host, host.getString(R.string.picker_date_title), date) {
                date = it
                render()
            }
        }
        b.pickTime.isClickable = true
        b.pickTime.setOnClickListener {
            GlassPickers.time(host, host.getString(R.string.picker_time_title), hour, minute) { h, m ->
                hour = h
                minute = m
                timeChosen = true
                render()
            }
        }
        b.pickColor.isClickable = true
        b.pickColor.setOnClickListener {
            GlassPickers.color(host, host.getString(R.string.picker_color_title), selected = color) {
                color = it
                render()
            }
        }
        b.pickFile.isClickable = true
        b.pickFile.setOnClickListener { host.filePicker.launch() }

        b.colorInline.setColors(GlassColorPicker.DEFAULT_COLORS, GlassColorPicker.DEFAULT_NAMES)
        b.colorInline.onColorSelected = {
            color = it
            render()
        }
        render()
    }

    fun onFilePicked(uri: Uri) {
        file = GlassFilePicker.describe(host, uri)
        render()
    }

    private fun render() {
        b.pickDate.trailingText = date?.let {
            DateFormat.getDateInstance(DateFormat.MEDIUM).apply { timeZone = TimeZone.getTimeZone("UTC") }
                .format(Date(it))
        }
        b.pickTime.trailingText = if (timeChosen) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
            }
            android.text.format.DateFormat.getTimeFormat(host).format(cal.time)
        } else {
            null
        }
        val chosen = color
        val index = chosen?.let { GlassColorPicker.DEFAULT_COLORS.indexOf(it) } ?: -1
        b.pickColor.trailingText = GlassColorPicker.DEFAULT_NAMES.getOrNull(index)
        if (chosen != null) b.pickColor.setIcon(LgR.drawable.lg_ic_palette, chosen) else b.pickColor.setIcon(LgR.drawable.lg_ic_palette)
        b.colorInline.select(chosen)
        b.pickFile.subtitle = file?.let {
            val size = if (it.size >= 0) Formatter.formatShortFileSize(host, it.size) else "?"
            host.getString(R.string.picker_file_size, it.name, size)
        } ?: host.getString(R.string.picker_file_kind)
    }
}

/** 07 Theme: light/dark, the type scale, radii, spacing and the icon set. */
internal class ThemeSection(private val host: ShowcaseActivity, private val b: SectionThemeBinding) {

    fun bind() {
        val dark = host.isDark
        b.btnLight.variant = if (dark) GlassButton.Variant.GLASS else GlassButton.Variant.PRIMARY
        b.btnDark.variant = if (dark) GlassButton.Variant.PRIMARY else GlassButton.Variant.GLASS
        b.btnLight.setOnClickListener { host.setDark(false) }
        b.btnDark.setOnClickListener { host.setDark(true) }

        GlassTextView.Role.entries.forEach { role ->
            val name = role.name.lowercase().replaceFirstChar { it.uppercase() }
            b.typeCard.addView(GlassTextView(host).apply {
                this.role = role
                text = host.getString(R.string.type_row, name, role.sizeSp.toInt())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, host.dp(6), 0, host.dp(6))
            })
        }

        val surface = GlassTokens.color(host, LgR.attr.lgColorGlassSurface)
        val stroke = GlassTokens.color(host, LgR.attr.lgColorGlassStroke)
        val accent = GlassTokens.color(host, LgR.attr.lgColorAccent)
        val radii = listOf(
            "xs" to LgR.dimen.lg_corner_radius_xs,
            "sm" to LgR.dimen.lg_corner_radius_sm,
            "md" to LgR.dimen.lg_corner_radius,
            "lg" to LgR.dimen.lg_corner_radius_lg,
        )
        radii.forEach { (name, res) ->
            val px = host.resources.getDimension(res)
            b.shapeGrid.addView(shapeCell(px, "$name ${(px / host.density).toInt()}dp", surface, stroke))
        }
        b.shapeGrid.addView(shapeCell(host.dp(32).toFloat(), host.getString(R.string.shape_pill), surface, stroke))

        listOf(
            "xs" to LgR.dimen.lg_space_xs,
            "sm" to LgR.dimen.lg_space_sm,
            "md" to LgR.dimen.lg_space_md,
            "lg" to LgR.dimen.lg_space_lg,
            "xl" to LgR.dimen.lg_space_xl,
        ).forEach { (name, res) ->
            val px = host.resources.getDimensionPixelSize(res)
            b.spacingCard.addView(spacingRow("lg_space_$name · ${(px / host.density).toInt()}dp", px, accent))
        }

        b.demoIcons.text = host.getString(R.string.api_icons, GlassIcons.all.size)
        GlassIcons.all.forEach { icon ->
            b.iconGrid.addView(LinearLayout(host).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(host.dp(2), host.dp(10), host.dp(2), host.dp(10))
                addView(GlassIcon(host).apply { setImageResource(icon.res) })
                addView(GlassTextView(host).apply {
                    role = GlassTextView.Role.CAPTION
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    text = icon.name.replace('_', ' ')
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(0, host.dp(6), 0, 0)
                })
            })
        }
    }

    private fun shapeCell(radius: Float, label: String, surface: Int, stroke: Int): View =
        LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(View(host).apply {
                background = GradientDrawable().apply {
                    cornerRadius = radius
                    setColor(surface)
                    setStroke(host.dp(1), stroke)
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, host.dp(64)))
            addView(GlassTextView(host).apply {
                role = GlassTextView.Role.CAPTION
                text = label
                gravity = Gravity.CENTER
                setPadding(0, host.dp(6), 0, 0)
            })
        }

    private fun spacingRow(label: String, px: Int, accent: Int): View =
        LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = host.dp(36)
            addView(GlassTextView(host).apply {
                role = GlassTextView.Role.LABEL
                typeface = Typeface.MONOSPACE
                text = label
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(View(host).apply {
                background = GradientDrawable().apply {
                    cornerRadius = host.dp(3).toFloat()
                    setColor(accent)
                }
            }, LinearLayout.LayoutParams(px * 3, host.dp(12)))
        }
}
