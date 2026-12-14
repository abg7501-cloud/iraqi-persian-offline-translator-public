package com.iraqipersian.translator

import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ModelPackageStagerTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun installsOnlyAfterAllFilesPassIntegrityChecks() {
        val parent = temporaryFolder.newFolder("packages")
        val payload = "verified offline model".toByteArray()
        val spec = ModelFileSpec("weights.bin", payload.size.toLong(), sha256(payload))
        val target = File(parent, "active-model")

        val result = ModelPackageStager.install(target, listOf(spec), {
            ByteArrayInputStream(payload)
        })

        assertTrue(result.installed)
        assertTrue(result.verification.isValid)
        assertTrue(File(target, "weights.bin").readBytes().contentEquals(payload))
    }

    @Test
    fun failedVerificationDoesNotReplaceExistingPackage() {
        val parent = temporaryFolder.newFolder("rollback")
        val target = File(parent, "active-model")
        assertTrue(target.mkdir())
        val oldFile = File(target, "old.txt")
        oldFile.writeText("previous valid package")
        val wrongBytes = "tampered".toByteArray()
        val expectedBytes = "expected".toByteArray()
        val spec = ModelFileSpec("weights.bin", wrongBytes.size.toLong(), sha256(expectedBytes))

        val result = ModelPackageStager.install(target, listOf(spec), {
            ByteArrayInputStream(wrongBytes)
        })

        assertFalse(result.installed)
        assertEquals("previous valid package", oldFile.readText())
        assertFalse(File(target, "weights.bin").exists())
    }

    @Test
    fun reportsProgressAfterEachFileHasBeenCopied() {
        val parent = temporaryFolder.newFolder("progress")
        val first = byteArrayOf(1, 2)
        val second = byteArrayOf(3, 4, 5)
        val specs = listOf(
            ModelFileSpec("first.bin", first.size.toLong(), sha256(first)),
            ModelFileSpec("second.bin", second.size.toLong(), sha256(second))
        )
        val progress = mutableListOf<Triple<Int, Int, String>>()

        val result = ModelPackageStager.install(
            File(parent, "active-model"),
            specs,
            { name ->
                ByteArrayInputStream(if (name == "first.bin") first else second)
            },
            { completed, total, name -> progress += Triple(completed, total, name) }
        )

        assertTrue(result.installed)
        assertEquals(
            listOf(
                Triple(1, 2, "first.bin"),
                Triple(2, 2, "second.bin")
            ),
            progress
        )
    }

    @Test
    fun cancellationDuringCopyKeepsPreviousPackageAndDoesNotActivateStage() {
        val parent = temporaryFolder.newFolder("cancelled-import")
        val target = File(parent, "active-model")
        assertTrue(target.mkdir())
        val oldFile = File(target, "previous.txt")
        oldFile.writeText("previous package")
        val payload = ByteArray(128) { it.toByte() }
        val spec = ModelFileSpec("weights.bin", payload.size.toLong(), sha256(payload))
        val cancelled = AtomicBoolean(false)
        val source = object : ByteArrayInputStream(payload) {
            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                val count = super.read(buffer, offset, length)
                if (count > 0) cancelled.set(true)
                return count
            }
        }

        val result = ModelPackageStager.install(
            target,
            listOf(spec),
            { source },
            { _, _, _ -> },
            { cancelled.get() }
        )

        assertFalse(result.installed)
        assertTrue(result.cancelled)
        assertEquals("previous package", oldFile.readText())
        assertFalse(File(target, "weights.bin").exists())
        assertEquals(listOf("active-model"), parent.list()?.filter { it == "active-model" })
    }


    @Test
    fun streamOpenFailureKeepsPreviousPackageAndCleansStagingDirectory() {
        val parent = temporaryFolder.newFolder("stream-error")
        val target = File(parent, "active-model")
        assertTrue(target.mkdir())
        val oldFile = File(target, "previous.txt")
        oldFile.writeText("previous package")
        val payload = byteArrayOf(1, 2, 3)
        val spec = ModelFileSpec("weights.bin", payload.size.toLong(), sha256(payload))

        val result = ModelPackageStager.install(target, listOf(spec), {
            throw IOException("document provider read failed")
        })

        assertFalse(result.installed)
        assertTrue(result.verification.errors.single().contains("document provider read failed"))
        assertEquals("previous package", oldFile.readText())
        assertEquals(listOf("active-model"), parent.list()?.sorted())
    }

    @Test
    fun missingSourceFileDoesNotCreateActivePackage() {
        val parent = temporaryFolder.newFolder("missing-source")
        val payload = byteArrayOf(1, 2, 3)
        val spec = ModelFileSpec("weights.bin", payload.size.toLong(), sha256(payload))
        val target = File(parent, "active-model")

        val result = ModelPackageStager.install(target, listOf(spec), { null })

        assertFalse(result.installed)
        assertFalse(target.exists())
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { byte -> "%02x".format(byte) }
}
