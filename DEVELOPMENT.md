# Development guide

How to build, change and release android-style-uikit. The module list and screenshots are in
[README.md](README.md); current progress is in [DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md).

## 1. Requirements

| Tool | Version |
|---|---|
| JDK | 21 |
| Gradle | 9.5.0 (wrapper, do not install separately) |
| Android Gradle Plugin | 9.3.2 (built-in Kotlin) |
| Android SDK | `platforms;android-37.0`, `build-tools;36.0.0` |
| minSdk / compileSdk | 26 / 37 |
| Android Studio | a release that supports AGP 9.3 |

## 2. First build

1. Clone the repository and open the folder in Android Studio (**File → Open**).
2. Set **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK** to 21.
3. Run **Sync Project with Gradle Files**. Android Studio writes `local.properties` with your SDK
   path; never commit that file.
4. Start an emulator or connect a phone, pick the **sample** run configuration and press **Run**.
   The app opens on the style picker.

Command line, the same tasks CI runs:

```bash
./gradlew :ui-core:assembleRelease :liquid-glass-ui:assembleRelease :flat-ui:assembleRelease \
  :neumorphic-ui:assembleRelease :clay-ui:assembleRelease :skeuo-ui:assembleRelease \
  :sample:assembleDebug
./gradlew :ui-core:lintRelease :liquid-glass-ui:lintRelease :flat-ui:lintRelease \
  :neumorphic-ui:lintRelease :clay-ui:lintRelease :skeuo-ui:lintRelease :sample:lintDebug
```

Lint errors fail the build. Reports: `<module>/build/reports/lint-results-*.html`.

## 3. Module rules

- Dependencies point one way: `ui-core` ← style modules ← `sample`. A style module never depends
  on another style module.
- Each style module exposes `ui-core` with `api(project(":ui-core"))`.
- Package `com.styleuikit.<style>`; resource prefix per module: `ui_` (core), `flat_`, `neu_`,
  `clay_`, `skeuo_`. Liquid Glass names its resources `lg_` / `lg*`.
- Colours come from theme attributes with light and dark defaults (`values/` + `values-night/`).
  No brand colour is hard-coded in a component.

## 4. Component rules

Every component MUST meet these. Review a pull request against this list.

| ID | Rule |
|---|---|
| C-1 | Text and icons reach 4.5:1 contrast against what they sit on, in light and dark. |
| C-2 | Touch targets are at least 48dp; a smaller visual sits inside a 48dp view. |
| C-3 | Shadows are drawn inside the view's bounds. Line a face up with text using the module's negative bleed dimen (`neu_bleed_*`, `clay_bleed_*`, `skeuo_bleed`). |
| C-4 | A disabled control stays visible at 0.38 alpha (`Ink.DISABLED`) and ignores touch, keys and accessibility actions. |
| C-5 | `android:enabled="false"` in XML works. Android reads that attribute only for TextView, so a View or ImageView subclass declares `<attr name="android:enabled" />` in its styleable and applies it in `init`. |
| C-6 | No animation runs when `Motion.enabled()` is false (system animations off). |
| C-7 | Nothing redraws while the screen is idle. A looping effect runs a fixed number of cycles and stops (see `ClayFloat`); a ticking view runs only while attached and visible. |
| C-8 | `onDraw` allocates nothing: create paints, paths and shaders once, rebuild them in `onSizeChanged`. |
| C-9 | TalkBack gets a role, a label and the state (checked, selected, disabled, range). |
| C-10 | Overrides of `setEnabled` / `setPadding` guard against the base constructor calling them before the subclass `init` has run (a `ready` flag declared above `init`). |
| C-11 | Setting a background whose drawable has padding (for example `InsetDrawable`) replaces the view's padding; re-apply your own padding after setting it. |
| C-12 | Heavy one-time work (textures, bitmaps) does not run on the main thread during first draw; cache it (see `Skeuo.prewarm`). |

### Idle-redraw check (C-7)

1. Open the screen on a device, wait 5 seconds, then reset the counters:
   `adb shell dumpsys gfxinfo com.styleuikit.sample reset`
2. Do not touch the screen for 20 seconds.
3. Run `adb shell dumpsys gfxinfo com.styleuikit.sample` and read **Total frames rendered**. It MUST
   be 0.

## 5. Add a component to a style

1. Create the class in the style module's package. Extend the matching `ui-core` base where one
   exists (`UiToggle`, `UiSlider`, `UiProgress`, `UiToolbar`, `UiNavBar`, `UiField`).
2. Declare its attributes in the module's `<prefix>_attrs.xml`, every name starting with the
   module prefix.
3. Read colours from the style's theme tokens; add a token to `values/` and `values-night/` if a
   new colour is needed.
4. Check it against rules C-1 to C-12.
5. Show it in the style's showcase screen in `sample/`, in the matching section (Example, Basic,
   Input, Data, Layout, Feedback, Theme).
6. Add it to the module README's component table and update the component count in the root
   README and in `StylesActivity`.
7. Build and lint (section 2), then check the screen in light and dark.

## 6. Add a new style module

1. Copy an existing style module folder (for example `flat-ui`) to `<style>-ui` and delete its
   sources.
2. In `<style>-ui/build.gradle.kts` set `namespace = "com.styleuikit.<style>"`, a new
   `resourcePrefix`, and `artifactId = "<style>-ui"`. Keep `version` reading `sdkVersion`.
3. Add `include(":<style>-ui")` to `settings.gradle.kts` and `implementation(project(":<style>-ui"))`
   to `sample/build.gradle.kts`.
4. Add the module name to `SDK_MODULES` in `.github/workflows/android-ci.yml`.
5. In `sample/`, add `<style>/<Style>ShowcaseActivity` with the seven sections, wired with
   `ScreenKit.wire(...)`, and register it in `AndroidManifest.xml`.
6. Add a `Style(...)` entry in `home/StylesActivity`, with a 720×360 preview image in
   `res/drawable-nodpi/preview_<style>.webp`.
7. Write `<style>-ui/README.md` (theme tokens, attributes, component table, screenshots) and add
   the module to the root README table.

## 7. Screenshots

1. Use a 1080×2424 device in light theme, then dark theme.
2. Take three shots per style: top of the showcase, the controls further down, top in dark.
3. Resize to 360×808 and save as WebP (quality 82) in `docs/screenshots/` as
   `<style>_light.webp`, `<style>_controls.webp`, `<style>_dark.webp`.
4. Reference them from the root README gallery and the module README.

## 8. Versions and releases

- One version for every module: `sdkVersion` in `gradle.properties`. Maven coordinates are
  `com.styleuikit:<module>:<sdkVersion>`.
- CI (`.github/workflows/android-ci.yml`) runs on every push to `main` and every pull request:
  build, lint, then uploads the AARs, the sample APK and the lint reports.

To release:

1. Make sure the latest run on `main` is green.
2. Create and push a tag `vMAJOR.MINOR.PATCH` (for example `v0.2.0`).
3. The release job publishes every module to the repository's GitHub Packages as that version and
   creates a GitHub release with the AARs and the sample APK attached.

To consume a published version from another project:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        maven {
            url = uri("https://maven.pkg.github.com/<owner>/android-style-uikit")
            credentials {
                username = providers.gradleProperty("gpr.user").get()
                password = providers.gradleProperty("gpr.key").get()   // token with read:packages
            }
        }
    }
}

// app/build.gradle.kts
implementation("com.styleuikit:flat-ui:0.2.0")
```

Or build from source with `includeBuild("../android-style-uikit")` and
`implementation("com.styleuikit:flat-ui")`.

## 9. Pull requests

1. Branch from `main`; one topic per branch.
2. Build and lint pass locally (section 2) with 0 lint errors.
3. New or changed components meet rules C-1 to C-12; screenshots are updated if a screen changed.
4. Never commit `local.properties`, keystores, tokens or build output.
5. Update `DEVELOPMENT_STATUS.md` when a piece of work is finished.
