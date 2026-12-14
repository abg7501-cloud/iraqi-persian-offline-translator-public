package com.iraqipersian.translator

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class NllbCandidatePackageTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun candidateMetadataMatchesExpectedPackageShape() {
        assertEquals("nllb-200-distilled-600m-int8-mobile", NllbCandidatePackage.PACKAGE_ID)
        assertEquals("acm_Arab", NllbCandidatePackage.IRAQI_LANGUAGE_CODE)
        assertEquals("pes_Arab", NllbCandidatePackage.PERSIAN_LANGUAGE_CODE)
        assertEquals(6, NllbCandidatePackage.files.size)
        assertEquals(
            NllbCandidatePackage.TOTAL_SIZE_BYTES,
            NllbCandidatePackage.files.sumOf { it.sizeBytes }
        )
        assertTrue(NllbCandidatePackage.files.all { it.sha256.matches(Regex("[0-9a-f]{64}")) })
    }

    @Test
    fun tokenizerMetadataMatchesPinnedUpstreamArtifact() {
        val tokenizer = NllbCandidatePackage.files.single { it.fileName == "tokenizer.json" }
        assertEquals(17_331_224L, tokenizer.sizeBytes)
        assertEquals(
            "8ac789ad7dabea44d41537822d48c516ba358374c51813e2cba78c006e150c94",
            tokenizer.sha256
        )
    }

    @Test
    fun candidateManifestHasUniqueSafeFlatFileNamesAndPositiveSizes() {
        val names = NllbCandidatePackage.files.map { it.fileName }
        assertEquals(names.size, names.toSet().size)
        assertEquals(
            setOf("encoder.onnx", "encoder.bin", "decoder.onnx", "decoder.bin", "shared.bin", "tokenizer.json"),
            names.toSet()
        )
        assertTrue(NllbCandidatePackage.files.all {
            it.fileName.isNotBlank() &&
                !it.fileName.contains('/') &&
                !it.fileName.contains(92.toChar()) &&
                it.sizeBytes > 0L
        })
    }

    @Test
    fun installedPackageGateRejectsMissingCandidateFiles() {
        val emptyDirectory = temporaryFolder.newFolder("empty-candidate")
        val result = NllbCandidatePackage.verifyInstalledPackage(emptyDirectory)

        assertFalse(result.isValid)
        assertTrue(result.errors.size >= NllbCandidatePackage.files.size)
        assertTrue(result.errors.all { it.contains("missing") })
    }

    @Test
    fun installedPackageGateRejectsMissingDirectory() {
        val missing = File(temporaryFolder.root, "not-installed")
        assertFalse(NllbCandidatePackage.verifyInstalledPackage(missing).isValid)
    }
}
