package com.example.englishlearning

/** Language direction selected by the app for Chinese-English translation. */
enum class TranslationDirection {
    CHINESE_TO_ENGLISH,
    ENGLISH_TO_CHINESE
}

/**
 * Detects the source language for the app's Chinese-English translation pair.
 * Any Han character selects Chinese; otherwise English is the default.
 * This intentionally does not claim to detect arbitrary languages.
 */
internal fun detectTranslationDirection(input: String): TranslationDirection =
    if (input.any { it.code in 0x4E00..0x9FFF }) {
        TranslationDirection.CHINESE_TO_ENGLISH
    } else {
        TranslationDirection.ENGLISH_TO_CHINESE
    }
