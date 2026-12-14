package com.iraqipersian.translator

import java.io.File
import java.security.MessageDigest

/** Expected metadata for one file in a flat, locally installed model package. */
data class ModelFileSpec(
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String
)

data class ModelPackageVerification(
    val isValid: Boolean,
    val errors: List<String>
)

/**
 * Verifies model files before any native runtime is allowed to open them.
 * This class performs no network access and accepts only flat file names.
 */
object ModelPackageIntegrity {
    fun verify(directory: File, files: List<ModelFileSpec>): ModelPackageVerification {
        val errors = mutableListOf<String>()
        if (!directory.exists() || !directory.isDirectory) {
            return ModelPackageVerification(false, listOf("Model package directory is missing"))
        }

        val root = directory.canonicalFile
        if (files.isEmpty()) errors += "Model package manifest contains no files"

        val seen = mutableSetOf<String>()
        for (spec in files) {
            val name = spec.fileName
            if (name.isBlank() || name == "." || name == ".." ||
                name.contains('/') || name.contains(92.toChar()) || File(name).name != name
            ) {
                errors += "Unsafe model file name: $name"
                continue
            }
            if (!seen.add(name)) {
                errors += "Duplicate model file entry: $name"
                continue
            }
            if (spec.sizeBytes <= 0L) {
                errors += "Invalid expected size for $name"
                continue
            }
            if (!spec.sha256.matches(Regex("[0-9a-fA-F]{64}"))) {
                errors += "Invalid SHA-256 metadata for $name"
                continue
            }

            val candidate = File(root, name)
            if (candidate.canonicalFile.parentFile != root) {
                errors += "Model file escapes package directory: $name"
                continue
            }
            if (!candidate.isFile) {
                errors += "Model file is missing: $name"
                continue
            }
            if (candidate.length() != spec.sizeBytes) {
                errors += "Model file size mismatch: $name"
                continue
            }

            val actualHash = sha256(candidate)
            if (!actualHash.equals(spec.sha256, ignoreCase = true)) {
                errors += "Model file SHA-256 mismatch: $name"
            }
        }
        return ModelPackageVerification(errors.isEmpty(), errors)
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }
}
