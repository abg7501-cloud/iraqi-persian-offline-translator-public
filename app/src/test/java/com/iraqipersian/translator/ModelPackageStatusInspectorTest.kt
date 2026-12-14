package com.iraqipersian.translator

import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ModelPackageStatusInspectorTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun missingPackageIsNotReady() {
        val missing = File(temporaryFolder.root, "missing")
        val status = ModelPackageStatusInspector.inspect(missing, listOf(spec("weights.bin", byteArrayOf(1))))

        assertFalse(status.packagePresent)
        assertFalse(status.integrityVerified)
        assertFalse(status.isReadyForRuntimeLoad)
        assertEquals(0, status.verifiedFileCount)
    }

    @Test
    fun verifiedPackageIsReadyForRuntimeLoadButNotEnabledForTranslation() {
        val directory = temporaryFolder.newFolder("verified")
        val bytes = byteArrayOf(1, 2, 3, 4)
        directory.resolve("weights.bin").writeBytes(bytes)
        val status = ModelPackageStatusInspector.inspect(directory, listOf(spec("weights.bin", bytes)))

        assertTrue(status.packagePresent)
        assertTrue(status.integrityVerified)
        assertTrue(status.isReadyForRuntimeLoad)
        assertFalse(status.translationEnabled)
        assertEquals(1, status.verifiedFileCount)
        assertEquals(1, status.expectedFileCount)
    }

    @Test
    fun corruptPackageIsNotReady() {
        val directory = temporaryFolder.newFolder("corrupt")
        directory.resolve("weights.bin").writeBytes(byteArrayOf(9, 9, 9, 9))
        val status = ModelPackageStatusInspector.inspect(
            directory,
            listOf(spec("weights.bin", byteArrayOf(1, 2, 3, 4)))
        )

        assertTrue(status.packagePresent)
        assertFalse(status.integrityVerified)
        assertFalse(status.isReadyForRuntimeLoad)
        assertTrue(status.errors.any { it.contains("SHA-256 mismatch") })
    }

    @Test
    fun enabledTranslationIsNotReportedAsRuntimeLoadReady() {
        val directory = temporaryFolder.newFolder("enabled")
        val bytes = byteArrayOf(7, 8)
        directory.resolve("weights.bin").writeBytes(bytes)
        val status = ModelPackageStatusInspector.inspect(
            directory,
            listOf(spec("weights.bin", bytes)),
            translationEnabled = true
        )

        assertTrue(status.integrityVerified)
        assertTrue(status.translationEnabled)
        assertFalse(status.isReadyForRuntimeLoad)
    }

    private fun spec(name: String, bytes: ByteArray) = ModelFileSpec(
        name,
        bytes.size.toLong(),
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
    )
}
