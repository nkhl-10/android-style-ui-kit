# flat-ui

Flat design: solid colours, no shadows or gradients, clear type, colour and ripple for state.

`com.styleuikit:flat-ui:0.1.0` · namespace `com.styleuikit.flat` · prefix `flat_` · depends on
`ui-core` (api).

```kotlin
implementation("com.styleuikit:flat-ui:0.1.0")   // or implementation(project(":flat-ui"))
```

## Screenshots

Sample showcase on the Pixel emulator: top of the screen, the controls further down, and dark theme.

| Light | Controls | Dark |
|---|---|---|
| <img src="../docs/screenshots/flat_light.webp" width="220" alt="Flat, light theme"> | <img src="../docs/screenshots/flat_controls.webp" width="220" alt="Flat, controls, light theme"> | <img src="../docs/screenshots/flat_dark.webp" width="220" alt="Flat, dark theme"> |

## Theme tokens

Set any of these in your theme; each has a light and a dark default (`flat_colors`):
`flatColorPrimary`, `flatColorOnPrimary`, `flatColorPrimaryInk`, `flatColorBackground`,
`flatColorSurface`, `flatColorSurfaceVariant`, `flatColorInk`, `flatColorMuted`,
`flatColorDivider`, `flatColorDanger`.

## Components (18)

| View | Notes |
|---|---|
| `FlatButton` | `app:flatVariant` filled / outline / text; `app:flatColor`. |
| `FlatIconButton` | `app:flatIcon`; `app:flatPlain` for no fill. |
| `FlatFab` | Floating action button. |
| `FlatCard` | `app:flatOutlined`. |
| `FlatListItem` | `app:flatTitle`, `app:flatSubtitle`, `app:flatIcon`, `app:flatShowChevron`, `app:flatShowDivider`. |
| `FlatTextField`, `FlatSearchBar` | Label, helper and error text; search with optional mic. |
| `FlatSwitch`, `FlatCheckbox`, `FlatRadio` | Toggles with labels. |
| `FlatSlider`, `FlatProgress` | Slider; bar or ring progress. |
| `FlatChip`, `FlatBadge` | Checkable chip; count badge (`app:flatCount`). |
| `FlatToolbar`, `FlatBottomNav` | Top bar; bottom navigation with an indicator. |
| `FlatDialog`, `FlatSnackbar` | `FlatDialog.show(...)`, `FlatSnackbar.show(anchor, text, ...)`. |
