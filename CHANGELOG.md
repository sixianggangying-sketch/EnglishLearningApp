# Changelog

## 1.4.1 — Architecture maintenance
- Split course domain models and asset parsing into `LessonRepository.kt`.
- Split offline phrase translation, ML Kit translation lifecycle, and bilingual OCR merging into `TranslationEngine.kt`.
- Split learning/course UI into `LearningScreens.kt`.
- Split text, photo, and live voice translation UI into `TranslationScreens.kt`.
- Reduced `MainActivity.kt` to application startup, navigation, and shared app theme tokens.
- Added explicit error logging when course assets cannot be loaded.
- Kept existing course content and user-facing feature behavior unchanged.
- Extended static project validation to enforce the new module boundaries.

# 更新日志

## V1.3.5
- 零基础系统学习由 13 节扩充到 17 节：新增长元音常见组合、不发音 e、音节与单词重音、be 动词基础句型。
- 日常及旅游英语由 18 节扩充到 22 节：新增机场行李与航班问题、酒店房间问题、食物过敏与饮食要求、紧急情况与使领馆联系。
- 新增课程均包含学习内容、示例或情景对话、练习题及复习提示。
- 更新课程校验和项目版本校验。

## 1.3.4
- Replaced the live conversation placeholder with a two-way push-to-talk speech translation screen.
- Added English-to-Chinese and Chinese-to-English recognition modes using Android SpeechRecognizer.
- Prefer Android on-device speech recognition when the device exposes it; request offline recognition where supported.
- Added runtime microphone permission flow and recognition error messages.
- Automatically speak translated output when the system TTS engine supports the target language.
- Expanded the offline travel phrase dictionary with emergency, hotel, transport, food and navigation expressions.
- Added speech-recognition service visibility declaration and project validation checks.

## 1.3.2
- Implemented a working photo translation flow: take a photo or select an image from the gallery.
- Added on-device OCR using bundled ML Kit Latin and Chinese text recognition models.
- Extracted text is editable before translation; recognized text can be passed into the offline phrase dictionary.
- Added Android 11+ package visibility declaration for the system Text-to-Speech service.
- Kept image processing local to the device; no automatic image upload.
- Added ML Kit text recognition dependencies (Latin and Chinese).
- Cloud build metadata aligned to Gradle 8.9 / Android Gradle Plugin 8.7.3.

# 更新记录

## 0.1.0 — 项目初始化
- 创建 Kotlin / Jetpack Compose Android 项目
- 设置 Android 8.0（API 26）最低版本
- 建立白底、黑字、淡蓝点缀的首页骨架
- 建立两条课程路线的初始目录
- 建立翻译与个人页面占位

## 0.2.0 — 首批课程内容
- 新增零基础字母课程 A–D、E–H 的课程数据
- 新增日常问候、礼貌表达课程数据
- 加入中文解释、使用场景、回答示例和小测验
- 课程数据放入 assets/courses，便于后续扩充和离线使用

## V0.3.0 - 2026-12-26
- 课程列表改为直接读取本地 JSON 课程数据，不再使用首页写死的演示标题。
- 新增课程详情页，展示课程目标、学习卡片、中文读音提示、例句和小测验。
- 新增选择题提交与反馈；答题全部正确时记录完成状态。
- 学习完成记录保存在 Android 本地 SharedPreferences，首页和课程列表显示完成数量/状态。
- 翻译、相机和实时语音页面仍为功能占位，尚未接入真实能力。
- 尚未在 Android SDK 环境编译或真机验证。
- 兼容日常英语课程的 dialogues 数据结构，将问候表达、中文释义、使用场景及可选回答显示在课程详情页。

## V0.4.0 - 2026-12-26
- 课程详情页接入 Android 系统 TextToSpeech，提供英语朗读按钮，优先使用设备本地安装的英语语音引擎。
- 增加语音引擎初始化状态提示；若设备缺少英语语音数据，会明确提示而不是假装播放成功。
- 更新 Android 应用版本号为 0.4.0（versionCode 4）。
- 朗读能力尚未在华为 Mate 40 真机验证；实际离线可用性取决于手机安装的 TTS 引擎及英语语音数据。

## V0.5.0 - 2026-12-26
- 课程详情中的每条学习内容增加收藏/取消收藏和不熟悉/取消标记。
- 收藏与不熟悉标记按课程条目独立保存到本机 SharedPreferences，重启后保留。
- 我的页面显示已完成课程、收藏条目和不熟悉条目数量。
- 暂未实现独立复习列表与录音跟读评分；本版本不请求麦克风权限。

## V0.6.0 - 2026-12-26
- 扩充零基础路线：覆盖 A-Z 全部大小写字母，按组分为七节入门课。
- 扩充日常及旅游路线：共十节课，新增自我介绍、数字与基本信息、问路、机场、酒店、餐厅、购物、交通打车等场景。
- 每节新增内容均配套基础选择题；修正测验判分时按题目索引核对答案，避免重复题目对象造成索引误判。
- 已对两份课程 JSON 执行结构解析、课程 ID 唯一性和正确答案选项检查。

## V0.7.0 - 2026-12-26
- 为 A-Z 全部 26 个英文字母加入美式英语字母名称 IPA 音标。
- 课程详情页将音标、中文发音辅助和发音说明分层显示，避免把中文谐音误当成准确发音。
- 保留系统 TTS 朗读按钮；音标数据通过本地课程 JSON 提供，不依赖联网。
- 已校验 26 个字母条目均包含音标。

## V0.8.0 - 2026-12-26
- 零基础路线新增三节自然拼读入门课，涵盖短元音 a、e、i、o、u 的常见单词示例、IPA、例句和练习。
- 日常及旅游路线新增身体不适求助、银行付款、租房、工作场合、时间日期预约五个场景。
- 两条路线目前分别为 10 节和 15 节；所有课程 JSON 均通过解析、课程 ID 唯一性及练习答案选项检查。
- 仍需补充系统化音素课程、录音跟读评分、真实翻译服务及完整设备测试。

## V0.9.0 - 2026-12-26
- 零基础路线新增 sh/ch、th、st/pl/bl 等常见字母组合与辅音连缀课程。
- 日常及旅游路线新增电话沟通、公共交通、天气与日常聊天场景。
- 小测验答错后增加重新练习入口；修正答案核对逻辑，按题目位置判断，避免重复答案对象造成误判。
- 两套课程再次通过 JSON 解析、课程 ID 唯一性和答案选项检查。

## V1.0.0 - 2026-12-26
- 新增“我的学习”页面，展示已完成课程、收藏数量和不熟悉内容数量。
- 新增复习清单页面，可分别浏览收藏与不熟悉的课程条目，并点击返回对应课程。
- 复习清单直接读取本机持久化数据，不要求登录或联网。

## V1.1.0 - 2026-12-26
- 新增本机学习历史记录，完成课程后写入已学习课程集合。
- 新增错题记录：提交测验时记录答错题目，重新答对后从错题集合移除。
- 我的学习页增加学习过课程数和待复习错题数。
- 复习中心新增错题和学习历史分类，可直接返回对应课程。

## 1.3.0
- Replaced the text-translation placeholder with a working offline Chinese/English phrase and basic-word lookup.
- Added automatic input-language detection for Chinese vs English.
- Added system TTS playback for translated output.
- The translator explicitly labels unsupported full sentences rather than presenting unreliable word-order output as a correct translation.
- Translation is local and does not upload the entered text.
- Camera translation and live two-way speech translation remain unavailable in this build.

## 1.3.1 — 云端构建准备
- 新增 GitHub Actions Android APK 构建工作流，目标为 GitHub 托管 Ubuntu 运行器。
- 工作流配置 JDK 17、Gradle 8.9，并安装/验证 Android SDK Platform 35 与 Build Tools 35.0.0。
- 构建成功后自动上传 Debug APK 和 SHA-256 校验文件，便于下载和核验。
- 新增独立课程数据校验脚本，检查两套课程数量、全局唯一 ID、题目答案有效性和 A–Z 覆盖。
- 更新 README，明确已实现功能、尚未实现功能和构建方式。
- 本次为构建基础设施更新，应用本身 versionName 仍为 1.3.0；尚未实际运行云端工作流，因此不能宣称 APK 已成功编译。
- 额外优化：应用根容器遵循系统安全显示区域，减少 Android 15 / 全面屏设备上内容被状态栏、导航栏或挖孔区域遮挡的风险。


## 1.4.2 — Architecture organization
- Split learning UI into home, course, lesson, and review feature files.
- Split translation UI into text, photo, and voice feature files.
- Moved the Android activity declaration out of the course data repository.
- Added ARCHITECTURE.md documenting responsibility boundaries and future change rules.
- Kept the existing application package and single Gradle module to reduce migration risk.

- Added immutable lesson models under the domain layer.
- Centralized learning-progress persistence behind `LearningProgressRepository`, preserving existing preference keys and values.
- Updated project validation to enforce feature boundaries and repository-based learning persistence.

## [1.4.3] - 2026-12-27

### Engineering quality
- Extracted Chinese/English translation-direction selection into a pure domain rule.
- Updated the ML Kit translation adapter to consume the shared domain rule instead of duplicating language detection.
- Added JVM unit tests for Chinese, English, mixed-language, and empty-input behavior.
- Added JUnit dependency and extended static project validation to protect the new rule and tests.
- Kept the existing single-module, layered architecture; no broad restructuring or feature removal.

### Validation limitations
- Static course and project checks can run without Android SDK and are expected to pass.
- Gradle/JUnit execution and APK compilation still require a configured Android build environment.


## 1.4.4
- Replaced raw learning-progress preference key strings at call sites with the typed `ProgressCollection` enum.
- Synchronized repository read-modify-write operations to prevent conflicting updates within the repository instance.
- Committed lesson completion and history updates together in one SharedPreferences edit.
- Preserved all existing preference keys for upgrade compatibility; no user progress migration is required.
- Updated architecture validation to enforce typed progress access and synchronization.

## [1.5.0] - Typed navigation and regression coverage

- Replaced string-based top-level page routing with a sealed `AppRoute` model and typed `CourseKind` values.
- Lesson destinations now carry a stable lesson ID and explicit return course, avoiding hidden dependence on mutable string state.
- Kept the existing single-activity Compose architecture and local data persistence unchanged.
- Added JVM tests for course route resolution, lesson return metadata, and additional Chinese/English direction cases.
- This release is an architecture and reliability milestone; it does not claim a successful Android APK build because the current environment lacks Android SDK/Gradle tooling.
