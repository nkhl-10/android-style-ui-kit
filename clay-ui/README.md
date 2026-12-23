# clay-ui

Claymorphism: soft, inflated pastel shapes with a light inner highlight, a soft inner shade and one
wide drop shadow in the part's own colour. Presses squash and bounce back.

`com.styleuikit:clay-ui:0.1.0` · namespace `com.styleuikit.clay` · prefix `clay_` · depends on
`ui-core` (api).

## Screenshots

Sample showcase on the Pixel emulator: top of the screen, the controls further down, and dark theme.

| Light | Controls | Dark |
|---|---|---|
| <img src="../docs/screenshots/clay_light.webp" width="220" alt="Claymorphism, light theme"> | <img src="../docs/screenshots/clay_controls.webp" width="220" alt="Claymorphism, controls, light theme"> | <img src="../docs/screenshots/clay_dark.webp" width="220" alt="Claymorphism, dark theme"> |

## Theme tokens

`clayColorBackground`, `clayColorSurface`, `clayColorHighlight`, `clayColorShade`,
`clayColorDrop`, `clayColorInk`, `clayColorMuted`, `clayColorAccent`, `clayColorTrack`,
`clayColorDanger`. Pastels `clay_blue|orange|purple|mint|pink|yellow` each have a `_ink` colour
that reads 4.5:1 or more on them, in light and dark.

## Attributes

- `app:clayColor` / `app:clayInk`: fill and ink of a part.
- `app:clayDepth`: small, medium, large (room 8/5/12, 14/8/22, 21/12/33dp, start/top/bottom);
  `@dimen/clay_bleed_small|medium|large` lines faces up.
- `app:clayVariant` (buttons): accent or soft.
- `app:clayFloat`: the part bobs twice when it comes on screen and again when tapped, then rests
  (no idle redraws). Never moves with animations off.

## Components (17)

`ClayCard`, `ClayButton`, `ClayIconButton` (`app:clayIcon`, `app:claySize`), `ClayFab`,
`ClayChip` (`app:clayCheckedColor`), `ClayBadge` (`app:clayCount`), `ClayAvatar`, `ClaySwitch`,
`ClayCheckbox`, `ClaySlider`, `ClaySearchBar`, `ClayToolbar`, `ClayBottomNavigation`,
`ClayProgressBar`, `ClayDialog`, `ClayBottomSheet` (drag the handle down, back or tap outside to
close), `ClaySnackbar`. Plus `ClayMiniButton`, the small round button used inside cards and bars.
