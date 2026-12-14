package com.iraqipersian.translator

import java.io.File

/**
 * Separates package integrity from runtime readiness.
 *
 * A verified package is only safe to hand to a compatible inference runtime;
 * it does not mean ONNX can load it or that neural translation is enabled.
 */
data class ModelPackageStatus(
    val packagePresent: Boolean,
    val integrityVerified: Boolean,
    val translationEnabled: Boolean,
    val verifiedFileCount: Int,
    val expectedFileCount: Int,
    val errors: List<String>
) {
    val isReadyForRuntimeLoad: Boolean
        get() = packagePresent && integrityVerified && !translationEnabled
}

object ModelPackageStatusInspector {
    fun inspect(
        directory: File,
        files: List<ModelFileSpec>,
        translationEnabled: Boolean = false
    ): ModelPackageStatus {
        val present = directory.exists() && directory.isDirectory
        if (!present) {
            return ModelPackageStatus(
                packagePresent = false,
                integrityVerified = false,
                translationEnabled = translationEnabled,
                verifiedFileCount = 0,
                expectedFileCount = files.size,
                errors = listOf("Model package directory is missing")
            )
        }

        val verification = ModelPackageIntegrity.verify(directory, files)
        val verifiedCount = if (verification.isValid) files.size else {
            0
        }
        return ModelPackageStatus(
            packagePresent = true,
            integrityVerified = verification.isValid,
            translationEnabled = translationEnabled,
            verifiedFileCount = verifiedCount,
            expectedFileCount = files.size,
            errors = verification.errors
        )
    }
}
