# android-style-uikit - Development Status

**Project**: five Android UI style SDKs (Liquid Glass, Flat, Neumorphism, Claymorphism,
Skeuomorphism) on a shared `ui-core`, plus a two-screen sample app. XML Views, no Compose.
**Packages**: `com.styleuikit.*`; Maven group `com.styleuikit`; one version for every module
(`sdkVersion` in `gradle.properties`, currently 0.1.0).
**Git**: branch `main`; first commit `952007e` (all code), then the developer guide. Remote `origin` is set; the first push to GitHub is still pending.
**Updated**: 2026-12-23 (checkpoint)

## State: all five styles done

| Module | Package | Components | Notes |
|---|---|---|---|
| `ui-core` | `com.styleuikit.core` | base | Ink, Motion, Feedback, PressFeel, SoftShadow, SoftSurfaceDrawable, Ui* base controls, 37 icons |
| `liquid-glass-ui` | `com.styleuikit.liquidglass` | 41 | Blur below API 31 falls back to `GlassFallback` |
| `flat-ui` | `com.styleuikit.flat` | 18 | Colour + ripple for state, no shadows |
| `neumorphic-ui` | `com.styleuikit.neumorphic` | 15 | One surface colour, two shadows, raised / inset / convex / combined |
| `clay-ui` | `com.styleuikit.clay` | 17 | Pastel puffy shapes, squash press, `clayFloat` bobs twice then rests |
| `skeuo-ui` | `com.styleuikit.skeuo` | 15 | Leather, paper, wood, metal, glass, plastic; textures made in code, built off the main thread (`Skeuo.prewarm`) |
| `sample` | `com.styleuikit.sample` | - | Screen 1 style picker, screen 2 per-style showcase (Example, Basic, Input, Data, Layout, Feedback, Theme) |

## Rules every style follows

- Shadows stay inside the view; each style has a negative `*_bleed` dimen to line faces up with text.
- Text 4.5:1 or more in light and dark; touch targets 48dp or more; TalkBack roles and labels.
- Disabled controls stay visible at 0.38 alpha. `android:enabled="false"` in XML works on every
  control (plain Views read it themselves; Android only reads it for TextView).
- Nothing animates with system animations off. Nothing redraws while idle (Skeuo clock second hand
  is optional: `app:skeuoShowSeconds`).
- No brand colour baked in: every colour comes from theme attributes.

## Last checks (Pixel emulator, Android 17)

- Build: exit 0. Lint 0 errors (warnings: sample 50, ui-core 46, liquid-glass-ui 37, flat 4,
  neumorphic 1, clay 5, skeuo 12).
- Light and dark screenshots of every screen: `docs/screenshots/` (shown in the READMEs).
- CPU on the emulator (software GPU, so press/scroll numbers are high on the render thread; main
  thread stays under 3 %):

  | Style | Idle | Press | Scroll |
  |---|---|---|---|
  | Flat | 0 % | 51 % | 52 % |
  | Neumorphism | 0 % | 17 % | 55 % |
  | Clay | 0.1 % | 49 % | 55 % |
  | Skeuomorphism | 0 % | 69 % | 58 % |

- Interactions checked by hand on the emulator: keypad, knob drag, dialogs, snackbars with Undo,
  bottom navigation following the sections, theme switch.

## CI/CD

`.github/workflows/android-ci.yml`:
- Push to `main` / pull request: build the six SDK AARs (release) and the sample (debug), lint all
  of them (errors fail the run), upload AARs, APK and lint reports.
- Tag `vX.Y.Z`: publish every SDK to GitHub Packages as `com.styleuikit:<module>:X.Y.Z` and create
  a GitHub release with the AARs and the sample APK.
- Checked locally by running the same commands: build, lint, publish tasks present only on
  Actions, versioned publish (9.9.9) to a scratch Maven folder, release-file step. Not yet run on
  GitHub yet (first push pending).

## Current work (checkpoint 2026-12-23)

- Objective: publish the repository on GitHub with working CI/CD and a developer guide.
- Done: package rename to `com.styleuikit`, neutral docs, CI/CD workflow, fresh repository with
  one clean commit, `DEVELOPMENT.md` (build, component rules C-1..C-12, how to add a component or
  a style, screenshots, releases, pull requests).
- Files changed in this step: `DEVELOPMENT.md` (new), `README.md` (link), `DEVELOPMENT_STATUS.md`.
- Blocker: the push needs the owner's GitHub login (repository must exist under the exact name and
  the login needs `repo` + `workflow` scopes).

### Next steps, in order

1. Push `main` to GitHub; confirm the **Android CI/CD** run on the Actions tab is green.
2. If CI fails, fix from the failing step's log, push again.
3. Tag `v0.1.0` and push the tag to test the release job (GitHub Packages + release assets).
4. Review the 50 sample lint warnings; add unit tests for `ui-core` maths (`Ink` contrast).

## Known limits / next

- First open of the Skeuomorphism screen takes 2-3 s on the emulator (software GPU); not measured
  on a real phone.
- No unit tests yet.
- Sample lint warnings (50) to review.
- Push to GitHub and tag a first release to exercise the CD job.
