package com.example.englishlearning

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageDirectionDetectorTest {
    @Test
    fun detectsEnglishText() {
        assertTrue(detectEnglishInputLanguage("How are you?", fallbackEnglish = false))
    }

    @Test
    fun detectsChineseText() {
        assertFalse(detectEnglishInputLanguage("你今天怎么样？", fallbackEnglish = true))
    }

    @Test
    fun mixedTextUsesDominantScript() {
        assertFalse(detectEnglishInputLanguage("你好 hi 世界", fallbackEnglish = true))
        assertTrue(detectEnglishInputLanguage("hello 你好 there", fallbackEnglish = false))
    }

    @Test
    fun punctuationOnlyTextKeepsPreviousDirection() {
        assertTrue(detectEnglishInputLanguage("？！...", fallbackEnglish = true))
        assertFalse(detectEnglishInputLanguage("？！...", fallbackEnglish = false))
    }

    @Test
    fun digitsDoNotDetermineLanguage() {
        assertTrue(detectEnglishInputLanguage("123 456", fallbackEnglish = true))
        assertFalse(detectEnglishInputLanguage("123 456", fallbackEnglish = false))
    }

    @Test
    fun continuousListeningOnlyAutoResumesAfterNoMatchOrSpeechTimeout() {
        assertTrue(shouldAutoResumeListening(android.speech.SpeechRecognizer.ERROR_NO_MATCH, true))
        assertTrue(shouldAutoResumeListening(android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT, true))
        assertFalse(shouldAutoResumeListening(android.speech.SpeechRecognizer.ERROR_RECOGNIZER_BUSY, true))
        assertFalse(shouldAutoResumeListening(android.speech.SpeechRecognizer.ERROR_NETWORK, true))
        assertFalse(shouldAutoResumeListening(android.speech.SpeechRecognizer.ERROR_CLIENT, true))
    }

    @Test
    fun manualListeningNeverAutoResumesAfterRecoverableRecognitionErrors() {
        assertFalse(shouldAutoResumeListening(android.speech.SpeechRecognizer.ERROR_NO_MATCH, false))
        assertFalse(shouldAutoResumeListening(android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT, false))
    }

    @Test
    fun ttsInitializationOnlyAcceptsSuccess() {
        assertTrue(isTtsInitializationSuccessful(android.speech.tts.TextToSpeech.SUCCESS))
        assertFalse(isTtsInitializationSuccessful(android.speech.tts.TextToSpeech.ERROR))
    }

    @Test
    fun ttsSpeakRequestMustBeAccepted() {
        assertTrue(isTtsSpeakAccepted(android.speech.tts.TextToSpeech.SUCCESS))
        assertFalse(isTtsSpeakAccepted(android.speech.tts.TextToSpeech.ERROR))
    }

    @Test
    fun safeTtsCallReturnsSuccessfulResult() {
        assertTrue(runTtsSafely(false) { true })
    }

    @Test
    fun safeTtsCallConvertsServiceExceptionToFallback() {
        assertFalse(runTtsSafely(false) { throw IllegalStateException("TTS unavailable") })
    }

    @Test
    fun staleTtsUtteranceCallbacksAreIgnored() {
        assertTrue(isCurrentTtsUtterance("current", "current"))
        assertFalse(isCurrentTtsUtterance("previous", "current"))
        assertFalse(isCurrentTtsUtterance(null, "current"))
        assertFalse(isCurrentTtsUtterance("previous", null))
    }

    @Test
    fun repeatedTtsRequestsReceiveDistinctUtteranceIds() {
        assertTrue(createTtsUtteranceId("replay", 1) != createTtsUtteranceId("replay", 2))
        assertTrue(createTtsUtteranceId("conversation-3", 4) != createTtsUtteranceId("conversation-3", 5))
    }
}
