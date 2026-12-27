#!/usr/bin/env python3
"""Static project checks that do not require Android SDK or Gradle."""
from __future__ import annotations
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
errors: list[str] = []

def require(condition: bool, message: str) -> None:
    if not condition:
        errors.append(message)

gradle = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
main_path = ROOT / "app/src/main/java/com/example/englishlearning/app/MainActivity.kt"
main = main_path.read_text(encoding="utf-8")
lesson_repo = (ROOT / "app/src/main/java/com/example/englishlearning/data/lesson/LessonRepository.kt").read_text(encoding="utf-8")
translation_engine = (ROOT / "app/src/main/java/com/example/englishlearning/data/translation/TranslationEngine.kt").read_text(encoding="utf-8")
learning_screens = "\n".join(p.read_text(encoding="utf-8") for p in (ROOT / "app/src/main/java/com/example/englishlearning/feature").rglob("*.kt") if "translation" not in str(p))
translation_screens = "\n".join(p.read_text(encoding="utf-8") for p in (ROOT / "app/src/main/java/com/example/englishlearning/feature/translation").rglob("*.kt"))
progress_repository_path = ROOT / "app/src/main/java/com/example/englishlearning/data/learning/LearningProgressRepository.kt"
progress_repository = progress_repository_path.read_text(encoding="utf-8")
manifest_path = ROOT / "app/src/main/AndroidManifest.xml"
workflow_path = ROOT / ".github/workflows/mobile-source-import.yml"

try:
    manifest = ET.parse(manifest_path).getroot()
except Exception as exc:
    manifest = None
    errors.append(f"AndroidManifest.xml is not valid XML: {exc}")

version = re.search(r'versionName\s*=\s*"([^"]+)"', gradle)
version_code = re.search(r"versionCode\s*=\s*(\d+)", gradle)
require(version is not None and version.group(1) == "1.5.0", "app versionName must be 1.5.0")
require(version_code is not None and int(version_code.group(1)) == 26, "app versionCode must be 26")
require("compileSdk = 35" in gradle, "compileSdk must be 35")
require("minSdk = 26" in gradle, "minSdk must remain compatible with Android 8.0+")
require('com.google.mlkit:text-recognition:16.0.1' in gradle, "Latin OCR dependency missing")
require('com.google.mlkit:text-recognition-chinese:16.0.1' in gradle, "Chinese OCR dependency missing")
require('com.google.mlkit:translate:17.0.3' in gradle, "on-device translation dependency missing")
require("AppRoute.PhotoTranslation" in main, "photo translation route is missing")
require("ActivityResultContracts.GetContent()" in translation_screens, "gallery image picker is missing")
require("ActivityResultContracts.TakePicture()" in translation_screens, "full-resolution camera capture launcher is missing")
require("androidx.core.content.FileProvider" in translation_screens, "secure FileProvider camera output is missing")
require((ROOT / "app/src/main/res/xml/file_paths.xml").is_file(), "FileProvider cache path XML is missing")
require("latinRecognizer.process(image)" in translation_screens and "chineseRecognizer.process(image)" in translation_screens,
        "both Latin and Chinese OCR processing paths must exist")
require("mergeBilingualOcr(latin, chinese)" in translation_screens, "bilingual OCR merge must preserve both recognition passes")
require("val overlaps = intersection.intersect(b)" in translation_engine, "OCR overlap matching must not treat disjoint lines as duplicates")
require('obj.optString("review").ifBlank { obj.optString("notes") }' in lesson_repo,
        "daily course notes must be displayed as lesson review guidance")
require("InputImage.fromFilePath(context, uri)" in translation_screens, "photo OCR should respect image file rotation metadata")
require("translateOnDevice(context, input)" in translation_screens, "text translation must use the on-device translation engine")
require("translateOnDevice(context, recognizedText)" in translation_screens, "photo translation must use the on-device translation engine")
require("translateOnDevice(context, recognized)" in translation_screens, "voice translation must use the on-device translation engine")
require("android.permission.INTERNET" in manifest_path.read_text(encoding="utf-8"), "model download requires internet permission")
require("Powered by Google Translate" in translation_screens, "Google translation attribution must be displayed")
require("ClipboardManager" in translation_screens and "setPrimaryClip" in translation_screens, "copy translation action is missing")
require("AppRoute.VoiceTranslation" in main, "live voice translator route is missing")
require("SpeechRecognizer.createOnDeviceSpeechRecognizer" in translation_screens, "on-device speech recognition path is missing")
require("RecognizerIntent.EXTRA_PREFER_OFFLINE" in translation_screens, "offline speech recognition preference is missing")
require("ActivityResultContracts.RequestPermission()" in translation_screens, "runtime microphone permission request is missing")
require("android.permission.RECORD_AUDIO" in manifest_path.read_text(encoding="utf-8"), "microphone permission declaration is missing")
require("android.intent.action.TTS_SERVICE" in (manifest_path.read_text(encoding="utf-8")),
        "Android 11+ TTS service visibility declaration missing")
require(workflow_path.is_file(), "GitHub Actions build workflow missing")
if workflow_path.is_file():
    workflow_text = workflow_path.read_text(encoding="utf-8")
    require("gradle --no-daemon --stacktrace testDebugUnitTest" in workflow_text, "GitHub Actions unit-test step missing")
    require("gradle --no-daemon --stacktrace assembleDebug" in workflow_text, "GitHub Actions APK build step missing")
    require("actions/upload-artifact@v4" in workflow_text, "GitHub Actions APK artifact upload step missing")
require((ROOT / "app/src/main/java/com/example/englishlearning/feature/home/HomeScreen.kt").is_file(), "home feature screen missing")
require((ROOT / "app/src/main/java/com/example/englishlearning/feature/course/CourseScreen.kt").is_file(), "course feature screen missing")
require((ROOT / "app/src/main/java/com/example/englishlearning/feature/lesson/LessonDetailScreen.kt").is_file(), "lesson detail screen missing")
require((ROOT / "app/src/main/java/com/example/englishlearning/feature/review/ReviewScreens.kt").is_file(), "review feature screen missing")
require((ROOT / "app/src/main/java/com/example/englishlearning/feature/translation/text/TextTranslationScreen.kt").is_file(), "text translation screen missing")
require((ROOT / "app/src/main/java/com/example/englishlearning/feature/translation/photo/PhotoTranslationScreen.kt").is_file(), "photo translation screen missing")
require((ROOT / "app/src/main/java/com/example/englishlearning/feature/translation/voice/VoiceTranslationScreen.kt").is_file(), "voice translation screen missing")
require(progress_repository_path.is_file(), "learning progress repository missing")
require("SharedPreferences" not in learning_screens, "UI screens must not access SharedPreferences directly")
require("progress.recordMistakes" in learning_screens and "progress.replace" in learning_screens, "learning screens must use progress repository")
require("fun markLessonCompleted" in progress_repository and "fun recordMistakes" in progress_repository, "progress repository APIs missing")
require("enum class ProgressCollection" in progress_repository, "learning progress collections must use typed keys")
require("@Synchronized" in progress_repository, "learning progress read-modify-write operations must be synchronized")
require("ProgressCollection.FAVORITES" in learning_screens and "ProgressCollection.UNFAMILIAR" in learning_screens, "learning UI must use typed progress collections")
require((ROOT / "ARCHITECTURE.md").is_file(), "architecture guide missing")
require((ROOT / "app/src/main/java/com/example/englishlearning/domain/translation/TranslationDirection.kt").is_file(), "translation direction domain rule missing")
require((ROOT / "app/src/test/java/com/example/englishlearning/domain/translation/TranslationDirectionTest.kt").is_file(), "translation direction unit tests missing")
require((ROOT / "app/src/main/java/com/example/englishlearning/app/navigation/AppRoute.kt").is_file(), "typed navigation routes missing")
require((ROOT / "app/src/test/java/com/example/englishlearning/app/navigation/AppRouteTest.kt").is_file(), "navigation route unit tests missing")
require("sealed interface AppRoute" in (ROOT / "app/src/main/java/com/example/englishlearning/app/navigation/AppRoute.kt").read_text(encoding="utf-8"), "navigation must use sealed typed routes")
require("mutableStateOf<AppRoute>(AppRoute.Home)" in main, "app navigation must use typed route state")
require('mutableStateOf("home")' not in main, "legacy string-based page navigation must not return")
require("beginner.any { it.id == lesson.id }" in main, "review navigation must resolve course membership from lesson data")
require("detectTranslationDirection(input)" in translation_engine, "translation engine must use the tested language direction rule")
require('testImplementation("junit:junit:4.13.2")' in gradle, "JUnit dependency missing")
require(not (ROOT / "app/src/main/java/com/example/englishlearning/LearningScreens.kt").exists(), "legacy monolithic learning screen file remains")
require(not (ROOT / "app/src/main/java/com/example/englishlearning/TranslationScreens.kt").exists(), "legacy monolithic translation screen file remains")
require(len(main.splitlines()) < 180, "MainActivity should remain a small application entry and navigation host")
require(not (ROOT / "local.properties").exists(), "local.properties must not be packaged")
require(not any(p.suffix in {".jks", ".keystore"} for p in ROOT.rglob("*") if p.is_file()),
        "signing keystore must not be included in source archive")

if errors:
    print("PROJECT VALIDATION FAILED")
    for error in errors:
        print(" - " + error)
    sys.exit(1)

print("PROJECT VALIDATION PASSED")
print(f"Version: {version.group(1)} (code {version_code.group(1)})")
print("Photo, bilingual OCR, ML Kit on-device translation, bidirectional speech recognition, permissions, clipboard and TTS checks passed.")
