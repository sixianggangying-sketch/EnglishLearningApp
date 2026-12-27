# Android build and APK delivery

## Reproducible cloud build

The project uses GitHub Actions so Android SDK and Gradle do not need to be installed on the developer's phone or local computer.

- JDK: Temurin 17
- Gradle: 8.9
- Android Gradle Plugin: 8.7.3
- Kotlin: 2.0.21
- Android SDK platform: 35
- Android Build Tools: 35.0.0
- Minimum Android version: API 26

### First build

1. Create a **private** GitHub repository named `EnglishLearningApp`.
2. Upload/push the complete project tree to the repository root (the root must contain `settings.gradle.kts`, `build.gradle.kts`, `app/`, `gradle/`, `tools/`, and `.github/`). Do not upload the enclosing ZIP as a single file.
3. Open the repository's **Actions** tab and enable GitHub Actions if prompted.
4. Select **Android APK Build** → **Run workflow**.
5. Wait for the workflow to complete. Download `EnglishLearningApp-debug-apk` from the run's Artifacts section.

The workflow validates course data and project configuration, runs JVM unit tests, builds the debug APK, and publishes the APK plus its SHA-256 checksum as a 30-day artifact.

## Cost and privacy

Keep the repository private. GitHub Free includes a monthly amount of Actions compute usage; private-repository runner usage consumes that allowance and may be billed if it exceeds the included amount. Check **Settings → Billing and licensing → Actions** and set a spending limit of $0 if you want to prevent additional paid usage. Public repositories using standard GitHub-hosted runners have different free-use treatment, but this project is intended to remain private.

## Important limitation

A successful cloud build proves that the project compiles and packages. It does not replace installation and functional testing on the target Huawei Mate 40 device. Camera, microphone, speech recognition, ML Kit model download, and runtime permissions must still be checked on-device.
