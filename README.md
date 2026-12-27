# EnglishLearningApp

一款面向英语零基础学习者的 Android 英语学习与翻译应用。当前源码版本：**1.5.0**（versionCode 26）。

## 功能概览

### 系统英语学习
- 零基础入门课程与日常、旅游英语课程。
- 当前课程资源共 **45 节课、142 个学习项目、51 道练习题**。
- 支持课程学习、练习、完成记录、收藏、不熟悉标记与错题复习。

### 翻译工具
- **文字翻译**：中英双向翻译，支持复制结果与清空输入；优先使用设备端 ML Kit 翻译能力，并保留常用短语回退逻辑。
- **拍照翻译**：支持相机拍摄和图库选图，使用 ML Kit 识别中英文文本；识别结果可编辑后再翻译。
- **语音翻译**：支持中译英、英译中双向语音识别，并可通过 Android TextToSpeech 朗读翻译结果。

> 设备端翻译模型、语音识别服务及 TTS 语言数据的可用性，可能受设备、系统版本、网络和已安装语言包影响。功能代码已纳入项目，但仍需在目标设备上进行完整的真机验证。

## 技术栈与构建要求

- Kotlin 2.0.21
- Jetpack Compose / Material 3
- Android Gradle Plugin 8.7.3
- Gradle 8.9
- JDK 17
- compileSdk 35 / minSdk 26
- ML Kit Text Recognition、Translation

## 项目结构

```
app/src/main/
├── assets/courses/       # JSON 课程资源
├── java/com/example/englishlearning/
│   ├── app/              # Activity 与导航
│   ├── data/             # 课程、学习进度与翻译数据层
│   ├── domain/           # 课程模型、翻译方向等领域规则
│   └── feature/          # 首页、课程、学习、复习与翻译界面
└── res/xml/              # 文件共享路径配置
```

## 本地构建

准备 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0，然后在项目根目录运行：

```bash
python3 tools/validate_courses.py
python3 tools/validate_project.py
gradle --no-daemon testDebugUnitTest
gradle --no-daemon assembleDebug
```

Debug APK 输出位置：

```
app/build/outputs/apk/debug/app-debug.apk
```

## GitHub Actions 云端构建

仓库包含 `.github/workflows/android-build.yml`。工作流会执行课程数据校验、项目静态校验、单元测试和 Debug APK 构建，并将 APK 作为名为 `EnglishLearningApp-debug-apk` 的构建产物上传，保留 30 天。

可在 GitHub 仓库的 **Actions** 页面手动触发工作流；代码相关文件推送到主分支后也会按工作流配置自动触发。

## 校验命令

```bash
python3 tools/validate_courses.py
python3 tools/validate_project.py
```

静态校验通过不等于 Android APK 已成功编译，也不替代华为 Mate 40 等目标设备上的安装、权限、拍照、语音和翻译实测。当前版本尚需完成云端构建与真机验收。
