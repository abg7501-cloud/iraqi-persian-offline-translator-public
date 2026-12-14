package com.iraqipersian.translator

import java.io.File
import java.io.InputStream

data class ModelPackageInstallResult(
    val installed: Boolean,
    val verification: ModelPackageVerification,
    val cancelled: Boolean = false
)

/**
 * Stages an already-local package, verifies every file, then swaps directories.
 * The caller supplies streams (for example from Android's document picker).
 * This class never opens a network connection.
 */
object ModelPackageStager {
    private const val BUFFER_SIZE = 64 * 1024

    @Synchronized
    fun install(
        destination: File,
        files: List<ModelFileSpec>,
        openFile: (String) -> InputStream?,
        onFileCopied: (completedFiles: Int, totalFiles: Int, fileName: String) -> Unit = { _, _, _ -> },
        isCancelled: () -> Boolean = { false }
    ): ModelPackageInstallResult {
        val parent = destination.absoluteFile.parentFile
            ?: return failure("Destination has no parent directory")
        if (!parent.exists() && !parent.mkdirs()) {
            return failure("Cannot create model package parent directory")
        }
        if (!parent.isDirectory) return failure("Model package parent is not a directory")

        val canonicalParent = parent.canonicalFile
        val target = File(canonicalParent, destination.name)
        if (target.canonicalFile.parentFile != canonicalParent) {
            return failure("Unsafe model package destination")
        }
        if (files.isEmpty()) return failure("Model package manifest contains no files")

        val stage = createSiblingDirectory(canonicalParent, target.name + ".staging")
            ?: return failure("Cannot create model staging directory")

        try {
            for ((index, spec) in files.withIndex()) {
                if (isCancelled()) return cancelled()
                val name = spec.fileName
                if (name.isBlank() || name == "." || name == ".." ||
                    name.contains('/') || name.contains(92.toChar()) || File(name).name != name
                ) {
                    return failure("Unsafe model file name: $name")
                }
                val input = openFile(name) ?: return failure("Model source file is missing: $name")
                input.use { source ->
                    File(stage, name).outputStream().buffered().use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            if (isCancelled()) return cancelled()
                            val count = source.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                        }
                    }
                }
                onFileCopied(index + 1, files.size, name)
            }

            if (isCancelled()) return cancelled()
            val verification = ModelPackageIntegrity.verify(stage, files)
            if (!verification.isValid) {
                return ModelPackageInstallResult(false, verification)
            }

            if (isCancelled()) return cancelled()
            val backup = File(canonicalParent, target.name + ".backup")
            if (backup.exists() && !backup.deleteRecursively()) {
                return failure("Cannot clear previous model backup")
            }
            val hadPrevious = target.exists()
            if (hadPrevious && !target.renameTo(backup)) {
                return failure("Cannot move previous model package to backup")
            }
            if (!stage.renameTo(target)) {
                if (hadPrevious) backup.renameTo(target)
                return failure("Cannot activate verified model package")
            }
            if (hadPrevious) backup.deleteRecursively()
            return ModelPackageInstallResult(true, verification)
        } catch (error: Exception) {
            return failure("Model package installation failed: ${error.message ?: "unknown error"}")
        } finally {
            if (stage.exists()) stage.deleteRecursively()
        }
    }

    private fun createSiblingDirectory(parent: File, prefix: String): File? {
        var marker: File? = null
        return try {
            val created = File.createTempFile(prefix.take(24), ".tmp", parent)
            marker = created
            if (!created.delete()) {
                null
            } else if (created.mkdir()) {
                marker = null
                created
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            // Also clean up the temporary marker if creation/deletion was interrupted.
            if (marker?.exists() == true) marker.delete()
        }
    }

    private fun cancelled() =
        ModelPackageInstallResult(false, ModelPackageVerification(false, listOf("Model package import cancelled")), true)

    private fun failure(message: String) =
        ModelPackageInstallResult(false, ModelPackageVerification(false, listOf(message)))
}
