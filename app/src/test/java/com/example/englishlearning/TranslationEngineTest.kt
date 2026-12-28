package com.example.englishlearning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationEngineTest {
    @Test
    fun translationCompletionGateAllowsOnlyOneTerminalCallback() {
        val gate = TranslationCompletionGate()
        assertTrue(gate.tryComplete())
        assertFalse(gate.tryComplete())
        assertFalse(gate.tryComplete())
    }

    @Test
    fun onlineTranslationResultTrimsTextAndRejectsBlankOutput() {
        assertEquals("Hello", normalizeOnlineTranslationResult("  Hello  "))
        assertEquals(null, normalizeOnlineTranslationResult(null))
        assertEquals(null, normalizeOnlineTranslationResult("   "))
    }

    @Test
    fun offlineReadinessRequiresBothLanguageDirections() {
        assertFalse(areBothTranslationDirectionsReady(true, false))
        assertFalse(areBothTranslationDirectionsReady(false, true))
        assertFalse(areBothTranslationDirectionsReady(false, false))
        assertTrue(areBothTranslationDirectionsReady(true, true))
    }

    @Test
    fun offlineTranslationNormalizesEnglishCaseWhitespaceAndPunctuation() {
        assertEquals("你好", translateOffline("  HELLO!!! ").first)
        assertEquals("离线常用表达", translateOffline("  HELLO!!! ").second)
    }

    @Test
    fun offlineTranslationMatchesChinesePhrasesAcrossWhitespaceAndPunctuation() {
        assertEquals("Where is the bathroom?", translateOffline("洗手间 在哪里？").first)
        assertEquals("离线常用表达", translateOffline("洗手间 在哪里？").second)
    }

    @Test
    fun offlineTravelDictionarySupportsNearestRestroomAndChargerInBothDirections() {
        assertEquals("最近的洗手间在哪里？", translateOffline("Where is the nearest restroom?").first)
        assertEquals("Where is the nearest restroom?", translateOffline("最近的洗手间在哪里？").first)
        assertEquals("我需要充电器", translateOffline("I need a charger").first)
        assertEquals("I need a charger", translateOffline("我需要充电器").first)
    }

    @Test
    fun unknownChineseDoesNotPretendToBeTranslated() {
        val result = translateOffline("这是一段词库没有收录的句子")
        assertEquals("暂未收录这句话", result.first)
        assertTrue(result.second.contains("常用问候"))
    }

    @Test
    fun partialEnglishFallbackMarksUnknownWordsInsteadOfHidingThem() {
        val result = translateOffline("hello spaceship")
        assertTrue(result.first.contains("你好"))
        assertTrue(result.first.contains("[spaceship]"))
        assertTrue(result.second.contains("逐词参考"))
        assertFalse(isUsableVoiceTranslation(result.first))
    }

    @Test
    fun speechPlaybackAcceptsCompleteTranslationsAndRejectsUntranslatedFallbacks() {
        assertTrue(isUsableVoiceTranslation("你好"))
        assertTrue(isUsableVoiceTranslation("Good morning"))
        assertFalse(isUsableVoiceTranslation("暂未收录这句话"))
        assertFalse(isUsableVoiceTranslation("你好 [spaceship]"))
        assertFalse(isUsableVoiceTranslation("   "))
    }

    @Test
    fun blankInputReturnsActionablePromptWithoutFakeTranslation() {
        val result = translateOffline("   ")
        assertEquals("", result.first)
        assertEquals("请输入要翻译的内容。", result.second)
    }

    @Test
    fun onlineTranslationResolutionTrimsTextAndFallsBackOnlyWhenBlank() {
        val online = resolveVoiceTranslation("  Good morning  ", "早上好" to "离线常用表达")
        assertEquals("Good morning", online.text)
        assertTrue(online.poweredByGoogle)
        assertEquals("Google ML Kit 设备端翻译", online.sourceDescription)
        val fallback = resolveVoiceTranslation("  ", "早上好" to "离线常用表达")
        assertEquals("早上好", fallback.text)
        assertFalse(fallback.poweredByGoogle)
    }
    @Test
    fun invalidatedOcrRequestCannotOverwriteManualTextEdits() {
        val recognitionTracker = TranslationRequestTracker()
        val request = recognitionTracker.begin()
        assertTrue(recognitionTracker.isCurrent(request))
        recognitionTracker.invalidate()
        assertFalse(recognitionTracker.isCurrent(request))
    }

    @Test
    fun ocrFallbackPrefersPrimaryNonBlankText() {
        assertEquals("English", resolveOcrFallback(" English ", "中文"))
        assertEquals("中文", resolveOcrFallback("   ", " 中文 "))
    }

    @Test
    fun ocrFallbackReturnsNullWhenBothRecognizersReturnNoText() {
        assertEquals(null, resolveOcrFallback(null, "   "))
    }

    @Test
    fun startingCameraCaptureInvalidatesPendingPhotoOcrAndTranslation() {
        val recognitionTracker = TranslationRequestTracker()
        val translationTracker = TranslationRequestTracker()
        val pendingOcr = recognitionTracker.begin()
        val pendingTranslation = translationTracker.begin()

        invalidatePhotoTranslationWork(recognitionTracker, translationTracker)

        assertFalse(recognitionTracker.isCurrent(pendingOcr))
        assertFalse(translationTracker.isCurrent(pendingTranslation))
    }

    @Test
    fun requestTrackerRejectsSupersededAndDisposedCallbacks() {
        val tracker = TranslationRequestTracker()
        val first = tracker.begin()
        assertTrue(tracker.isCurrent(first))
        val second = tracker.begin()
        assertFalse(tracker.isCurrent(first))
        assertTrue(tracker.isCurrent(second))
        tracker.invalidate()
        assertFalse(tracker.isCurrent(second))
        val third = tracker.begin()
        tracker.close()
        assertFalse(tracker.isCurrent(third))
        assertFalse(tracker.isActive())
    }

}
