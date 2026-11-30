# Phase 1.1 — Foundation Validation

## Toolchain selected
- JDK: 17
- Android Gradle Plugin: 8.11.1
- Gradle: 8.13
- Kotlin: 2.2.21
- Compose BOM: 2026.09.00
- compileSdk / targetSdk: 36
- LibVLC Android: 3.7.8

## Compatibility rationale
AGP 8.13 requires Gradle 8.13, but Kotlin Gradle Plugin 2.2.21's documented fully-supported AGP range ends at AGP 8.11.1. To avoid a known plugin-version mismatch, this project pins AGP 8.11.1 and uses Gradle 8.13. The official AGP compatibility table lists Gradle 8.13 as the minimum for AGP 8.11.

The Compose BOM is pinned to 2026.09.00 while the project targets API 36. The later 2026.11 line is deferred until a deliberate SDK/AGP upgrade is validated.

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


## CI provisioning issue found and corrected
The first workflow attempts failed before Gradle ran: `android-actions/setup-android@v3` attempted to resolve the deprecated SDK package `tools` and exited with code 1. This was an SDK setup failure, not evidence of an application compilation failure.

The workflow now uses the Android SDK already provisioned on the GitHub-hosted Ubuntu runner and invokes its command-line tools directly to accept licenses and install platform 36, build-tools 36.0.0, and platform-tools. The next workflow run must confirm whether this correction works.


## Second SDK provisioning failure and follow-up
The next CI log showed that `/usr/local/lib/android/sdk/cmdline-tools/16.0/bin/sdkmanager` does not exist on the hosted runner. The previous fixed-path assumption was incorrect. The workflow now discovers `sdkmanager` under the configured SDK root instead of assuming a specific cmdline-tools version/path, prints the selected path, and fails with a diagnostic listing if none is found. Await the next run before claiming the build is unblocked.


## Third CI correction — use supported setup action contract
The SDK discovery attempt failed because the hosted runner did not have a preinstalled `sdkmanager` in the assumed SDK root. The workflow now delegates command-line tools installation and license acceptance to `android-actions/setup-android@v4`, explicitly sets `packages: ''` to avoid the deprecated `tools` package, then installs Android platform 36 and build-tools 36.0.0 through the action-provided `sdkmanager` on PATH. This follows the action's current documented usage. The new CI run must still complete successfully before compilation can be considered validated.


## Fourth CI finding — Maven Central throttling
The latest run successfully completed JDK 17, Gradle 8.13, Android SDK setup, and Android platform/build-tools installation. It then failed during the wrapper-generation Gradle configuration because Maven Central returned HTTP 429 Too Many Requests for Kotlin plugin and related artifacts. Gradle configuration resolution occurs even for the wrapper task.

Workflow improvement: removed the separate wrapper-generation Gradle invocation. CI now runs the installed Gradle 8.13 directly for `:app:assembleDebug` and retries up to three times with a 30-second pause to tolerate transient repository throttling. The next run will determine whether dependency resolution recovers. No APK/build success is claimed yet.
