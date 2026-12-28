package com.example.englishlearning

import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import java.util.Locale
import org.junit.Test

class VoiceRecognitionRecoveryTest {
    @Test
    fun allTranslationSurfacesChooseTtsLocaleFromTranslatedText() {
        assertEquals(Locale.SIMPLIFIED_CHINESE, translationTargetLocale("你好，请问洗手间在哪里？"))
        assertEquals(Locale.US, translationTargetLocale("Where is the nearest restroom?"))
        assertEquals(Locale.US, translationTargetLocale("123 ! ?"))
    }

    @Test
    fun ttsServiceExceptionsBecomeExplicitFailureResults() {
        assertTrue(runTtsSafely(TextToSpeech.ERROR) { TextToSpeech.SUCCESS } == TextToSpeech.SUCCESS)
        assertTrue(runTtsSafely(TextToSpeech.ERROR) { throw IllegalStateException("service unavailable") } == TextToSpeech.ERROR)
    }

    @Test
    fun automaticLanguageSwitchIsRequestedOnlyOnAndroid14OrNewer() {
        assertFalse(shouldEnableAutomaticLanguageSwitch(33, true))
        assertTrue(shouldEnableAutomaticLanguageSwitch(34, true))
        assertTrue(shouldEnableAutomaticLanguageSwitch(35, true))
        assertFalse(shouldEnableAutomaticLanguageSwitch(35, false))
    }

    @Test
    fun voiceStartFailureExplainsMissingRecognizerOrListenerAndAcceptsReadyState() {
        assertTrue(voiceRecognitionStartFailureMessage(false, false)!!.contains("没有可用的语音识别服务"))
        assertTrue(voiceRecognitionStartFailureMessage(true, false)!!.contains("监听器尚未准备好"))
        assertTrue(voiceRecognitionStartFailureMessage(true, true) == null)
    }

    @Test
    fun noMatchAndSpeechTimeoutResumeOnlyDuringContinuousListening() {
        assertTrue(shouldAutoResumeListening(SpeechRecognizer.ERROR_NO_MATCH, true))
        assertTrue(shouldAutoResumeListening(SpeechRecognizer.ERROR_SPEECH_TIMEOUT, true))
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_NO_MATCH, false))
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_SPEECH_TIMEOUT, false))
    }

    @Test
    fun newVoiceRequestIsBlockedWhilePermissionPromptIsPending() {
        assertTrue(canStartVoiceRequest(false, false, false))
        assertFalse(canStartVoiceRequest(false, false, true))
        assertFalse(canStartVoiceRequest(true, false, false))
        assertFalse(canStartVoiceRequest(false, true, false))
    }

    @Test
    fun recognizerBusyDoesNotTriggerAnUnboundedAutomaticRestartLoop() {
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_RECOGNIZER_BUSY, true))
    }

    @Test
    fun permissionAndNetworkErrorsDoNotAutoResume() {
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS, true))
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_NETWORK, true))
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_NETWORK_TIMEOUT, true))
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_AUDIO, true))
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_CLIENT, true))
    }

    @Test
    fun delayedRestartRequiresSameActiveSessionAndLiveRecognizer() {
        assertTrue(shouldRestartVoiceSession(true, true, true))
        assertFalse(shouldRestartVoiceSession(false, true, true))
        assertFalse(shouldRestartVoiceSession(true, false, true))
        assertFalse(shouldRestartVoiceSession(true, true, false))
    }

    @Test
    fun recognitionCompletionGateRejectsDuplicateTerminalCallbacksAndResetsForNextListen() {
        val gate = RecognitionCompletionGate()
        assertTrue(gate.tryComplete())
        assertFalse(gate.tryComplete())
        gate.reset()
        assertTrue(gate.tryComplete())
    }

    @Test
    fun failedRecognitionStartClosesCycleAndRejectsLateTerminalCallback() {
        val gate = RecognitionCompletionGate()
        gate.reset()
        gate.close()
        assertFalse(gate.tryComplete())
        gate.reset()
        assertTrue(gate.tryComplete())
    }

    @Test
    fun completedRecognitionCycleRejectsLateNonterminalCallbacksUntilReset() {
        val gate = RecognitionCompletionGate()
        assertFalse(gate.isCompleted())
        assertTrue(gate.tryComplete())
        assertTrue(gate.isCompleted())
        assertFalse(gate.tryComplete())
        gate.reset()
        assertFalse(gate.isCompleted())
    }

    @Test
    fun staleRecognitionCallbacksAreIgnoredAfterSessionChanges() {
        assertTrue(isCurrentVoiceCallback(7, 7))
        assertFalse(isCurrentVoiceCallback(6, 7))
        assertFalse(isCurrentVoiceCallback(7, 8))
    }

    @Test
    fun permissionResultAfterStopCannotRestartRecognition() {
        val permissionRequestGeneration = 20
        val generationAfterStop = 21
        assertFalse(isCurrentVoiceCallback(permissionRequestGeneration, generationAfterStop))
        assertTrue(isCurrentVoiceCallback(permissionRequestGeneration, permissionRequestGeneration))
    }

    @Test
    fun newerPermissionRequestInvalidatesOlderPermissionResult() {
        val firstPermissionRequest = 31
        val secondPermissionRequest = 32
        assertFalse(isCurrentVoiceCallback(firstPermissionRequest, secondPermissionRequest))
        assertTrue(isCurrentVoiceCallback(secondPermissionRequest, secondPermissionRequest))
        val invalidatedAfterStop = 33
        assertFalse(isCurrentVoiceCallback(secondPermissionRequest, invalidatedAfterStop))
    }

    @Test
    fun stopInvalidatesCurrentRecognitionCycle() {
        val activeListenCycle = 61
        val generationAfterStop = 62
        assertFalse(isRecognitionSessionCurrent(activeListenCycle, generationAfterStop))
    }

    @Test
    fun failedRecognitionStartInvalidatesCallbacksFromThatCycle() {
        val generationBeforeFailedStart = 70
        val generationAfterFailedStart = 71
        assertFalse(isRecognitionSessionCurrent(generationBeforeFailedStart, generationAfterFailedStart))
    }

    @Test
    fun ttsCompletionCallbacksAreIgnoredAfterAnotherUtteranceStarts() {
        assertTrue(isCurrentTtsUtterance("live-1", "live-1"))
        assertFalse(isCurrentTtsUtterance("live-1", "live-2"))
        assertFalse(isCurrentTtsUtterance(null, "live-2"))
    }

    @Test
    fun backgroundStopNoticeAppearsOnlyWhenVoiceWorkWasActive() {
        assertFalse(hadActiveVoiceWork(false, false, false, false))
        assertTrue(hadActiveVoiceWork(true, false, false, false))
        assertTrue(hadActiveVoiceWork(false, true, false, false))
        assertTrue(hadActiveVoiceWork(false, false, true, false))
        assertTrue(hadActiveVoiceWork(false, false, false, true))
        assertTrue(hadActiveVoiceWork(false, false, false, false, isTtsSpeaking = true))
    }

    @Test
    fun lateTtsInitializationFailureDoesNotReplaceVoiceSessionStatus() {
        val idle = "选择语言方向，点击麦克风开始说话。"
        assertTrue(shouldShowTtsInitializationFailure(idle, idle))
        assertFalse(shouldShowTtsInitializationFailure("正在聆听英语…", idle))
        assertFalse(shouldShowTtsInitializationFailure("语音识别完成，正在翻译…", idle))
        assertFalse(shouldShowTtsInitializationFailure("已停止连续聆听。", idle))
    }

    @Test
    fun ttsInitializationRequiresSuccessfulEngineResult() {
        assertTrue(isTtsInitializationSuccessful(TextToSpeech.SUCCESS))
        assertFalse(isTtsInitializationSuccessful(TextToSpeech.ERROR))
    }

    @Test
    fun staleTerminalCallbackFromPreviousListenCycleIsRejectedAfterRestart() {
        val firstListenCycle = 51
        val nextListenCycle = 52
        assertFalse(isRecognitionSessionCurrent(firstListenCycle, nextListenCycle))
        assertTrue(isRecognitionSessionCurrent(nextListenCycle, nextListenCycle))
    }

    @Test
    fun immutableListenerGenerationRejectsCallbacksFromPreviousSessions() {
        val capturedFirstSession = 41
        val currentSessionAfterRestart = 42
        assertFalse(isRecognitionSessionCurrent(capturedFirstSession, currentSessionAfterRestart))
        assertTrue(isRecognitionSessionCurrent(currentSessionAfterRestart, currentSessionAfterRestart))
    }

    @Test
    fun disposedSessionInvalidatesItsPreviouslyCapturedGeneration() {
        val capturedSession = 9
        val generationAfterDispose = 10
        assertFalse(isRecognitionSessionCurrent(capturedSession, generationAfterDispose))
    }

    @Test
    fun pendingVoiceTranslationCannotRepopulateHistoryAfterClear() {
        val historyGenerationAtRequest = 8
        assertTrue(isCurrentConversationHistoryGeneration(historyGenerationAtRequest, historyGenerationAtRequest))
        val historyGenerationAfterClear = 9
        assertFalse(isCurrentConversationHistoryGeneration(historyGenerationAtRequest, historyGenerationAfterClear))
    }

    @Test
    fun staleTranslationCannotReplaceNewerRequestResult() {
        assertTrue(isCurrentTranslationRequest(12, 12))
        assertFalse(isCurrentTranslationRequest(11, 12))
        assertFalse(isCurrentTranslationRequest(12, 13))
    }

    @Test
    fun translationCompletionGateAllowsOnlyOneTerminalCallback() {
        val gate = TranslationCompletionGate()
        assertTrue(gate.tryComplete())
        assertFalse(gate.tryComplete())
        assertFalse(gate.tryComplete())
    }

    @Test
    fun voiceTranslationUsesOfflineFallbackForMissingOrBlankOnlineResult() {
        val offline = "你好" to "离线常用表达"
        assertTrue(resolveVoiceTranslation(null, offline).text == "你好")
        assertTrue(resolveVoiceTranslation("   ", offline).text == "你好")
        assertFalse(resolveVoiceTranslation(null, offline).poweredByGoogle)
    }

    @Test
    fun voiceTranslationPrefersNonBlankOnlineResultAndMarksHistoryEligibility() {
        val online = resolveVoiceTranslation("  Hello  ", "暂未收录这句话" to "离线词库")
        assertTrue(online.text == "Hello")
        assertTrue(online.poweredByGoogle)
        assertTrue(online.usableForHistory)
        val incomplete = resolveVoiceTranslation(null, "暂未收录这句话" to "离线词库")
        assertFalse(incomplete.usableForHistory)
    }

    @Test
    fun ttsPlaybackRequiresReadyEngineAndSupportedLocale() {
        assertTrue(isTtsPlaybackAvailable(true, TextToSpeech.LANG_AVAILABLE))
        assertTrue(isTtsPlaybackAvailable(true, TextToSpeech.LANG_COUNTRY_AVAILABLE))
        assertFalse(isTtsPlaybackAvailable(false, TextToSpeech.LANG_AVAILABLE))
        assertFalse(isTtsPlaybackAvailable(true, TextToSpeech.LANG_MISSING_DATA))
        assertFalse(isTtsPlaybackAvailable(true, TextToSpeech.LANG_NOT_SUPPORTED))
    }

    @Test
    fun ttsLanguageAvailabilityAcceptsAvailableLocalesOnly() {
        assertTrue(isTtsLanguageAvailable(TextToSpeech.LANG_AVAILABLE))
        assertTrue(isTtsLanguageAvailable(TextToSpeech.LANG_COUNTRY_AVAILABLE))
        assertTrue(isTtsLanguageAvailable(TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE))
        assertFalse(isTtsLanguageAvailable(TextToSpeech.LANG_MISSING_DATA))
        assertFalse(isTtsLanguageAvailable(TextToSpeech.LANG_NOT_SUPPORTED))
        assertFalse(isTtsLanguageAvailable(TextToSpeech.ERROR))
    }


    @Test
    fun copyIsDisabledUntilTranslationHasNonBlankCompletedText() {
        assertFalse(canCopyVoiceTranslation("", false))
        assertFalse(canCopyVoiceTranslation("Hello", true))
        assertTrue(canCopyVoiceTranslation("Hello", false))
        assertFalse(canCopyVoiceTranslation("   ", false))
    }

    @Test
    fun replayRequiresReadyTtsCompleteTranslationAndInactiveRecognition() {
        assertTrue(canReplayVoiceTranslation(true, "Hello"))
        assertFalse(canReplayVoiceTranslation(false, "Hello"))
        assertFalse(canReplayVoiceTranslation(true, ""))
        assertFalse(canReplayVoiceTranslation(true, "你好 [untranslated]"))
        assertFalse(canReplayVoiceTranslation(true, "Hello", recognitionActive = true))
        assertTrue(canReplayVoiceTranslation(true, "Hello", recognitionActive = false))
    }
}
