package com.iraqipersian.translator

import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ModelPackageIntegrityTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun acceptsFileWhenSizeAndSha256Match() {
        val directory = temporaryFolder.newFolder("model")
        val payload = "offline model test".toByteArray()
        File(directory, "weights.bin").writeBytes(payload)

        val result = ModelPackageIntegrity.verify(
            directory,
            listOf(ModelFileSpec("weights.bin", payload.size.toLong(), sha256(payload)))
        )

        assertTrue(result.isValid)
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun rejectsModifiedFileEvenWhenSizeMatches() {
        val directory = temporaryFolder.newFolder("tampered")
        val actual = "changed bytes".toByteArray()
        File(directory, "weights.bin").writeBytes(actual)
        val expected = "original data".toByteArray()

        val result = ModelPackageIntegrity.verify(
            directory,
            listOf(ModelFileSpec("weights.bin", actual.size.toLong(), sha256(expected)))
        )

        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("SHA-256 mismatch") })
    }

    @Test
    fun rejectsMissingFileAndWrongSize() {
        val directory = temporaryFolder.newFolder("incomplete")
        val payload = byteArrayOf(1, 2, 3)
        File(directory, "short.bin").writeBytes(payload)

        val result = ModelPackageIntegrity.verify(
            directory,
            listOf(
                ModelFileSpec("missing.bin", 1L, "0".repeat(64)),
                ModelFileSpec("short.bin", 4L, sha256(payload))
            )
        )

        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("missing") })
        assertTrue(result.errors.any { it.contains("size mismatch") })
    }

    @Test
    fun rejectsUnsafeAndDuplicateNames() {
        val directory = temporaryFolder.newFolder("unsafe")
        val hash = "0".repeat(64)

        val result = ModelPackageIntegrity.verify(
            directory,
            listOf(
                ModelFileSpec("../outside.bin", 1L, hash),
                ModelFileSpec("same.bin", 1L, hash),
                ModelFileSpec("same.bin", 1L, hash)
            )
        )

        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("Unsafe") })
        assertTrue(result.errors.any { it.contains("Duplicate") })
    }

    @Test
    fun rejectsEmptyManifestAndMissingDirectory() {
        val directory = temporaryFolder.newFolder("empty")
        assertFalse(ModelPackageIntegrity.verify(directory, emptyList()).isValid)
        assertFalse(
            ModelPackageIntegrity.verify(File(directory, "absent"), emptyList()).isValid
        )
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { byte -> "%02x".format(byte) }
}
