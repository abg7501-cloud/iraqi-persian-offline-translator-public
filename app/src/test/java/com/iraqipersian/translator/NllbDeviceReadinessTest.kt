package com.iraqipersian.translator

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NllbDeviceReadinessTest {
    private val threeGiB = 3L * 1024L * 1024L * 1024L
    private val twoGiB = 2L * 1024L * 1024L * 1024L

    @Test
    fun acceptsDeviceWithEnoughMemoryAndHeadroom() {
        assertTrue(
            NllbDeviceReadiness.isSupported(
                isLowRamDevice = false,
                totalMemoryBytes = threeGiB,
                availableMemoryBytes = twoGiB
            )
        )
    }

    @Test
    fun rejectsLowRamDevice() {
        assertFalse(
            NllbDeviceReadiness.isSupported(
                isLowRamDevice = true,
                totalMemoryBytes = threeGiB,
                availableMemoryBytes = twoGiB
            )
        )
    }

    @Test
    fun rejectsInsufficientTotalMemory() {
        assertFalse(
            NllbDeviceReadiness.isSupported(
                isLowRamDevice = false,
                totalMemoryBytes = threeGiB - 1,
                availableMemoryBytes = twoGiB
            )
        )
    }

    @Test
    fun acceptsExactMemoryThresholds() {
        assertTrue(
            NllbDeviceReadiness.isSupported(
                isLowRamDevice = false,
                totalMemoryBytes = NllbDeviceReadiness.MINIMUM_TOTAL_MEMORY_BYTES,
                availableMemoryBytes = NllbDeviceReadiness.MINIMUM_AVAILABLE_MEMORY_BYTES
            )
        )
    }

    @Test
    fun rejectsInsufficientAvailableMemory() {
        assertFalse(
            NllbDeviceReadiness.isSupported(
                isLowRamDevice = false,
                totalMemoryBytes = threeGiB,
                availableMemoryBytes = NllbDeviceReadiness.MINIMUM_AVAILABLE_MEMORY_BYTES - 1
            )
        )
    }
}
