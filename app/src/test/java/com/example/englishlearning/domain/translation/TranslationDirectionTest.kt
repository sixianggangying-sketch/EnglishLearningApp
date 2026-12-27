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
        assertEquals(TranslationDirection.ENGLISH_TO_CHINESE, detectTranslationDirection("Hello! ?"))
    }

    @Test
    fun simplifiedChineseSelectsChineseToEnglish() {
        assertEquals(TranslationDirection.CHINESE_TO_ENGLISH, detectTranslationDirection("我想预订一个房间"))
    }

    @Test
    fun traditionalChineseSelectsChineseToEnglish() {
        assertEquals(TranslationDirection.CHINESE_TO_ENGLISH, detectTranslationDirection("請問洗手間在哪裡？"))
    }
    @Test
    fun offlinePhraseTranslationHandlesBothDirections() {
        assertEquals("你好", translateOffline("  Hello! ").first)
        assertEquals("Good morning", translateOffline("早上好！").first)
    }

    @Test
    fun offlineTranslationDoesNotPretendUnknownChineseIsTranslated() {
        val result = translateOffline("这是一句词库没有收录的话")
        assertEquals("暂未收录这句话", result.first)
        assertEquals("当前离线词库主要覆盖常用问候、旅游和生活短语。", result.second)
    }

    @Test
    fun offlineTranslationExplainsPartialEnglishWordFallback() {
        val result = translateOffline("hello unknownword")
        assertEquals("你好 [unknownword]", result.first)
        assertEquals("离线逐词参考（方括号内为词库未收录内容，语序和语法可能不准确）", result.second)
    }

    @Test
    fun incompleteOfflineWordFallbackIsNotSavedAsVoiceConversationTranslation() {
        assertEquals(false, isUsableVoiceTranslation("你好 [unknownword]"))
    }

    @Test
    fun completeOfflineTranslationCanBeSavedAsVoiceConversationTranslation() {
        assertEquals(true, isUsableVoiceTranslation("你好"))
        assertEquals(true, isUsableVoiceTranslation("Where is the hotel?"))
    }

    @Test
    fun emptyAndUnknownTranslationsCannotBeSavedAsVoiceConversationTurns() {
        assertEquals(false, isUsableVoiceTranslation(""))
        assertEquals(false, isUsableVoiceTranslation("暂未收录这句话"))
        assertEquals(false, isUsableVoiceTranslation("未收录"))
    }

}
