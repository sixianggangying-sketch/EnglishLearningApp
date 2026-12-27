package com.example.englishlearning

import org.junit.Assert.assertEquals
import org.junit.Test

class PendingReviewStateTest {
    @Test
    fun markingRememberedRemovesOnlyThatItemFromPendingReview() {
        val existing = setOf("lesson-a-0", "lesson-a-1", "lesson-b-2")

        val updated = updatedPendingReviewKeys(existing, "lesson-a-1", remembered = true)

        assertEquals(setOf("lesson-a-0", "lesson-b-2"), updated)
    }

    @Test
    fun notRememberedItemRemainsPendingWithoutSchedulingAnotherDate() {
        val existing = setOf("lesson-a-0", "lesson-b-2")

        val updated = updatedPendingReviewKeys(existing, "lesson-a-0", remembered = false)

        assertEquals(existing, updated)
    }

    @Test
    fun blankItemKeyDoesNotChangePendingReview() {
        val existing = setOf("lesson-a-0")

        assertEquals(existing, updatedPendingReviewKeys(existing, "", remembered = true))
    }
    
    @Test
    fun nextPendingItemSkipsItemsAlreadyShownThisPass() {
        val pending = listOf("lesson-a-0", "lesson-a-1", "lesson-b-0")

        assertEquals("lesson-a-1", nextPendingReviewKey(pending, setOf("lesson-a-0")))
    }

    @Test
    fun nextPendingItemReturnsNullWhenEveryItemWasShown() {
        val pending = listOf("lesson-a-0", "lesson-b-0")

        assertEquals(null, nextPendingReviewKey(pending, pending.toSet()))
    }

    @Test
    fun nextPendingItemReturnsFirstItemWhenNothingWasSkipped() {
        assertEquals("lesson-a-0", nextPendingReviewKey(listOf("lesson-a-0", "lesson-b-0"), emptySet()))
    }
}
