package com.example.englishlearning

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Records only time spent with a lesson visible while the app is resumed.
 * Pausing the app suspends the timer; leaving the lesson flushes the final segment.
 */
@Composable
internal fun StudySessionTracker(progress: LearningProgressRepository) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, progress) {
        var resumedAt = 0L

        fun flush() {
            if (resumedAt != 0L) {
                progress.recordStudyDuration(SystemClock.elapsedRealtime() - resumedAt)
                resumedAt = 0L
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (resumedAt == 0L) {
                    resumedAt = SystemClock.elapsedRealtime()
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> flush()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            resumedAt = SystemClock.elapsedRealtime()
        }
        onDispose {
            flush()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}
