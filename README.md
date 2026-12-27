# HWT Theme Builder

An HWT theme editor for Huawei EMUI. The app does not edit a theme package bundled inside the APK; at launch it works on a temporary copy of the current HWT package on the device.

> **Work in progress (WIP).** This project is not finished yet; some features have not been verified on a real Huawei device.

## Source package support

1. On launch, the app automatically scans for `.hwt` packages that are accessible on the device.
2. The source package is copied into the app's temporary `cache` directory; the original file on the device is not modified.
3. From the HWT, the app reads `theme.xml` resources, package archives, the icon archive, wallpapers and fonts.

## Source package flow

The discovered file is taken as a working copy in the app's temporary `cache` directory. Packages and theme XML files are scanned from that copy; color, pop-up, app background, icon, control panel and font changes are applied only to the copy. When the app is reopened, the working copy is cleared and the source package is discovered again.

Android does not expose the private directory paths of the active theme to third-party apps through a single public API, so the app scans the shared, accessible `Huawei/Themes` location. No network access is used.

The Apply button writes the `.hwt` file into `Internal storage/Huawei/Themes` without asking for an output location. After writing, the file is made world-readable and, in addition to a `MediaScanner` scan, `MEDIA_SCANNER_SCAN_FOLDER` and `MEDIA_SCANNER_SCAN_FILE` broadcasts are sent so the Themes app refreshes its list without a restart. If the theme still does not appear, close and reopen the Themes app. On the first run on Android 11 and later, the user only has to grant the system's "all files access" permission once; no folder picker is shown. The existing `preview`, wallpapers and unselected components inside the HWT are preserved; when icons are selected, the original `icons` archive is kept and only the selected app icons are replaced. The Icons page lets you adjust the shape (square, rounded, circle, squircle or custom PNG), thin outline/frame, background card and opacity for all icons.

## Build

Open the project in Android Studio and build the `huawei` variant:

| Variant | Package name | Output |
|---|---|---|
| `huaweiDebug` | `com.hwt.temayapici.rebuilt` | `app/build/outputs/apk/huawei/debug/app-huawei-debug.apk` |

The Gradle wrapper (`gradlew`) is included in the repository. JDK 21 and Android SDK 36 are required:

```
./gradlew.bat :app:assembleHuaweiDebug
./gradlew.bat :app:testHuaweiDebugUnitTest
```

> Note: If the project path contains Turkish characters (such as `Yeni klasör`), flavor unit-test tasks fail with `ClassNotFoundException` because of an AGP 9 unit-test worker classpath bug. The build succeeds, but the tests do not run. Workaround: copy the project to an ASCII path and run the tests there (for example `C:\tmp\HwtAscii`). The permanent fix is to move the project into an ASCII folder.

## Architecture

```
app/src/main/java/com/hwt/temayapici/
  MainActivity.kt          # wizard flow + permission/picker orchestration
  editor/
    EditorState.kt         # EditorState + asExportRequest + isRequestValid/invalidColorEntries
    EditorPage.kt          # wizard pages + FontSelection
    ControlCenter.kt       # control center colors/hit targets + helpers
    EditorHelpers.kt       # launcher slots, labels, icon bitmaps, font magic bytes
  ui/
    MetadataPage.kt, FontsPage.kt, ExportPage.kt
    AppColors.kt, Popup.kt, ControlCenterUi.kt
    IconsUi.kt
    common/Common.kt       # WizardNavigationBar, FileChoice, LoadingPane
    common/ColorPicker.kt  # HexColorField, palette, HSVA sliders
  util/
    ThemeKeys.kt           # override key generation + themeFileName + HEX_COLOR
    ThemeConstants.kt      # SYSTEM_UI_COMPONENT, tokens, session directory
    ColorUtils.kt          # Hsva + hex/HSVA conversions
  data/                    # ThemeRepository + HWT reader + ThemeXml
  export/                  # HwtExporter + HuaweiThemesStorage + ImageTransformer
  model/                   # ThemeModels
app/src/test/              # JVM unit tests (ThemeXml, Classifier, Keys, Validation)
```

Pure logic from `MainActivity` has been moved into the `editor/` and `util/` packages; splitting the UI pages into the `ui/` package is still in progress.

## Font notes

* `HwtExporter` writes fonts as `fonts/Roboto-*.ttf + DroidSans*.ttf` (EMUI 10/11 convention).
* `HuaweiThemesStorage.prepareWorkingCopy()` completes missing frameworks from another HWT.
