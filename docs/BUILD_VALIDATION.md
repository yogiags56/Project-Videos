# Phase 1.1 — Foundation Validation

## Toolchain selected
- JDK: 17
- Android Gradle Plugin: 8.13.0
- Gradle: 8.13
- Kotlin: 2.2.21
- Compose BOM: 2026.09.00
- compileSdk / targetSdk: 36
- LibVLC Android: 3.7.8

## Why Compose BOM 2026.09.00
The newer 2026.11.01 BOM maps to Compose UI 1.13.x and Material3 1.5.0. The Android documentation notes that Compose 1.12.0 requires compileSdk 37 and AGP 9. This project remains on the API 36 / AGP 8.13 toolchain for the initial foundation, so the BOM is pinned to 2026.09.00 pending a deliberate toolchain upgrade.

## Automated validation
GitHub Actions workflow: `.github/workflows/android-build.yml`

The workflow:
1. Installs JDK 17 and Gradle 8.13.
2. Installs Android SDK platform 36 and build-tools 36.0.0.
3. Generates a Gradle wrapper in the runner.
4. Runs `:app:assembleDebug`.
5. Uploads the debug APK if the build succeeds.

## Result
- Workflow committed: pending first run result.
- Dependency resolution: not yet confirmed.
- Kotlin compilation: not yet confirmed.
- Debug APK: not yet generated.
- Device/runtime test: not yet performed.

Do not mark any of these checks as passed until the GitHub Actions run provides evidence.
