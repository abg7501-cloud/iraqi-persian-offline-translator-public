package com.iraqipersian.translator

import java.io.File
import java.io.InputStream
import java.security.MessageDigest

data class Small100ImportResult(
    val imported: Boolean,
    val destination: File?,
    val errors: List<String>,
    val cancelled: Boolean = false,
    val sha256ByFile: Map<String, String> = emptyMap()
)

/**
 * Copies a user-supplied four-file package into an app-private candidate folder.
 *
 * The result is deliberately a candidate, not an active model: structural
 * metadata checks do not replace pinned SHA-256 verification or graph loading.
 */
object Small100ModelPackageImporter {
    private const val BUFFER_SIZE = 64 * 1024
    private const val MAX_TOTAL_BYTES = 700_000_000L
    private val maximumFileBytes = mapOf(
        "encoder_model.onnx" to 400_000_000L,
        "decoder_model_merged.onnx" to 400_000_000L,
        "tokenizer.json" to 20_000_000L,
        "lang_tokens.json" to 1_000_000L
    )

    @Synchronized
    fun importCandidate(
        destination: File,
        openFile: (String) -> InputStream?,
        isCancelled: () -> Boolean = { false },
        onProgress: (completed: Int, total: Int, fileName: String) -> Unit = { _, _, _ -> },
        expectedSha256ByFile: Map<String, String> = Small100ModelPackage.expectedSha256ByInstalledName
    ): Small100ImportResult {
        val parent = destination.absoluteFile.parentFile
            ?: return failure("Candidate destination has no parent directory")
        if (!parent.exists() && !parent.mkdirs()) return failure("Cannot create candidate directory")
        if (!parent.isDirectory) return failure("Candidate parent is not a directory")
        val root = parent.canonicalFile
        val target = File(root, destination.name)
        if (target.canonicalFile.parentFile != root) return failure("Unsafe candidate destination")

        val stage = try {
            File.createTempFile("small100", ".stage", root).also {
                if (!it.delete() || !it.mkdir()) throw IllegalStateException("Cannot create staging directory")
            }
        } catch (error: Exception) {
            return failure("Cannot create staging directory: ${error.message ?: "unknown error"}")
        }

        try {
            var totalBytes = 0L
            val hashes = linkedMapOf<String, String>()
            Small100ModelPackage.requiredFiles.forEachIndexed { index, name ->
                if (isCancelled()) return cancelled()
                val source = openFile(name) ?: return failure("Selected package is missing: $name")
                val outputFile = File(stage, name)
                val digest = MessageDigest.getInstance("SHA-256")
                source.use { input ->
                    outputFile.outputStream().buffered().use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        var fileBytes = 0L
                        while (true) {
                            if (isCancelled()) return cancelled()
                            val count = input.read(buffer)
                            if (count < 0) break
                            fileBytes += count
                            totalBytes += count
                            require(fileBytes <= (maximumFileBytes[name] ?: 0L)) {
                                "Selected file exceeds the safe size limit: $name"
                            }
                            require(totalBytes <= MAX_TOTAL_BYTES) {
                                "Selected model package exceeds the safe total size limit"
                            }
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                        }
                    }
                }
                require(outputFile.length() > 0L) { "Selected file is empty: $name" }
                val sourceHash = digest.digest().toHexString()
                val storedHash = sha256(outputFile)
                require(sourceHash == storedHash) { "Copied file hash mismatch: $name" }
                hashes[name] = storedHash
                onProgress(index + 1, Small100ModelPackage.requiredFiles.size, name)
            }

            if (isCancelled()) return cancelled()
            val preflight = Small100PackagePreflight.inspect(stage, expectedSha256ByFile)
            if (!preflight.valid) return Small100ImportResult(false, null, preflight.errors)

            val backup = File(root, target.name + ".backup")
            if (backup.exists() && !backup.deleteRecursively()) {
                return failure("Cannot clear previous candidate backup")
            }
            val hadPrevious = target.exists()
            if (hadPrevious && !target.renameTo(backup)) {
                return failure("Cannot preserve previous candidate")
            }
            if (!stage.renameTo(target)) {
                if (hadPrevious) backup.renameTo(target)
                return failure("Cannot commit imported candidate")
            }
            if (hadPrevious) backup.deleteRecursively()
            return Small100ImportResult(true, target, emptyList(), sha256ByFile = hashes)
        } catch (error: Exception) {
            return failure("SMaLL-100 import failed: ${error.message ?: "unknown error"}")
        } finally {
            if (stage.exists()) stage.deleteRecursively()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().toHexString()
    }

    private fun ByteArray.toHexString(): String =
        joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xff) }

    private fun failure(message: String) = Small100ImportResult(false, null, listOf(message))
    private fun cancelled() = Small100ImportResult(false, null, listOf("Import cancelled"), true)
}
