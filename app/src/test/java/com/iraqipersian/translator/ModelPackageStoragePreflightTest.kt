package com.iraqipersian.translator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelPackageStoragePreflightTest {
    @Test
    fun requiresIncomingPackagePlusExistingPackageAndReserve() {
        val result = ModelPackageStoragePreflight.check(
            incomingPackageBytes = 600L,
            existingPackageBytes = 200L,
            availableBytes = 900L,
            reserveBytes = 100L
        )
        assertEquals(900L, result.requiredBytes)
        assertTrue(result.canProceed)
    }

    @Test
    fun rejectsInsufficientSpaceByOneByte() {
        val result = ModelPackageStoragePreflight.check(
            incomingPackageBytes = 600L,
            existingPackageBytes = 200L,
            availableBytes = 899L,
            reserveBytes = 100L
        )
        assertFalse(result.canProceed)
    }

    @Test
    fun negativeInputsAreClampedToZero() {
        val result = ModelPackageStoragePreflight.check(
            incomingPackageBytes = -1L,
            existingPackageBytes = -2L,
            availableBytes = 0L,
            reserveBytes = -3L
        )
        assertEquals(0L, result.requiredBytes)
        assertTrue(result.canProceed)
        assertEquals(0L, result.availableBytes)
    }

    @Test
    fun arithmeticOverflowSaturatesInsteadOfWrapping() {
        val result = ModelPackageStoragePreflight.check(
            incomingPackageBytes = Long.MAX_VALUE,
            existingPackageBytes = 1L,
            availableBytes = Long.MAX_VALUE,
            reserveBytes = 1L
        )
        assertEquals(Long.MAX_VALUE, result.requiredBytes)
        assertTrue(result.canProceed)
    }
}
