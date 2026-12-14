package com.iraqipersian.translator

/**
 * Conservative disk-space preflight for atomic model-package replacement.
 *
 * The old package remains present while the new package is staged, so both
 * sizes must fit temporarily. A reserve protects the app from filling the
 * filesystem during the copy. This is a preflight estimate, not a guarantee:
 * providers, filesystem quotas, and concurrent writes can still cause failure.
 */
data class ModelPackageStorageCheck(
    val canProceed: Boolean,
    val requiredBytes: Long,
    val availableBytes: Long
)

object ModelPackageStoragePreflight {
    const val DEFAULT_RESERVE_BYTES: Long = 64L * 1024L * 1024L

    fun check(
        incomingPackageBytes: Long,
        existingPackageBytes: Long,
        availableBytes: Long,
        reserveBytes: Long = DEFAULT_RESERVE_BYTES
    ): ModelPackageStorageCheck {
        val required = incomingPackageBytes.coerceAtLeast(0L)
            .let { incoming ->
                val existing = existingPackageBytes.coerceAtLeast(0L)
                val reserve = reserveBytes.coerceAtLeast(0L)
                if (Long.MAX_VALUE - incoming < existing) Long.MAX_VALUE
                else {
                    val subtotal = incoming + existing
                    if (Long.MAX_VALUE - subtotal < reserve) Long.MAX_VALUE
                    else subtotal + reserve
                }
            }
        return ModelPackageStorageCheck(
            canProceed = availableBytes >= required,
            requiredBytes = required,
            availableBytes = availableBytes.coerceAtLeast(0L)
        )
    }
}
