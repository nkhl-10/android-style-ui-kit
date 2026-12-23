# skeuo-ui

Skeuomorphism: parts that look and behave like real objects. Leather, paper, wood, brushed metal,
smoky glass and glossy plastic, lit from above (light top edge, dark bottom edge, short contact
shadow). A press goes down: the shadow shrinks, the light flips, the label drops, and it clicks.

`com.styleuikit:skeuo-ui:0.1.0` · namespace `com.styleuikit.skeuo` · prefix `skeuo_` · depends
on `ui-core` (api). The SDK ships no images: textures are made in code once and cached.

## Screenshots

Sample showcase on the Pixel emulator: top of the screen, the controls further down, and dark theme.

| Light | Controls | Dark |
|---|---|---|
| <img src="../docs/screenshots/skeuo_light.webp" width="220" alt="Skeuomorphism, light theme"> | <img src="../docs/screenshots/skeuo_controls.webp" width="220" alt="Skeuomorphism, controls, light theme"> | <img src="../docs/screenshots/skeuo_dark.webp" width="220" alt="Skeuomorphism, dark theme"> |

## Setup

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    Skeuo.prewarm(this)                 // builds textures on a background thread
    setContentView(R.layout.my_screen)
    window.setBackgroundDrawable(Skeuo.page(this))   // the wood desk
}
```

Text on the desk uses `@color/skeuo_page_ink` / `skeuo_page_muted`. Text on a material uses
`Skeuo.inkOn(context, material)`: cream on leather and wood, brown on paper, graphite on metal
(all 4.5:1 or more, light and dark). Glass takes the page ink and belongs on the desk.

## Attributes

- `app:skeuoMaterial`: leather, paper, wood, metal, glass, plastic (`app:skeuoColor` = plastic
  colour, or a paper tint such as a yellow sticky note).
- Shadow room 8dp at the sides, 4dp top, 12dp bottom, inside the view: use
  `@dimen/skeuo_bleed` (-8dp) as a horizontal margin to line faces up with text.
- `SkeuoCard`: `app:skeuoPin` (red push pin), `app:skeuoInset` (recessed tray), paper gets a
  lifted corner.
- `SkeuoIconButton`: `app:skeuoIcon`, `app:skeuoSize`, `app:skeuoRound`.
- `SkeuoKnob`: `app:skeuoValue`, `skeuoValueFrom`, `skeuoValueTo`, `skeuoStepSize`, `skeuoSize`.
- `SkeuoClock`: `app:skeuoMaterial` (bezel), `skeuoSize`, `skeuoShowSeconds` (default true; the
  second hand redraws the window once a second while on screen, so turn it off where idle battery
  matters. Without it the clock redraws once a minute).
- Toggles sit on the desk or on leather by default; on paper or metal set `labelInk`.

## Components (15)

| View | Notes |
|---|---|
| `SkeuoButton` | Any material; label embossed; drops on press. |
| `SkeuoIconButton` | Rounded tile or round knob. |
| `SkeuoCard` | Paper note, stitched leather, wood, metal or glass panel. |
| `SkeuoSwitch` | Material pill, dark slot that glows green when on, brass knob that snaps across. |
| `SkeuoCheckbox` | Paper box, pen tick drawn in. |
| `SkeuoRadioButton` | LED in a steel bezel. |
| `SkeuoSlider` | Metal fader: slot, engraved ticks, amber light line, grip cap. |
| `SkeuoKnob` | Rotary dial: circular drag, tick per step (haptic), arrow keys, TalkBack range actions. |
| `SkeuoKeyboard` | Number pad: metal keys, delete, green Done (`onKey`, `onDelete`, `onDone`). |
| `SkeuoClock` | Analog clock; dial drawn once into a bitmap; ticks only while on screen. |
| `SkeuoProgressBar` | Glass tube with glowing liquid (bar) or amber gauge (ring). |
| `SkeuoToolbar` | Stitched leather strip, round leather buttons. |
| `SkeuoNavigationBar` | Leather bar; current tab pressed into the leather, gold, with a green lamp. |
| `SkeuoDialog` | Paper sheet, leather Cancel and green OK. |
| `SkeuoSnackbar` | Stitched leather tag with a gold action. |
