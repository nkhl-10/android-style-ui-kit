# neumorphic-ui

Neumorphism: every part is made of one surface colour and shaped by two shadows, light from the
top left and dark to the bottom right. Parts are raised, pressed in, or both.

`com.styleuikit:neumorphic-ui:0.1.0` · namespace `com.styleuikit.neumorphic` · prefix `neu_` ·
depends on `ui-core` (api).

## Screenshots

Sample showcase on the Pixel emulator: top of the screen, the controls further down, and dark theme.

| Light | Controls | Dark |
|---|---|---|
| <img src="../docs/screenshots/neu_light.webp" width="220" alt="Neumorphism, light theme"> | <img src="../docs/screenshots/neu_controls.webp" width="220" alt="Neumorphism, controls, light theme"> | <img src="../docs/screenshots/neu_dark.webp" width="220" alt="Neumorphism, dark theme"> |

## Theme tokens

`neuColorSurface` (light #E4E9F1, dark #272B33), `neuColorLightShadow`, `neuColorDarkShadow`,
`neuColorInk`, `neuColorMuted`, `neuColorAccent`, `neuColorDanger`. Use the surface colour as the
window background: the effect only works on its own colour.

## Shape and depth

- `app:neuShape`: raised, inset, flat, convex, combined (raised rim with an inset well).
- `app:neuDepth`: small (3dp offset), medium (5dp), large (8dp). The shadow room is kept inside
  the view; use `@dimen/neu_bleed_small|medium|large` as a negative margin to line faces up.
- Buttons go from raised to inset when pressed; `app:neuPinned` keeps an icon button pressed in.

## Components (15)

`NeumorphicCard`, `NeumorphicPanel`, `NeumorphicButton`, `NeumorphicIconButton`
(`app:neuIcon`, `app:neuSize`, `app:neuAccent`), `NeumorphicFab`, `NeumorphicSwitch`,
`NeumorphicCheckbox`, `NeumorphicSlider`, `NeumorphicSearchBar`, `NeumorphicTextField`,
`NeumorphicToolbar`, `NeumorphicBottomNavigation`, `NeumorphicProgressBar`,
`NeumorphicDialog`, `NeumorphicSnackbar`.

Contrast note: the soft look is low contrast by nature. Text and icons use `neuColorInk` /
`neuColorMuted` (4.5:1 or more); keep state readable by shape and colour, not shadow alone.
