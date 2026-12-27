package com.example.englishlearning

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoPreviewDecodeTest {
    @Test
    fun smallImagesKeepFullResolution() {
        assertEquals(1, calculatePhotoPreviewSampleSize(1200, 900))
    }

    @Test
    fun largeImagesUsePowerOfTwoSamplingUntilBothDimensionsFit() {
        assertEquals(2, calculatePhotoPreviewSampleSize(3000, 2000))
        assertEquals(8, calculatePhotoPreviewSampleSize(12000, 9000))
    }

    @Test
    fun invalidDimensionsUseSafeDefaultSampleSize() {
        assertEquals(1, calculatePhotoPreviewSampleSize(0, 900))
        assertEquals(1, calculatePhotoPreviewSampleSize(1200, -1))
    }

    @Test
    fun nonPositiveMaximumDimensionIsClampedToOne() {
        assertEquals(1024, calculatePhotoPreviewSampleSize(1024, 512, 0))
    }
}
