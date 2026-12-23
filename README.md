# android-style-uikit

Five Android UI style SDKs from one source: Liquid Glass, Flat, Neumorphism, Claymorphism and
Skeuomorphism. An app adds only the style it uses.

Android XML Views, no Compose. `minSdk 26`, `compileSdk 37`.

## SDKs

| Module | Style | Components | Coordinate |
|---|---|---|---|
| [`liquid-glass-ui`](liquid-glass-ui/README.md) | Liquid Glass: blur, transparency, rim light | 41 | `com.styleuikit:liquid-glass-ui:0.1.0` |
| [`flat-ui`](flat-ui/README.md) | Flat design: solid colour, no shadow | 18 | `com.styleuikit:flat-ui:0.1.0` |
| [`neumorphic-ui`](neumorphic-ui/README.md) | Neumorphism: raised and pressed-in shapes | 15 | `com.styleuikit:neumorphic-ui:0.1.0` |
| [`clay-ui`](clay-ui/README.md) | Claymorphism: puffy pastel 3D shapes | 17 | `com.styleuikit:clay-ui:0.1.0` |
| [`skeuo-ui`](skeuo-ui/README.md) | Skeuomorphism: leather, paper, wood, metal, glass | 15 | `com.styleuikit:skeuo-ui:0.1.0` |

Every style builds on [`ui-core`](ui-core/README.md) (colour and size helpers, motion, haptics;
the four newer styles also use its soft shadows, press motion and base controls), and each style
brings it in by itself. Every style has light and dark themes,
4.5:1 text contrast, 48dp touch targets, TalkBack labels, and no animation when system animations
are off.

## Screenshots

Pixel emulator (Android 17), light and dark. The files are in `docs/screenshots/`.

**Screen 1: style picker**

| Light | Dark |
|---|---|
| <img src="docs/screenshots/picker_light.webp" width="220" alt="Style picker, light theme"> | <img src="docs/screenshots/picker_dark.webp" width="220" alt="Style picker, dark theme"> |

**Screen 2: one showcase per style**

| Style | Top (light) | Controls (light) | Top (dark) |
|---|---|---|---|
| Liquid Glass | <img src="docs/screenshots/liquid_light.webp" width="220" alt="Liquid Glass, light theme"> | <img src="docs/screenshots/liquid_controls.webp" width="220" alt="Liquid Glass, controls, light theme"> | <img src="docs/screenshots/liquid_dark.webp" width="220" alt="Liquid Glass, dark theme"> |
| Flat | <img src="docs/screenshots/flat_light.webp" width="220" alt="Flat, light theme"> | <img src="docs/screenshots/flat_controls.webp" width="220" alt="Flat, controls, light theme"> | <img src="docs/screenshots/flat_dark.webp" width="220" alt="Flat, dark theme"> |
| Neumorphism | <img src="docs/screenshots/neu_light.webp" width="220" alt="Neumorphism, light theme"> | <img src="docs/screenshots/neu_controls.webp" width="220" alt="Neumorphism, controls, light theme"> | <img src="docs/screenshots/neu_dark.webp" width="220" alt="Neumorphism, dark theme"> |
| Claymorphism | <img src="docs/screenshots/clay_light.webp" width="220" alt="Claymorphism, light theme"> | <img src="docs/screenshots/clay_controls.webp" width="220" alt="Claymorphism, controls, light theme"> | <img src="docs/screenshots/clay_dark.webp" width="220" alt="Claymorphism, dark theme"> |
| Skeuomorphism | <img src="docs/screenshots/skeuo_light.webp" width="220" alt="Skeuomorphism, light theme"> | <img src="docs/screenshots/skeuo_controls.webp" width="220" alt="Skeuomorphism, controls, light theme"> | <img src="docs/screenshots/skeuo_dark.webp" width="220" alt="Skeuomorphism, dark theme"> |

## Install

```kotlin
// settings.gradle.kts of the app
includeBuild("../android-style-uikit")

// app/build.gradle.kts: one line per style the app uses
implementation("com.styleuikit:flat-ui")
```

Or publish every module to the local Maven repository and depend on the versioned coordinate:

```bash
./gradlew publishToMavenLocal        # com.styleuikit:<module>:0.1.0
```

## Sample app

`:sample` opens on the style picker (screen 1). Each card opens that style's showcase (screen 2),
built from the same sections: Example, Basic, Input, Data, Layout, Feedback, Theme.

```bash
./gradlew :sample:assembleDebug      # sample/build/outputs/apk/debug/sample-debug.apk
./gradlew :sample:installDebug
```

Build: AGP 9.3.2, Gradle 9.5.0, JDK 21. To change or extend the kit, read [DEVELOPMENT.md](DEVELOPMENT.md).

## Layout

| Folder | What |
|---|---|
| `ui-core/` | Shared engine and base controls |
| `liquid-glass-ui/`, `flat-ui/`, `neumorphic-ui/`, `clay-ui/`, `skeuo-ui/` | The five style SDKs |
| `sample/` | Style picker + one showcase per style |
| `docs/screenshots/` | README images |
| `DEVELOPMENT.md` | Developer guide: build, component rules, adding a component or style, releases |
| `DEVELOPMENT_STATUS.md` | Progress notes |
