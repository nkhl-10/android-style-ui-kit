package com.styleuikit.sample

import android.content.res.ColorStateList
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import androidx.core.widget.NestedScrollView
import com.google.android.material.chip.ChipGroup
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayout
import com.styleuikit.liquidglass.GlassDrawable
import com.styleuikit.liquidglass.GlassFallback
import com.styleuikit.liquidglass.GlassTokens
import com.styleuikit.liquidglass.kit.GlassChip
import com.styleuikit.liquidglass.kit.GlassFilePicker
import com.styleuikit.liquidglass.kit.GlassSnackbar
import com.styleuikit.liquidglass.kit.GlassToast
import com.styleuikit.liquidglass.nav.BottomNav
import com.styleuikit.liquidglass.nav.LensTabs
import com.styleuikit.sample.databinding.ActivityShowcaseBinding
import com.styleuikit.liquidglass.R as LgR

/**
 * One page that renders every component in liquid-glass-ui.
 *
 * The page follows the UI-kit checklist: 01 Basic, 02 Input, 03 Layout, 04 Dialogs and feedback,
 * 05 Data, 06 Pickers, 07 Theme, then 08 the glass engine the kit is built on. Each kit group is
 * its own layout (section_*.xml) wired by its own small class (*Sections.kt). The floating
 * LensBottomNav is the index to five of them: selecting a destination scrolls to its group, and
 * scrolling moves the lens to whichever group is being read.
 *
 * Nothing here is a fake of a component. Every glass surface is the library's own view, wired
 * the way the README tells an app to wire it, so this screen doubles as the integration check
 * the library had never had.
 */
class ShowcaseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityShowcaseBinding

    private val prefs by lazy { getSharedPreferences(PREFS, MODE_PRIVATE) }

    /** The groups the bottom bar jumps to, in the order of its destinations. */
    private val sections: List<View> by lazy {
        listOf(
            binding.basic.secBasic,
            binding.layout.secLayout,
            binding.feedback.secFeedback,
            binding.data.secData,
            binding.theme.secTheme,
        )
    }

    private lateinit var pickers: PickersSection
    private var feedback: FeedbackSection? = null

    /** Registered at construction, as the result API requires; delivers to the Pickers group. */
    internal val filePicker = GlassFilePicker(this) { uri -> pickers.onFilePicked(uri) }

    /** Which destination the bar shows; -1 until the first scroll has been read. */
    private var shownSection = -1

    /** A jump is animating: the scroll it causes must not drag the lens through the sections between. */
    private var spyQuietUntil = 0L

    private val tracks = listOf(
        "Aurora" to "Ambient mix · 3:42",
        "Tidal" to "Lo-fi set · 4:05",
        "Prism" to "Synth suite · 5:18",
    )
    private var track = 0
    private var playing = false

    private var flashOn = false
    private var recording = true
    private var recSeconds = 0
    private val tick = object : Runnable {
        override fun run() {
            recSeconds++
            renderRecording()
            binding.recLabel.postDelayed(this, 1000)
        }
    }

    /**
     * Adoption route 2 from the README: the app keeps its own theme, and the library's tokens are
     * merged into it. `force = false` fills in only what the app's theme left unset, so the
     * lgColorAccent declared in Theme.Showcase is the one that wins.
     */
    override fun onApplyThemeResource(theme: Resources.Theme, resid: Int, first: Boolean) {
        super.onApplyThemeResource(theme, resid, first)
        theme.applyStyle(LgR.style.ThemeOverlay_LiquidGlass, false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before any glass is created: below Android 12 this is always on; above, the intro
        // card's switch turns it on to show what an older device shows.
        GlassFallback.enabled =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S || prefs.getBoolean(KEY_FALLBACK, false)
        // Before super: the delegate settles day or night while it is created.
        AppCompatDelegate.setDefaultNightMode(
            prefs.getInt(KEY_NIGHT, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        )
        super.onCreate(savedInstanceState)

        // Edge to edge, over a backdrop vivid enough for frost to be seen against.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // No system scrim behind the 3-button navigation bar: it drew a near-opaque white band
        // under the glass bottom bar. The page's own content inset keeps the buttons readable.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        window.setBackgroundDrawable(BackdropDrawable(this, backdropStyle))
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }

        binding = ActivityShowcaseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        savedInstanceState?.let {
            track = it.getInt(KEY_TRACK)
            playing = it.getBoolean(KEY_PLAYING)
            flashOn = it.getBoolean(KEY_FLASH)
            recording = it.getBoolean(KEY_RECORDING, true)
            recSeconds = it.getInt(KEY_REC_SECONDS)
        }

        setUpHeader()
        setUpIntro()
        setUpIndex()

        BasicSection(this, binding.basic).bind()
        InputSection(this, binding.input).bind()
        LayoutSection(this, binding.layout).bind()
        feedback = FeedbackSection(this, binding.feedback).also { it.bind() }
        DataSection(this, binding.data).bind()
        pickers = PickersSection(this, binding.pickers).also { it.bind() }
        ThemeSection(this, binding.theme).bind()

        setUpSurfaces()
        setUpControls(savedInstanceState)
        setUpNavigation(savedInstanceState)
        setUpTokens()
        setUpBottomNav()
    }

    override fun onDestroy() {
        feedback?.release()
        super.onDestroy()
    }

    override fun onStart() {
        super.onStart()
        if (recording) binding.recLabel.postDelayed(tick, 1000)
    }

    override fun onStop() {
        binding.recLabel.removeCallbacks(tick)
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_TRACK, track)
        outState.putBoolean(KEY_PLAYING, playing)
        outState.putBoolean(KEY_FLASH, flashOn)
        outState.putBoolean(KEY_RECORDING, recording)
        outState.putInt(KEY_REC_SECONDS, recSeconds)
        outState.putInt(KEY_TAB, binding.lensTabs.selectedTabPosition)
        outState.putBoolean(KEY_GRID, binding.scene.showGrid)
        outState.putBoolean(KEY_NIGHT_SCENE, binding.scene.isNight)
    }

    // ---- header -----------------------------------------------------------------------------

    private fun setUpHeader() {
        binding.btnTheme.setImageResource(if (isDark) R.drawable.ic_sun else R.drawable.ic_moon)
        binding.btnTheme.contentDescription =
            getString(if (isDark) R.string.cd_to_light else R.string.cd_to_dark)
        binding.btnTheme.setOnClickListener { toggleTheme() }

        /*
         * The page starts under the floating header, measured rather than guessed.
         *
         * The header's position depends on the status-bar inset that BottomNav.shape() pads the
         * root with, which is only known after the first layout. Corrected before the frame is
         * drawn, so the page never shows one frame tucked under the header and then jumps.
         */
        binding.root.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                val scroll = binding.scroll
                val top = binding.header.bottom - scroll.top + dp(16)
                if (binding.header.height == 0 || scroll.paddingTop == top) return true
                scroll.setPadding(scroll.paddingLeft, top, scroll.paddingRight, scroll.paddingBottom)
                return false
            }
        })
    }

    private fun toggleTheme() = setDark(!isDark)

    /** Switches the whole app to dark or light; recreates the activity, so every token re-resolves. */
    internal fun setDark(dark: Boolean) {
        if (dark == isDark) return
        val next = if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        prefs.edit().putInt(KEY_NIGHT, next).apply()
        AppCompatDelegate.setDefaultNightMode(next)
    }

    internal val isDark: Boolean
        get() = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES

    // ---- intro and index --------------------------------------------------------------------

    private fun setUpIntro() {
        val sdk = Build.VERSION.SDK_INT
        binding.blurStatus.text = getString(
            when {
                sdk < Build.VERSION_CODES.S -> R.string.status_blur_fallback
                GlassFallback.enabled -> R.string.status_blur_simulated
                else -> R.string.status_blur_live
            },
            sdk,
        )
        binding.themeStatus.text = getString(if (isDark) R.string.status_dark else R.string.status_light)
        // The kit's groups (01-07); the engine extras are counted separately.
        val kit = indexGroups.dropLast(1).sumOf { (_, entries) -> entries.size }
        binding.countStatus.text = getString(R.string.status_count, kit)
        setUpBackdropPicker()
        setUpBlurMode()
    }

    /**
     * One chip: the Android 11 look on a device that could do better. On an older device that is
     * the only look, so the chip shows it on and cannot be turned off, rather than being hidden.
     */
    private fun setUpBlurMode() {
        val native = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
        val chip = GlassChip(this).apply {
            setText(if (native) R.string.blur_native_fallback else R.string.blur_simulate)
            isCheckable = true
            checkedIcon = AppCompatResources.getDrawable(this@ShowcaseActivity, LgR.drawable.lg_ic_check)
            isCheckedIconVisible = true
            isChecked = GlassFallback.enabled
            isEnabled = !native
        }
        binding.blurModes.addView(chip)
        if (native) return
        chip.setOnCheckedChangeListener { _, on ->
            prefs.edit { putBoolean(KEY_FALLBACK, on) }
            // Every pane, the bottom bar and the dialogs read the switch; a fresh screen starts clean.
            recreate()
        }
    }

    /** The saved background, the city photo until one is picked. */
    private val backdropStyle: BackdropDrawable.Style
        get() = BackdropDrawable.Style.entries.firstOrNull { it.name == prefs.getString(KEY_BACKDROP, null) }
            ?: BackdropDrawable.Style.CITY

    /**
     * One chip per background. Swapping the window background is enough: every pane's capture
     * reads the decor view, so the glass picks the new picture up on the next frame.
     */
    private fun setUpBackdropPicker() {
        val group = binding.backdropStyles
        val current = backdropStyle
        val check = AppCompatResources.getDrawable(this, LgR.drawable.lg_ic_check)
        BackdropDrawable.Style.entries.forEach { style ->
            val chip = GlassChip(this).apply {
                id = View.generateViewId()
                setText(style.label)
                tag = style
                isCheckable = true
                checkedIcon = check
                isCheckedIconVisible = true
                contentDescription = getString(R.string.cd_backdrop, getString(style.label))
            }
            group.addView(chip)
            if (style == current) group.check(chip.id)
        }
        group.setOnCheckedStateChangeListener { g, ids ->
            val style = ids.firstOrNull()?.let { g.findViewById<View>(it)?.tag } as? BackdropDrawable.Style
                ?: return@setOnCheckedStateChangeListener
            if (style == backdropStyle) return@setOnCheckedStateChangeListener
            prefs.edit().putString(KEY_BACKDROP, style.name).apply()
            window.setBackgroundDrawable(BackdropDrawable(this, style))
        }
    }

    /** Every component, by group: the doc's name on the chip, a tap scrolls to its demo. */
    private val indexGroups: List<Pair<Int, List<Pair<String, View>>>> by lazy {
        val b = binding
        listOf(
            R.string.group_basic to listOf(
                "TextView" to b.basic.demoText, "EditText" to b.basic.demoEdit,
                "Button" to b.basic.demoButton, "FAB" to b.basic.demoFab,
                "ImageView" to b.basic.demoImage,
                "Icon" to b.basic.demoIcon, "Divider" to b.basic.demoDivider,
            ),
            R.string.group_input to listOf(
                "Text field" to b.input.demoField, "Checkbox" to b.input.demoCheckbox,
                "RadioButton" to b.input.demoRadio, "Switch" to b.input.demoSwitch,
                "Dropdown" to b.input.demoDropdown, "SearchBar" to b.input.demoSearch,
                "Slider" to b.input.demoSlider,
            ),
            R.string.group_layout to listOf(
                "Toolbar" to b.layout.demoToolbar, "CardView" to b.layout.demoCard,
                "Linear Layout" to b.layout.demoStack, "Grid Layout" to b.layout.demoGrid,
                "Bottom Navigation" to b.demoLensGlassBar, "Tab Layout" to b.demoLensTabs,
            ),
            R.string.group_feedback to listOf(
                "Alert Dialog" to b.feedback.demoDialog, "Bottom Sheet" to b.feedback.demoSheet,
                "Toast" to b.feedback.demoToast, "Snackbar" to b.feedback.demoSnackbar,
                "Progress Bar" to b.feedback.demoProgress, "Loading Dialog" to b.feedback.demoLoading,
            ),
            R.string.group_data to listOf(
                "RecyclerView" to b.data.demoRecycler, "List Item" to b.data.demoListItem,
                "Grid Item" to b.data.demoGridItem, "Chip" to b.data.demoChip,
                "Badge" to b.data.demoBadge, "Empty State" to b.data.demoEmpty,
            ),
            R.string.group_pickers to listOf(
                "Date Picker" to b.pickers.demoPickers, "Time Picker" to b.pickers.demoPickers,
                "Color Picker" to b.pickers.demoColorInline, "File Picker" to b.pickers.demoPickers,
            ),
            R.string.group_theme to listOf(
                "Light / Dark" to b.theme.demoLightDark, "Colors" to b.demoTokens,
                "Typography" to b.theme.demoTypography, "Shapes / Radius" to b.theme.demoShapes,
                "Depth" to b.theme.demoDepth,
                "Spacing" to b.theme.demoSpacing, "Icons" to b.theme.demoIcons,
            ),
            R.string.group_extras to listOf(
                "GlassCard" to b.demoGlassCard, "GlassBlurView" to b.demoGlassBlurView,
                "GlassBar" to b.demoGlassBar, "GlassDrawable" to b.demoGlassDrawable,
                "GlassIconButton" to b.demoGlassIconButton, "StrokedTextView" to b.demoStrokedTextView,
                "GlassTokens" to b.demoTokens,
            ),
        )
    }

    private fun setUpIndex() {
        indexGroups.forEach { (titleRes, entries) ->
            binding.indexGroups.addView(TextView(this).apply {
                setText(titleRes)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                // Primary ink, not muted: these sit straight on the backdrop, which can be a photo.
                setTextColor(token(LgR.attr.lgColorOnGlass))
                // Same halo as the section text.
                setShadowLayer(HALO_RADIUS_PX, 0f, 0f, getColor(R.color.text_halo))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(12) }
            })
            val group = ChipGroup(this).apply {
                chipSpacingHorizontal = dp(8)
                chipSpacingVertical = 0
            }
            entries.forEach { (name, anchor) ->
                group.addView(GlassChip(this).apply {
                    text = name
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    contentDescription = getString(R.string.cd_jump, name)
                    setOnClickListener { jumpTo(anchor) }
                })
            }
            binding.indexGroups.addView(group)
        }
    }

    // ---- 01 surfaces ------------------------------------------------------------------------

    private fun setUpSurfaces() {
        // GlassBlurView panel: its buttons are ordinary children, and stay sharp on the glass.
        binding.panelUndo.setOnClickListener { say(R.string.panel_undone) }
        binding.panelOpen.setOnClickListener { say(R.string.panel_opened) }

        // GlassBar: a working media row.
        binding.mediaPrev.setOnClickListener { track = (track + tracks.size - 1) % tracks.size; renderTrack() }
        binding.mediaNext.setOnClickListener { track = (track + 1) % tracks.size; renderTrack() }
        binding.mediaPlay.setOnClickListener { playing = !playing; renderTrack() }
        renderTrack()

        // GlassDrawable: a pane over a pre-blurred tile, and the same pane as a stadium.
        val tile = GlassDrawable.tile(this)
        val face = token(LgR.attr.lgColorGlassSurface)
        val rim = token(LgR.attr.lgColorGlassStroke)
        val density = resources.displayMetrics.density
        val card = GlassDrawable(tile, face, rim, radiusPx = 20 * density, rimPx = density)
        binding.tileGlass.background = card
        GlassDrawable.attach(binding.tileGlass, card)
        val pill = GlassDrawable(tile, face, rim, radiusPx = 0f, rimPx = density, stadium = true)
        binding.tilePill.background = pill
        GlassDrawable.attach(binding.tilePill, pill)
    }

    private fun renderTrack() {
        val (title, subtitle) = tracks[track]
        binding.mediaTitle.text = title
        binding.mediaSubtitle.text = subtitle
        binding.mediaPlay.setImageResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play)
        binding.mediaPlay.contentDescription = getString(if (playing) R.string.cd_pause else R.string.cd_play)
    }

    // ---- 02 controls ------------------------------------------------------------------------

    private fun setUpControls(saved: Bundle?) {
        saved?.let {
            binding.scene.showGrid = it.getBoolean(KEY_GRID)
            binding.scene.isNight = it.getBoolean(KEY_NIGHT_SCENE)
        }
        binding.btnFlash.setOnClickListener { flashOn = !flashOn; renderControls() }
        binding.btnGrid.setOnClickListener { binding.scene.showGrid = !binding.scene.showGrid; renderControls() }
        binding.btnFlip.setOnClickListener {
            binding.scene.isNight = !binding.scene.isNight
            // The pane turns with its icon; a circle of glass looks the same at any angle.
            it.animate().rotationBy(180f).setDuration(MOTION_MS).start()
        }
        binding.btnRecord.setOnClickListener {
            recording = !recording
            if (recording) {
                recSeconds = 0
                binding.recLabel.postDelayed(tick, 1000)
            } else {
                binding.recLabel.removeCallbacks(tick)
            }
            renderControls()
        }
        renderControls()
    }

    private fun renderControls() {
        val ink = token(LgR.attr.lgColorOnGlass)
        val accent = token(LgR.attr.lgColorAccent)
        binding.btnFlash.imageTintList = ColorStateList.valueOf(if (flashOn) accent else ink)
        binding.btnFlash.isSelected = flashOn
        binding.btnFlash.contentDescription = getString(if (flashOn) R.string.cd_flash_on else R.string.cd_flash_off)

        binding.btnGrid.imageTintList = ColorStateList.valueOf(if (binding.scene.showGrid) accent else ink)
        binding.btnGrid.isSelected = binding.scene.showGrid
        binding.btnGrid.contentDescription =
            getString(if (binding.scene.showGrid) R.string.cd_grid_on else R.string.cd_grid_off)

        binding.btnRecord.setImageResource(if (recording) R.drawable.ic_stop else R.drawable.ic_record)
        binding.btnRecord.imageTintList = ColorStateList.valueOf(if (recording) REC_RED else ink)
        binding.btnRecord.contentDescription =
            getString(if (recording) R.string.cd_record_stop else R.string.cd_record_start)
        renderRecording()
    }

    private fun renderRecording() {
        binding.recLabel.visibility = if (recording) View.VISIBLE else View.INVISIBLE
        binding.recLabel.text = getString(R.string.rec_time, recSeconds / 60, recSeconds % 60)
    }

    // ---- 03 navigation ----------------------------------------------------------------------

    private fun setUpNavigation(saved: Bundle?) {
        val tabs = binding.lensTabs
        val names = listOf(
            R.string.tab_all, R.string.tab_surfaces, R.string.tab_controls, R.string.tab_navigation,
            R.string.tab_tokens, R.string.tab_motion, R.string.tab_accessibility,
        ).map(::getString)
        names.forEach { tabs.addTab(tabs.newTab().setText(it)) }
        LensTabs.dress(tabs)
        val selected = (saved?.getInt(KEY_TAB) ?: 0).coerceIn(0, names.lastIndex)
        tabs.getTabAt(selected)?.select()
        binding.tabsCaption.text = getString(R.string.tabs_selected, names[selected])
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                binding.tabsCaption.text = getString(R.string.tabs_selected, tab.text)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })

        buildAccentRow()

        binding.btnShowBar.setOnClickListener { BottomNav.show(binding.bottomNav) }
    }

    private fun miniShell(): MiniShellFragment? =
        supportFragmentManager.findFragmentById(R.id.mini_shell) as? MiniShellFragment

    /** Swatches that re-brand the hand-built bar's lens glow at runtime. */
    private fun buildAccentRow() {
        val row = binding.accentRow
        row.removeAllViews()
        val current = miniShell()?.accentIndex ?: 0
        val ink = token(LgR.attr.lgColorOnGlass)
        AccentPalette.names.forEachIndexed { index, nameRes ->
            val name = getString(nameRes)
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(AccentPalette.color(this@ShowcaseActivity, index))
                    if (index == current) setStroke(dp(3), ink)
                }
            }
            val target = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
                isClickable = true
                isFocusable = true
                isSelected = index == current
                contentDescription = getString(R.string.cd_accent, name)
                foreground = ContextCompat.getDrawable(this@ShowcaseActivity, rippleBorderless())
                addView(dot, FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))
                setOnClickListener {
                    miniShell()?.setAccent(index)
                    buildAccentRow()
                }
            }
            row.addView(target)
        }
    }

    // ---- 04 tokens --------------------------------------------------------------------------

    private fun setUpTokens() {
        val card = binding.tokenCard
        card.addView(tokenHeading(R.string.tokens_colours))
        listOf(
            "lgColorGlassSurface" to LgR.attr.lgColorGlassSurface,
            "lgColorGlassStroke" to LgR.attr.lgColorGlassStroke,
            "lgColorGlassHighlight" to LgR.attr.lgColorGlassHighlight,
            "lgColorOnGlass" to LgR.attr.lgColorOnGlass,
            "lgColorOnGlassMuted" to LgR.attr.lgColorOnGlassMuted,
            "lgColorAccent" to LgR.attr.lgColorAccent,
            "lgColorScrim" to LgR.attr.lgColorScrim,
            "lgColorScrimOpaque" to LgR.attr.lgColorScrimOpaque,
            "lgColorError" to LgR.attr.lgColorError,
            "lgColorSuccess" to LgR.attr.lgColorSuccess,
            "lgColorWarning" to LgR.attr.lgColorWarning,
        ).forEach { (name, attr) ->
            val colour = token(attr)
            card.addView(tokenRow(name, String.format("#%08X", colour), colour))
        }

        card.addView(tokenHeading(R.string.tokens_dimensions).apply {
            (layoutParams as LinearLayout.LayoutParams).topMargin = dp(12)
        })
        val density = resources.displayMetrics.density
        listOf(
            "lgCornerRadius" to LgR.attr.lgCornerRadius,
            "lgBlurRadius" to LgR.attr.lgBlurRadius,
            "lgGlassStrokeWidth" to LgR.attr.lgGlassStrokeWidth,
        ).forEach { (name, attr) ->
            val value = GlassTokens.dimen(this, attr) / density
            val text = getString(R.string.token_dp, if (value % 1f == 0f) value.toInt().toString() else "%.1f".format(value))
            card.addView(tokenRow(name, text, swatch = null))
        }

        // onLight: a bright brand colour, as given and after the clamp, both on white.
        val brand = ON_LIGHT_SAMPLE
        val fixed = GlassTokens.onLight(brand, brand)
        fillOnLight(binding.onLightBefore, R.string.on_light_before, brand)
        fillOnLight(binding.onLightAfter, R.string.on_light_after, fixed)

        binding.btnThemeFooter.text =
            getString(if (isDark) R.string.theme_button_to_light else R.string.theme_button_to_dark)
        binding.btnThemeFooter.setIconResource(if (isDark) R.drawable.ic_sun else R.drawable.ic_moon)
        binding.btnThemeFooter.setOnClickListener { toggleTheme() }
    }

    private fun tokenHeading(textRes: Int) = TextView(this).apply {
        setText(textRes)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        letterSpacing = 0.12f
        setAllCaps(true)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(token(LgR.attr.lgColorOnGlassMuted))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(8); bottomMargin = dp(4) }
    }

    private fun tokenRow(name: String, value: String, swatch: Int?): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(44)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        if (swatch != null) {
            row.addView(SwatchView(this).apply { color = swatch }, LinearLayout.LayoutParams(dp(28), dp(28)).apply {
                marginEnd = dp(12)
            })
        }
        row.addView(TextView(this).apply {
            text = name
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(token(LgR.attr.lgColorOnGlass))
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(TextView(this).apply {
            text = value
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(token(LgR.attr.lgColorOnGlassMuted))
        })
        return row
    }

    private fun fillOnLight(well: LinearLayout, labelRes: Int, colour: Int) {
        val dark = ON_WHITE_INK
        well.addView(TextView(this).apply {
            setText(labelRes)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(dark)
        })
        well.addView(TextView(this).apply {
            setText(R.string.on_light_sample)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(colour)
        })
        well.addView(TextView(this).apply {
            text = String.format("#%06X", colour and 0xFFFFFF)
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(dark)
        })
        well.addView(TextView(this).apply {
            text = getString(R.string.on_light_ratio, ColorUtils.calculateContrast(colour, Color.WHITE))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(dark)
        })
    }

    // ---- bottom nav: the index to the page --------------------------------------------------

    private fun setUpBottomNav() {
        val bar = binding.bottomNav
        // The library's four helpers, in the order an app shell calls them.
        BottomNav.glass(bar, binding.scroll)
        BottomNav.depth(bar, NAV_DEPTH_DP)
        BottomNav.shape(this, bar)
        BottomNav.inset(bar, binding.scroll)
        BottomNav.hideOnScroll(bar, binding.root)

        bar.setOnItemSelectedListener { item ->
            val index = (0 until bar.menu.size()).first { bar.menu.getItem(it) === item }
            jumpTo(sections[index])
            true
        }
        // Selecting the section already shown goes back to its top, as a tab does.
        bar.setOnItemReselectedListener { item ->
            val index = (0 until bar.menu.size()).first { bar.menu.getItem(it) === item }
            jumpTo(sections[index])
        }

        binding.scroll.setOnScrollChangeListener(
            NestedScrollView.OnScrollChangeListener { _, _, y, _, _ -> followScroll(y) }
        )
        // First placement - after a theme switch the page is restored mid-way, not at the top.
        binding.scroll.post { followScroll(binding.scroll.scrollY) }
    }

    /** Scroll so [target] sits just under the header, and light its section in the bar. */
    private fun jumpTo(target: View) {
        val y = (contentTop(target) - binding.scroll.paddingTop).coerceAtLeast(0)
        spyQuietUntil = SystemClock.uptimeMillis() + JUMP_QUIET_MS
        showSection(sectionAt(contentTop(target)))
        BottomNav.show(binding.bottomNav)
        binding.scroll.smoothScrollTo(0, y)
    }

    /** Move the lens to the section being read. */
    private fun followScroll(scrollY: Int) {
        if (SystemClock.uptimeMillis() < spyQuietUntil) return
        val scroll = binding.scroll
        val index = if (!scroll.canScrollVertically(1)) {
            sections.lastIndex
        } else {
            sectionAt(scrollY + scroll.paddingTop + scroll.height / 3)
        }
        showSection(index)
    }

    private fun sectionAt(y: Int): Int {
        var index = 0
        sections.forEachIndexed { i, v -> if (contentTop(v) <= y) index = i }
        return index
    }

    private fun showSection(index: Int) {
        if (index == shownSection) return
        shownSection = index
        val bar = binding.bottomNav
        bar.menu.getItem(index).isChecked = true
        bar.settleOn(index)
    }

    /** Top of [v] in the scroll view's content coordinates. */
    private fun contentTop(v: View): Int {
        val r = Rect(0, 0, v.width, v.height)
        binding.scroll.offsetDescendantRectToMyCoords(v, r)
        return r.top
    }

    // ---- shared with the section binders ------------------------------------------------------

    /** A GlassToast that floats above the bottom bar. */
    internal fun toast(text: CharSequence, @DrawableRes icon: Int = 0) =
        GlassToast.show(this, text, icon, anchor = binding.bottomNav)

    internal val snackbarHost: View get() = binding.root
    internal val bottomBar: View get() = binding.bottomNav

    internal val density: Float get() = resources.displayMetrics.density

    internal fun dp(value: Int): Int = (value * density).toInt()

    /** The sample scene rendered off screen, as a stand-in photo for the image demos. */
    internal fun sceneBitmap(night: Boolean, widthDp: Int, heightDp: Int): Bitmap {
        val w = dp(widthDp)
        val h = dp(heightDp)
        val scene = SceneView(this).apply { isNight = night }
        scene.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        scene.layout(0, 0, w, h)
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { scene.draw(Canvas(it)) }
    }

    // ---- small helpers ----------------------------------------------------------------------

    private fun token(attr: Int): Int = GlassTokens.color(this, attr)

    private fun rippleBorderless(): Int {
        val tv = TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true)
        return tv.resourceId
    }

    private fun say(textRes: Int) {
        GlassSnackbar.make(binding.root, getString(textRes), Snackbar.LENGTH_SHORT, binding.bottomNav).show()
    }

    private companion object {
        const val PREFS = "showcase"
        const val KEY_NIGHT = "night_mode"
        const val KEY_BACKDROP = "backdrop"
        const val KEY_FALLBACK = "glass_fallback"

        /** The bottom bar floats a little higher than the header: it carries the controls. */
        const val NAV_DEPTH_DP = 6f
        /** Matches android:shadowRadius in the Showcase text styles. */
        const val HALO_RADIUS_PX = 14f
        const val KEY_TRACK = "track"
        const val KEY_PLAYING = "playing"
        const val KEY_FLASH = "flash"
        const val KEY_RECORDING = "recording"
        const val KEY_REC_SECONDS = "rec_seconds"
        const val KEY_TAB = "tab"
        const val KEY_GRID = "grid"
        const val KEY_NIGHT_SCENE = "night_scene"

        const val MOTION_MS = 250L

        /** Long enough for a smooth scroll across the whole page to finish. */
        const val JUMP_QUIET_MS = 900L

        const val REC_RED = 0xFFEF4444.toInt()

        /** A sky blue at full brightness: about 2:1 on white as given. */
        const val ON_LIGHT_SAMPLE = 0xFF4FC3F7.toInt()

        /** Ink for the always-white wells of the onLight demo, in either theme. */
        const val ON_WHITE_INK = 0xFF3A3F47.toInt()
    }
}
