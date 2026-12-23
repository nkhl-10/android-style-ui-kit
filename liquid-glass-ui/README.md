# liquid-glass-ui

The liquid-glass component set: blur, transparency and a light rim, as one Android library instead
of a copy per app. One of the five style SDKs in [`android-style-uikit`](../README.md).

`com.styleuikit:liquid-glass-ui:0.1.0` · namespace `com.styleuikit.liquidglass` · Android XML Views, no
Compose · `minSdk 26`, `compileSdk 37`.

## Screenshots

Sample showcase on the Pixel emulator: top of the screen, the component index further down, and
dark theme.

| Light | Controls | Dark |
|---|---|---|
| <img src="../docs/screenshots/liquid_light.webp" width="220" alt="Liquid Glass, light theme"> | <img src="../docs/screenshots/liquid_controls.webp" width="220" alt="Liquid Glass, controls, light theme"> | <img src="../docs/screenshots/liquid_dark.webp" width="220" alt="Liquid Glass, dark theme"> |

## Why it exists

Components like these tend to be copied into every app that wants the look, and the copies drift
apart: two copies means two sets of fixes. This library is the single copy.

It contains **no brand colour of its own**. Every component resolves colour from a theme
attribute, so each app brands the whole set from one place.

## Install

Settings and dependencies of the consuming app (the repository is `android-style-uikit`; see
[its README](../README.md)):

```kotlin
// settings.gradle.kts
includeBuild("../android-style-uikit")

// app/build.gradle.kts
implementation("com.styleuikit:liquid-glass-ui")
```

or publish locally and depend on the coordinate:

```bash
./gradlew :liquid-glass-ui:publishToMavenLocal   # com.styleuikit:liquid-glass-ui:0.1.0
```

## Theming: the whole API is fifteen attributes

Either extend the library theme:

```xml
<style name="Theme.MyApp" parent="Theme.LiquidGlass">
    <item name="lgColorAccent">@color/my_brand</item>
</style>
```

…or keep your own theme and merge the overlay, which only defines this library's attributes and
cannot disturb anything else. Set the tokens you want in your theme, then merge the rest in the
activity. `force = false` fills in only what your theme left unset, so your values win:

```xml
<style name="Theme.MyApp" parent="Theme.Material3.DayNight.NoActionBar">
    <item name="lgColorAccent">@color/my_brand</item>
    <item name="lgColorOnAccent">@color/on_my_brand</item>
</style>
```

```kotlin
override fun onApplyThemeResource(theme: Resources.Theme, resid: Int, first: Boolean) {
    super.onApplyThemeResource(theme, resid, first)
    theme.applyStyle(com.styleuikit.liquidglass.R.style.ThemeOverlay_LiquidGlass, false)
}
```

An `android:theme` item inside an app theme does not merge anything: it applies only as a view
attribute, so do not use it for this.

| Attribute | Purpose |
|---|---|
| `lgColorGlassSurface` | Translucent fill. Alpha matters: a fully opaque value is not glass. |
| `lgColorGlassStroke` | Hairline for dividers and focused fields, and the edge of a pane with the liquid material switched off. |
| `lgColorGlassHighlight` | Top sheen. Set transparent to switch off. |
| `lgColorOnGlass` | Primary text/icons. Must clear **4.5:1** over the composited surface. |
| `lgColorOnGlassMuted` | Secondary text. The defaults clear **4.5:1** on glass and on vivid backdrops. |
| `lgColorAccent` | Your brand. Selected nav item, active tab. The one most apps override. |
| `lgColorOnAccent` | Ink on a solid accent fill where it comes from the theme (the date and time pickers). White on a deep accent, near-black on a light one. Set it with the accent. |
| `lgColorError` | Errors and destructive actions: field error text, the danger button, the error badge. |
| `lgColorSuccess` | Success badge and confirmations. |
| `lgColorWarning` | Warning states. |
| `lgColorScrim` | Modal scrim. Material and HIG both want 40–60% black. |
| `lgColorScrimOpaque` | For a state that must fully hide what is behind it. |
| `lgCornerRadius` | Shared radius, so bars, cards and buttons read as one family. |
| `lgBlurRadius` | Blur strength. Honoured on API 31+. |
| `lgGlassStrokeWidth` | Hairline width for dividers and focused fields (1dp). The glass border has its own, in `GlassBorder`. |

One style hook sits outside the fifteen: `lgChipStyle`, the default style of `GlassChip`. The library's
(`Widget.LiquidGlass.Chip`) is Material's action chip with its opaque surface layer removed, so
chips stay glass. Point it at a child of that style to restyle every chip.

Defaults ship for **both** light and dark (`values/` and `values-night/`). Glass in light mode is
a white veil (`#57FFFFFF`), not the dark navy used in dark mode — reusing one value for both is
the usual way a glass set becomes unreadable in the theme it was not designed in.

## Components

**Glass surfaces** — `GlassBlur`, `GlassBlurView`, `GlassBar`, `GlassIconButton`,
`GlassDrawable`, `StrokedTextView`, `GlassTokens`

**Navigation** — `BottomNav`, `LensBottomNav`, `LensTabLayout`, `LensTabs`, `Lens`, `NavInk`,
`NavHideBehavior`, `ScrollHideBottomNav`

`GlassBlur` uses `RenderEffect` on API 31+ and falls back to a software box blur on 26–30, so the
set works on the Android 10 kiosks as well as on current phones.

**The liquid material** (`LiquidLens`, `GlassRim`). On by default on every pane (`GlassBlur.liquid`)
and on the bottom bar (`GlassDrawable(liquid = LiquidLens.Surface(context))`):

- **Vibrancy**: the blurred backdrop is saturated ×1.8, the way light through glass keeps its colour (API 31+).
- **Lens**: near the rim the pane bends what is behind it, with a slight colour split, as a thick rounded edge does (AGSL, API 33+).
- **Sheen and rim**: a soft highlight across the top, and a border lit from the top left (`GlassRim`).

Buttons (glass variant), chips, text fields, dialogs and sheets draw the same rim
(`GlassRimDrawable` for drawable-backed surfaces).

**Border colour and thickness: `GlassBorder`.** One Kotlin object holds every value of the glass
border, so restyling it is a change of numbers in one file:

| Value | Default (light / dark) | Where it shows |
|---|---|---|
| `widthDp` | `1f` | Thickness of every glass border |
| `light.lit` / `dark.lit` | `#FFFFFFFF` / `#99FFFFFF` | Top-left and bottom-right corners |
| `light.side` / `dark.side` | `#8CE2E8F0` / `#33FFFFFF` | Along the four sides |
| `light.shade` / `dark.shade` | `#A6B8C2D0` / `#1FFFFFFF` | Top-right and bottom-left corners |

Edit the defaults in `GlassBorder.kt` to change it for every app, or assign before the first
screen in one app:

```kotlin
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        GlassBorder.widthDp = 1.5f
        GlassBorder.light = GlassBorder.Colors(lit = 0xFFFFFFFF.toInt(), side = 0x99FFFFFF.toInt(), shade = 0x40CBD5E1)
    }
}
```

Keep the three colours light: a dark one reads as a drawn outline, not glass.

A pane with its own edge (`app:glassEdge`, or `GlassBlur.edge` in code) draws that edge **instead
of** the `GlassBorder` rim, never both: two 1dp lines a pixel apart read as one thick border, and a
host's edge can carry meaning (a coloured status stroke). Remove `app:glassEdge` to get the rim.
Because `GlassBorder` is shared, a change to it reaches every app built on this library; to restyle
one screen only, give its panes their own `app:glassEdge`.

**Older Android (below 12): `GlassFallback`.** Live blur needs RenderEffect (API 31). Below that, a
software draw of the whole window costs about 660ms on an Android 10 kiosk, so it is never done.
Instead `GlassFallback` (on automatically below API 31):

- blurs, on the CPU, only the layers behind everything: the window background and any view that
  covers the window (a full-screen backdrop image). Panes keep the page's colours, as on a newer
  device; content scrolling under a pane is hidden rather than blurred;
- blurs a camera preview set as `TexturePreviewBackdrop`, at 15Hz, as on newer devices;
- keeps the same tint, sheen, border and vibrancy, so text contrast is what it is on API 31+
  (measured: identical, 7.9:1, on the sample's intro card). Only the Android 13 lens is missing;
- makes dialogs and sheets opaque (no cross-window blur).

Set `GlassFallback.enabled = true` on a newer device to see the older look; the sample has a
"Show the Android 11 look" switch for it.

### UI kit (`com.styleuikit.liquidglass.kit`)

The everyday components an app screen is built from, in the same glass and the same tokens. Each
one is a normal View (most extend the Material or AppCompat widget it replaces), so it is used in
XML and Kotlin like the platform version.

| Group | Component | What it adds |
|---|---|---|
| Basic | `GlassTextView` | Six type roles (`app:lgTextRole` display, headline, title, body, label, caption); `app:lgMuted` |
| | `GlassEditText` | Frosted field; the rim turns accent while focused and red on `errorState` |
| | `GlassButton` | `app:lgVariant` primary, glass, outline, text, danger; 48dp pill; `isLoading`; a disabled filled button turns to plain glass with dimmed ink |
| | `GlassFab` | Floating action button on accent glass: `app:lgFabSize` normal (56dp) or mini (48dp); floats 6dp by default |
| | `GlassFabMenu` | A `GlassFab` that opens a column of mini FABs above it (its XML children); plus turns to a cross; `expand`/`collapse`/`toggle` |
| | `GlassImageView` | Rounded or circle (`app:lgCircle`) crop with the glass rim |
| | `GlassIcon`, `GlassIcons` | Three sizes, three tones; 45 `lg_ic_*` vector icons |
| | `GlassDivider` | Hairline in the rim colour, full, inset or vertical |
| Input | `GlassTextField` | Visible label, helper text, and an error that screen readers announce |
| | `GlassCheckBox`, `GlassRadioButton`, `GlassSwitch` | Accent when on; disabled stays visible |
| | `GlassDropdown` | A glass popup list; `setItems`, `select`, `onItemSelected` |
| | `GlassSearchBar` | Frosted bar with a clear button; `onQueryChanged`, `onSearch` |
| | `GlassSlider` | Material Slider with an accent-ringed thumb |
| Layout | `GlassToolbar` | Navigation button, title, subtitle and actions on a `GlassBar` |
| | `GlassCard` | The frosted card (existing) |
| | `GlassStack` | LinearLayout with one even gap (`app:lgGap`) |
| | `GlassGrid` | Equal columns (`app:lgColumns`), one gap, rows as tall as their tallest cell |
| | Bottom navigation, tab layout | `LensBottomNav`, `LensGlassBar`, `LensTabLayout` (above) |
| Feedback | `GlassDialog` | Builder: icon, title, message, up to two actions, destructive in red |
| | `GlassBottomSheet` | Rounded glass sheet with a drag handle; opens expanded |
| | `GlassToast` | Drawn in the app's window, floats above the bottom bar |
| | `GlassSnackbar` | Inverse bar with an accent action; `anchor` is used only while it is visible |
| | `GlassLinearProgress`, `GlassCircularProgress` | Determinate and indeterminate |
| | `GlassLoadingDialog` | Blocking spinner with a message |
| Data | `GlassSpacingDecoration` | One gap for a RecyclerView, horizontal or vertical |
| | `GlassListItem` | Icon, title, subtitle, trailing text, badge or switch, chevron |
| | `GlassGridItem` | Frosted tile with icon, title and supporting line |
| | `GlassChip` | Filter (single choice) and removable tag chips |
| | `GlassBadge` | Count, dot or short label in accent, error, success or neutral; caps at 99+ |
| | `GlassEmptyState` | Icon, title, message and the action that fixes it |
| Pickers | `GlassPickers.date`, `.time` | Material's pickers in the kit's colours, M3 or M2 host |
| | `GlassPickers.color`, `GlassColorPicker` | Swatch palette, as a dialog or inline |
| | `GlassFilePicker` | System document picker; no storage permission |

**Press feel.** `GlassButton`, `GlassChip`, `GlassIconButton`, `GlassFab` and any clickable
`GlassCard`/`GlassBar`/`GlassBlurView` sink a few dp while held (94% for a button, about 98% for a
full-width card) and spring back with one small overshoot; glass panes also brighten (a white glow).
It follows the view's pressed state, so keyboard and D-pad presses get it and app touch listeners are
untouched. It is a transform, never a relayout. With system animations off the control does not move
and only the glow shows. Switch it off for the whole app with `GlassPress.enabled = false`.

**Depth.** `app:glassElevation="4dp"` floats a glass pane over the page with a soft platform shadow
(`GlassFab` uses 6dp by default; the bottom bar takes `BottomNav.depth(bar, 6f)` after
`BottomNav.glass`). A platform shadow shows through anything translucent, so the pane's outline is
solid only while its opaque blurred backdrop is drawn: the shadow falls outside the glass and never
greys it. That needs an opaque window background, which a glass screen has anyway. The shadow is
drawn by the render thread. Off (0) by default, so existing screens do not change. How dark it is comes from the
app theme (`android:spotShadowAlpha`, `android:ambientShadowAlpha`; platform defaults 0.19 and
0.039, which are faint over a photo; the sample uses 0.3 and 0.1). As everywhere on Android, a
shadow barely shows on a dark theme.

Dialogs and the sheet ask Android 12+ to blur the screen behind them. Where the device has no
cross-window blur (older Android, battery saver, or a phone without it) their surface is made
opaque instead.

## Showcase screen: every component on one page

In the repository's `:sample` app (`com.styleuikit.sample`), the Liquid Glass card on the
style picker opens `ShowcaseActivity`: one page that renders every public component the way an app
would wire it, in light and dark:

```bash
./gradlew :sample:assembleDebug     # sample/build/outputs/apk/debug/sample-debug.apk
./gradlew :sample:installDebug
```

The page follows the UI-kit checklist. Tap a name in the index to jump to its demo.

| Section | Components on it |
|---|---|
| Header | `GlassBlurView` (floating capsule, `app:glassElevation="4dp"`), `GlassIconButton` (light/dark toggle) |
| Intro | Background picker: five photos (City, Night, Mountains, Coast, Trees) and two drawn styles (Aurora, Stripes), so the glass can be judged over real-world content |
| Index | Every component by group, as `GlassChip` jump links |
| 01 Basic | `GlassTextView`, `GlassEditText`, `GlassButton` (all variants + loading), `GlassFab` (normal, mini) and `GlassFabMenu` over a small screen, `GlassImageView`, `GlassIcon`, `GlassDivider` |
| 02 Input | `GlassTextField` (with error), `GlassCheckBox`, `GlassRadioButton`, `GlassSwitch` (one really switches the theme), `GlassDropdown`, `GlassSearchBar` (live filter), `GlassSlider` |
| 03 Layout | `GlassToolbar`, `GlassCard`, `GlassStack`, `GlassGrid`, `LensTabLayout` + `LensTabs.dress`, `LensGlassBar` + `ScrollHideBottomNav` in a mini app shell |
| 04 Dialogs and feedback | `GlassDialog` (normal + destructive), `GlassBottomSheet`, `GlassToast`, `GlassSnackbar`, progress bars, `GlassLoadingDialog` |
| 05 Data | RecyclerView + `GlassSpacingDecoration`, `GlassListItem`, `GlassGridItem`, `GlassChip`, `GlassBadge`, `GlassEmptyState` |
| 06 Pickers | Date, time, colour (dialog + inline) and file pickers |
| 07 Theme | Light/dark, every `lg*` colour token through `GlassTokens`, type roles, corner radii, depth (`app:glassElevation` flat, 4dp, 12dp), spacing, all 45 icons |
| 08 Liquid glass extras | `GlassBlurView` with `app:glassTint`, `GlassBar`, `GlassDrawable`, `GlassIconButton` and `StrokedTextView` over a painted camera scene |
| Bottom bar | `LensBottomNav` + `NavHideBehavior` + `BottomNav.glass/depth/shape/inset/hideOnScroll/show`, used as the page index |

It adopts the library by route 2 (own Material 3 theme + the overlay, merged in
`onApplyThemeResource` with `force = false`). `TexturePreviewBackdrop` is the one piece not shown:
it needs a live camera `TextureView`.

Background photos: Unsplash licence, served by Lorem Picsum. City by Kevin Young, Night by Wojtek
Witkowski, Mountains by Christian Joudrey, Coast by Joseph Barrientos, Trees by Sven Schlager.

## What is deliberately NOT here

- **`AppTopBar` and `StateView`.** Both are layout-backed and pull roughly thirty further app
  resources, including the third-party `sdp` scalable-dimension library (`@dimen/_12sdp`). Pulling
  that into an SDK would hand the dependency to every consumer. They need their layouts rebuilt on
  the tokens above — separate work, not a copy-paste.

## Porting notes

Two pieces of host coupling were removed rather than carried across:

- `BottomNav` looked up `R.id.main` — an id that happened to exist in one app's layout. It now
  uses `android.R.id.content`, the framework's own content root, which every activity has.
- `ScrollHideBottomNav` used the host's `R.id.bottom_nav` as a tag key. It now owns
  `R.id.lg_scroll_hide_tag`.

`BrandTheme.onLight` was ported as `GlassTokens.onLight` instead of depending on an app class. It
clamps an HSV value so a brand colour picked for a dark UI stays legible on a light surface,
keeping the requested hue rather than silently substituting another colour.
