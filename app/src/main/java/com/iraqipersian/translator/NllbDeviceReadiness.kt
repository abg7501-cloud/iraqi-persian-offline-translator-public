package com.iraqipersian.translator

/**
 * Conservative memory gate for the mobile NLLB-200 distilled 600M runtime.
 * The pinned ONNX package reports approximately 1.4 GB peak memory use;
 * extra headroom is required for Android and the rest of the app.
 */
object NllbDeviceReadiness {
    const val MINIMUM_TOTAL_MEMORY_BYTES: Long = 3L * 1024L * 1024L * 1024L
    const val MINIMUM_AVAILABLE_MEMORY_BYTES: Long = 1800L * 1024L * 1024L

    fun isSupported(
        isLowRamDevice: Boolean,
        totalMemoryBytes: Long,
        availableMemoryBytes: Long
    ): Boolean =
        !isLowRamDevice &&
            totalMemoryBytes >= MINIMUM_TOTAL_MEMORY_BYTES &&
            availableMemoryBytes >= MINIMUM_AVAILABLE_MEMORY_BYTES
}
