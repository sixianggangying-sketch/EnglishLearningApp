# 英语学习 APP（Android）

当前应用版本：**1.3.0**  
包名：`com.example.englishlearning`  
最低系统：Android 8.0（API 26）  
编译目标：Android 15（API 35）

## 技术栈
- Kotlin 2.0.21
- Jetpack Compose / Material 3
- Android Gradle Plugin 8.7.3
- Gradle 8.9
- JDK 17（本地也可使用 JDK 21）

## 当前功能
- 零基础系统学习：17 节课程，包含 A–Z 字母、字母音标、短元音自然拼读和常见字母组合。
- 日常及旅游英语：22 节课程，覆盖问候、自我介绍、数字、问路、机场、酒店、餐厅、购物、交通、求助、电话、天气等。
- 课程小测验、完成记录、学习历史、收藏、不熟悉标记和错题复习。
- 使用 Android 系统 TextToSpeech 朗读英语或翻译结果；实际语音质量与离线能力取决于设备安装的 TTS 引擎及语言数据。
- 文字翻译提供本地常用短语与基础词汇查询。它不是完整的机器翻译引擎，未收录的句子会明确提示。

## 尚未实现 / 尚未验证
- 拍照翻译与 OCR 尚未接入。
- 实时双向语音翻译尚未接入。
- 尚未在华为 Mate 40 真机安装验证。
- 当前提供的是 Debug 构建流程，不代表已经完成正式发布签名。

## 本地构建
需要 JDK 17、Gradle 8.9 和 Android SDK Platform 35 / Build Tools 35.0.0：

```bash
python3 tools/validate_courses.py
gradle --no-daemon assembleDebug
```

APK 输出位置：`app/build/outputs/apk/debug/app-debug.apk`

## 云端构建
仓库包含 `.github/workflows/android-build.yml`。推送到 GitHub 私有仓库后，可在 Actions 页面手动运行 **Android APK Build**，或在 `main` / `master` 分支相关文件变更时自动运行。成功后，工作流会上传 `EnglishLearningApp-debug-apk` 构建产物，保留 30 天。

工作流使用 GitHub 托管的 Ubuntu 运行器、JDK 17、Gradle 8.9 和 Android SDK 35。构建过程不需要在个人电脑安装 Android Studio。

## 课程数据校验

```bash
python3 tools/validate_courses.py
```

校验脚本会检查 JSON 结构、课程数量、课程 ID 唯一性、练习题答案选项以及 A–Z 字母覆盖。


## V1.3.2
Photo translation now supports full-resolution camera capture and gallery selection. ML Kit Latin and Chinese bundled models recognize text locally; the extracted text can be edited and passed to the offline phrase translator. Text translation also supports copying results and clearing the input.


## V1.3.5
The center microphone now opens a two-way push-to-talk screen. It can recognize English and show Chinese, or recognize Chinese and show English, then read the translation aloud when the phone's TTS engine supports it. The screen prefers on-device recognition and requests microphone permission only when first used. Offline translation remains phrase-dictionary based; full-sentence translation requires a later translation engine integration.


## Architecture (1.4.1)

The Android source is separated by responsibility while retaining the existing package for a low-risk migration:

- `MainActivity.kt`: application entry point, navigation host, and shared design tokens.
- `LessonRepository.kt`: immutable lesson models and JSON asset loading.
- `LearningScreens.kt`: course, lesson, review, and profile UI.
- `TranslationEngine.kt`: ML Kit translation setup, model download lifecycle, offline phrase fallback, and bilingual OCR line merging.
- `TranslationScreens.kt`: text, photo, and live voice translation UI.

This is an incremental modularization. The next architectural stage should introduce ViewModels and repository interfaces for persistent learning progress, then add automated unit/UI tests after a real Gradle build environment is available.


## Architecture
See [ARCHITECTURE.md](ARCHITECTURE.md) for the current source organization and rules for future development.

### Engineering baseline (1.4.3)

Translation direction is a tested domain rule shared by translation adapters. Run `python tools/validate_courses.py` and `python tools/validate_project.py` before building. Run `./gradlew test` and `./gradlew assembleDebug` in an Android SDK-enabled environment; static validation is not a substitute for those build and runtime checks.


### 1.4.4 maintenance update
Learning-progress collections now use typed identifiers and synchronized repository updates. Existing local preference keys remain unchanged, preserving upgrade compatibility.

### Architecture update in 1.5.0

Top-level navigation now uses typed sealed routes (`AppRoute`) rather than string page identifiers. Course and lesson destinations carry their parameters explicitly. Existing learning data keys and feature behavior remain compatible.

## Android build

See [BUILDING.md](BUILDING.md) for the reproducible GitHub Actions build and APK delivery steps.
