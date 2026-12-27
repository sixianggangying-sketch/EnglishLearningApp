package com.example.englishlearning

import org.junit.Assert.assertEquals
import org.junit.Test

class TranslationDirectionTest {
    @Test
    fun chineseTextSelectsChineseToEnglish() {
        assertEquals(TranslationDirection.CHINESE_TO_ENGLISH, detectTranslationDirection("你好，where is the hotel?"))
    }

    @Test
    fun englishTextSelectsEnglishToChinese() {
        assertEquals(TranslationDirection.ENGLISH_TO_CHINESE, detectTranslationDirection("Where is the nearest hotel?"))
    }

    @Test
    fun emptyTextUsesEnglishDefault() {
        assertEquals(TranslationDirection.ENGLISH_TO_CHINESE, detectTranslationDirection("  "))
    }

    @Test
    fun punctuationAloneDoesNotSelectChinese() {
        assertEquals(TranslationDirection.ENGLISH_TO_CHINESE, detectTranslationDirection("Hello! 你好?"))
    }

    @Test
    fun simplifiedChineseSelectsChineseToEnglish() {
        assertEquals(TranslationDirection.CHINESE_TO_ENGLISH, detectTranslationDirection("我想预订一个房间"))
    }

    @Test
    fun traditionalChineseSelectsChineseToEnglish() {
        assertEquals(TranslationDirection.CHINESE_TO_ENGLISH, detectTranslationDirection("請問洗手間在哪裡？"))
    }
}
