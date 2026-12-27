# Architecture guide

The app intentionally remains a **single Android Gradle module**. Its current feature set does not justify the build, dependency, and maintenance overhead of multiple Gradle modules. Source files are grouped by responsibility while keeping the existing Kotlin package stable to reduce migration risk.

```text
com.example.englishlearning/
├── app/                         # Android entry point and navigation host
│   └── navigation/              # Typed sealed application routes
├── domain/lesson/               # Immutable course-domain models
├── data/lesson/                 # Bundled course asset repository
├── data/learning/               # Local learning-progress persistence boundary
├── data/translation/            # ML Kit translation and bilingual OCR services
└── feature/
    ├── home/                    # Home screen
    ├── course/                  # Course list screen
    ├── lesson/                  # Lesson details, practice and TTS UI
    ├── review/                  # Review and profile screens
    └── translation/             # Text, photo and voice translation screens
```

## Current responsibility boundaries

- `app/MainActivity.kt` owns Android startup and top-level navigation only. `app/navigation/AppRoute.kt` defines exhaustive typed destinations and course parameters; free-form page-name strings are not used for top-level navigation.
- `domain/lesson/LessonModels.kt` contains immutable lesson and practice models.
- `data/lesson/LessonRepository.kt` parses bundled course assets.
- `data/learning/LearningProgressRepository.kt` is the only learning UI persistence boundary for completed lessons, history, favorites, unfamiliar items, and mistakes. Existing preference keys are preserved for compatibility. Callers use the typed `ProgressCollection` enum rather than raw string keys; repository read-modify-write operations are synchronized and completion updates are committed together.
- `data/translation/TranslationEngine.kt` owns ML Kit translator setup, model preparation, phrase fallback, and bilingual OCR merging.
- `feature/**` files render screens and emit actions; learning screens do not access SharedPreferences directly.

## Rules for future changes

1. Composables render state and emit user actions; do not put persistence, parsing, or ML engine orchestration into screen files.
2. Keep Android/ML Kit integration behind data/service APIs.
3. Keep course and translation data out of navigation code.
4. Add tests for new business rules and regression checks for existing behavior.
5. Introduce ViewModels and observable state incrementally when a feature's state or lifecycle complexity warrants them; do not add abstraction layers with no current use case.
6. Keep the single app module until there is a concrete build, ownership, or reuse reason to split Gradle modules.
7. Preserve existing local preference keys unless a migration is explicitly implemented and tested.
8. Keep files cohesive; split a feature when it grows into multiple responsibilities, not merely to chase a line-count target.
9. Before changing a shared service or data model, identify its callers and add regression coverage for the affected behavior.
10. Use typed identifiers for persisted collections; avoid repeating raw preference-key strings in UI code.

## Translation direction rule

The Chinese/English source-language decision is a pure domain rule in `domain/translation/TranslationDirection.kt`. Translation adapters consume this decision rather than reimplementing character detection. Its behavior is covered by JVM unit tests under `app/src/test`.

## Test strategy

- Keep language-selection and other deterministic business rules as pure Kotlin functions and cover them with JVM unit tests.
- Keep Android framework, ML Kit, camera, speech-recognition, and TTS integration behind data/service boundaries; validate those with instrumented or device tests when an Android SDK/device is available.
- Run `tools/validate_courses.py` and `tools/validate_project.py` as fast pre-build checks. These checks do not replace Gradle compilation or Android runtime testing.

## Typed navigation (V1.5.0)

Top-level destinations are represented by the sealed `AppRoute` hierarchy in `app/navigation/AppRoute.kt`, rather than free-form strings. Course and lesson routes carry their required parameters (`CourseKind`, lesson ID, and return course) in the type itself. This makes destination handling exhaustive and reduces spelling errors and invalid route combinations. Navigation remains local to the single activity; a navigation framework is not introduced until back-stack/deep-link requirements justify it.
