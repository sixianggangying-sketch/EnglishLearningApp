package com.example.englishlearning

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CancelledCameraPhotoCleanupTest {
    @Test
    fun cancelledCaptureDeletesItsTemporaryFile() {
        val file = File.createTempFile("cancelled-photo-", ".jpg")
        try {
            assertTrue(file.exists())
            assertTrue(discardCancelledCameraPhoto(success = false, file = file))
            assertFalse(file.exists())
        } finally {
            file.delete()
        }
    }

    @Test
    fun successfulCaptureKeepsFileForOcr() {
        val file = File.createTempFile("captured-photo-", ".jpg")
        try {
            assertFalse(discardCancelledCameraPhoto(success = true, file = file))
            assertTrue(file.exists())
        } finally {
            file.delete()
        }
    }

    @Test
    fun missingFileIsHandledSafely() {
        assertFalse(discardCancelledCameraPhoto(success = false, file = null))
    }
}
