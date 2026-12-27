package com.example.englishlearning

import android.speech.SpeechRecognizer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceRecognitionRecoveryTest {
    @Test
    fun noMatchAndSpeechTimeoutResumeOnlyDuringContinuousListening() {
        assertTrue(shouldAutoResumeListening(SpeechRecognizer.ERROR_NO_MATCH, true))
        assertTrue(shouldAutoResumeListening(SpeechRecognizer.ERROR_SPEECH_TIMEOUT, true))
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_NO_MATCH, false))
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_SPEECH_TIMEOUT, false))
    }

    @Test
    fun recognizerBusyIsTreatedAsTransientDuringContinuousListening() {
        assertTrue(shouldAutoResumeListening(SpeechRecognizer.ERROR_RECOGNIZER_BUSY, true))
    }

    @Test
    fun permissionAndNetworkErrorsDoNotAutoResume() {
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS, true))
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_NETWORK, true))
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_NETWORK_TIMEOUT, true))
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_AUDIO, true))
        assertFalse(shouldAutoResumeListening(SpeechRecognizer.ERROR_CLIENT, true))
    }
}

    @Test
    fun delayedRestartRequiresSameActiveSessionAndLiveRecognizer() {
        assertTrue(shouldRestartVoiceSession(true, true, true))
        assertFalse(shouldRestartVoiceSession(false, true, true))
        assertFalse(shouldRestartVoiceSession(true, false, true))
        assertFalse(shouldRestartVoiceSession(true, true, false))
    }
}
