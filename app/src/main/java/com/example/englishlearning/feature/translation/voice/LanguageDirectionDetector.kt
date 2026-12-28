package com.example.englishlearning

import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

internal fun detectEnglishInputLanguage(text: String, fallbackEnglish: Boolean): Boolean {
    var hanCount = 0
    var latinCount = 0
    text.codePoints().forEach { codePoint ->
        when (Character.UnicodeScript.of(codePoint)) {
            Character.UnicodeScript.HAN -> hanCount++
            Character.UnicodeScript.LATIN -> if (Character.isLetter(codePoint)) latinCount++
            else -> Unit
        }
    }
    return when {
        hanCount == 0 && latinCount > 0 -> true
        latinCount == 0 && hanCount > 0 -> false
        hanCount > latinCount -> false
        latinCount > hanCount -> true
        else -> fallbackEnglish
    }
}

/** Starting another voice request is unsafe while recognition, translation or permission UI is active. */
internal fun canStartVoiceRequest(
    isListening: Boolean,
    isTranslating: Boolean,
    isPermissionPending: Boolean
): Boolean = !isListening && !isTranslating && !isPermissionPending

/** Only normal no-speech outcomes should automatically restart continuous listening. */
internal fun shouldAutoResumeListening(error: Int, continuousListening: Boolean): Boolean {
    if (!continuousListening) return false
    // ERROR_RECOGNIZER_BUSY can persist while another client owns the service; retrying it
    // indefinitely creates a restart loop. Let the user retry once the service is available.
    return error == SpeechRecognizer.ERROR_NO_MATCH ||
        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
}

/** Accept one terminal result/error per active SpeechRecognizer listen cycle. */
internal class RecognitionCompletionGate {
    private val completed = java.util.concurrent.atomic.AtomicBoolean(false)

    fun tryComplete(): Boolean = completed.compareAndSet(false, true)
    fun isCompleted(): Boolean = completed.get()
    fun reset() { completed.set(false) }
    /** Close a cycle when startListening throws, rejecting any late callback from that failed attempt. */
    fun close() { completed.set(true) }
}

/** Ignore recognition callbacks delivered after Stop, a new session, or screen disposal. */
internal fun isCurrentVoiceCallback(callbackGeneration: Int, sessionGeneration: Int): Boolean =
    callbackGeneration == sessionGeneration

/** A delayed restart is valid only for the same active voice session. */
internal fun shouldRestartVoiceSession(
    continuousListening: Boolean,
    generationMatches: Boolean,
    recognizerAvailable: Boolean
): Boolean = continuousListening && generationMatches && recognizerAvailable

/** True only when Android reports that the TTS engine initialized successfully. */
internal fun isTtsInitializationSuccessful(result: Int): Boolean =
    result == TextToSpeech.SUCCESS

/** A late TTS initialization failure must not overwrite a newer voice-session status. */
internal fun shouldShowTtsInitializationFailure(currentStatus: String, idleStatus: String): Boolean =
    currentStatus == idleStatus

/** Report a background stop only when it actually interrupted an active voice operation. */
internal fun hadActiveVoiceWork(
    isListening: Boolean,
    isTranslating: Boolean,
    continuousListening: Boolean,
    isPermissionPending: Boolean,
    isTtsSpeaking: Boolean = false
): Boolean = isListening || isTranslating || continuousListening || isPermissionPending || isTtsSpeaking

/** Android TTS language availability values are non-negative when usable. */
internal fun isTtsLanguageAvailable(result: Int): Boolean = result >= TextToSpeech.LANG_AVAILABLE

/** Playback is allowed only after engine initialization and locale availability both succeed. */
internal fun isTtsPlaybackAvailable(engineReady: Boolean, languageResult: Int): Boolean =
    engineReady && isTtsLanguageAvailable(languageResult)

/** A listener wrapper that permanently binds callbacks to the generation that installed it. */
internal fun isRecognitionSessionCurrent(capturedGeneration: Int, currentGeneration: Int): Boolean =
    capturedGeneration == currentGeneration

internal class GenerationGuardedRecognitionListener(
    private val capturedGeneration: Int,
    private val currentGeneration: () -> Int,
    private val delegate: RecognitionListener
) : RecognitionListener {
    private inline fun dispatch(action: () -> Unit) {
        if (isRecognitionSessionCurrent(capturedGeneration, currentGeneration())) action()
    }

    override fun onReadyForSpeech(params: Bundle?) = dispatch { delegate.onReadyForSpeech(params) }
    override fun onBeginningOfSpeech() = dispatch { delegate.onBeginningOfSpeech() }
    override fun onRmsChanged(rmsdB: Float) = dispatch { delegate.onRmsChanged(rmsdB) }
    override fun onBufferReceived(buffer: ByteArray?) = dispatch { delegate.onBufferReceived(buffer) }
    override fun onEndOfSpeech() = dispatch { delegate.onEndOfSpeech() }
    override fun onError(error: Int) = dispatch { delegate.onError(error) }
    override fun onResults(results: Bundle?) = dispatch { delegate.onResults(results) }
    override fun onPartialResults(partialResults: Bundle?) = dispatch { delegate.onPartialResults(partialResults) }
    override fun onEvent(eventType: Int, params: Bundle?) = dispatch { delegate.onEvent(eventType, params) }
}

/** Translation results may update the UI only while their request remains the latest one. */
internal fun isCurrentTranslationRequest(callbackRequest: Int, activeRequest: Int): Boolean =
    callbackRequest == activeRequest

/** A cleared conversation history must not be repopulated by an older pending translation. */
internal fun isCurrentConversationHistoryGeneration(callbackGeneration: Int, activeGeneration: Int): Boolean =
    callbackGeneration == activeGeneration

/** TextToSpeech.speak returns SUCCESS when the request is accepted by the engine. */
internal fun isTtsSpeakAccepted(result: Int): Boolean = result == TextToSpeech.SUCCESS

/** Ignore completion/error callbacks belonging to a superseded TTS utterance. */
internal fun isCurrentTtsUtterance(callbackUtteranceId: String?, activeUtteranceId: String?): Boolean =
    callbackUtteranceId != null && callbackUtteranceId == activeUtteranceId

/** Generate a distinct ID for each TTS request, even repeated playback of the same row. */
internal fun createTtsUtteranceId(prefix: String, sequence: Int): String = "$prefix-$sequence"


/** Copy is available only after a non-blank translation has finished. */
internal fun canCopyVoiceTranslation(translatedText: String, isTranslating: Boolean): Boolean =
    !isTranslating && translatedText.isNotBlank()

/** Replay is available only for a complete translation and an initialized TTS engine. */
internal fun canReplayVoiceTranslation(
    ttsReady: Boolean,
    translatedText: String,
    recognitionActive: Boolean = false
): Boolean = !recognitionActive && ttsReady && isUsableVoiceTranslation(translatedText)

/** Explain why a voice session cannot start; null means both dependencies are ready. */
internal fun voiceRecognitionStartFailureMessage(
    recognizerAvailable: Boolean,
    listenerReady: Boolean
): String? = when {
    !recognizerAvailable -> "当前手机没有可用的语音识别服务，请安装或启用系统语音输入服务。"
    !listenerReady -> "语音识别监听器尚未准备好，请稍后重试。"
    else -> null
}

/** Platform speech-language switching is available from Android 14 (API 34). */
internal fun shouldEnableAutomaticLanguageSwitch(apiLevel: Int, autoDetect: Boolean): Boolean =
    autoDetect && apiLevel >= 34

/** Convert TTS service exceptions into the same explicit failure result as a rejected API call. */
internal inline fun <T> runTtsSafely(fallback: T, action: () -> T): T =
    try {
        action()
    } catch (_: Exception) {
        fallback
    }

/** Select the TTS locale from the completed Chinese-English translation text. */
internal fun translationTargetLocale(translatedText: String): Locale =
    if (translatedText.any { it.code in 0x4E00..0x9FFF }) Locale.SIMPLIFIED_CHINESE else Locale.US
