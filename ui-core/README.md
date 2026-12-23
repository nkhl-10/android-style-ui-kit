# ui-core

Shared base for the style SDKs in this repository (`flat-ui`, `neumorphic-ui`, `clay-ui`,
`skeuo-ui`, and `liquid-glass-ui`'s helpers). Apps do not usually depend on it directly: every
style module exposes it with `api(...)`.

`com.styleuikit:ui-core:0.1.0` · namespace `com.styleuikit.core` · resource prefix `ui_` ·
minSdk 26 · XML Views, no Compose.

## What is in it

| Part | Use |
|---|---|
| `Ink` | dp/px/sp, colour helpers (`withAlpha`, `shade`, `inkOn`, contrast), `DISABLED` alpha (0.38). |
| `Motion` | Durations (`SHORT` 120 ms, `MEDIUM` 220, `LONG` 360), `STANDARD` easing, `Spring` interpolator, `enabled()` (false when system animations are off). |
| `Feedback` | `tap`, `tick`, `toggle`, `click`: haptics and the system click sound, which follow the user's settings. |
| `PressFeel` | Press animation driven by `setPressed` (sink, squash, spring release); styles set its numbers. |
| `SoftShadow`, `ShadowLayer` | Blurred outer and inner shadows rendered once at half size into a 24 MB LRU cache. |
| `SoftSurfaceDrawable` | A shape with rest and pressed shadow depths, cross-faded by `fraction`; face colour, gradient or painter; insets that keep the shadow inside the view. |
| `UiToggle`, `UiRadioGroup` | Base for switches, checkboxes and radio buttons: label drawn beside the control, 48dp minimum, TalkBack role and state. |
| `UiSlider` | Base slider: drag, steps with a haptic tick, keys, TalkBack range actions. |
| `UiProgress` | Base bar / ring progress with optional label. |
| `UiToolbar`, `UiNavBar`, `NavItemView` | Base top bar and bottom navigation (menu resource or `setItems`). |
| `UiField`, `UiSearchBar` | Base text field (label, helper, error) and search bar. |
| `UiDialogs`, `UiSnackbar` | Dialog layout and a one-at-a-time snackbar (live region, can lift a FAB). |
| `ui_ic_*` | 37 line icons (24dp vectors). |

## Rules every style follows

- Shadows live inside the view's bounds; each style ships a negative `*_bleed` margin so a face
  lines up with the text around it.
- Controls are at least 48dp tall and keep their label visible.
- Text colours reach 4.5:1 or more against what they sit on, in light and dark.
- Disabled controls stay visible at 0.38 alpha and ignore input. `android:enabled="false"` in XML
  works on every control (plain Views read it themselves; only TextView did before).
- Nothing animates with system animations off; nothing redraws while idle.
