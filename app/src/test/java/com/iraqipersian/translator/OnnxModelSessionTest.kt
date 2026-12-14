package com.iraqipersian.translator

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OnnxModelSessionTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun openRejectsMissingModelFileBeforeNativeRuntimeAccess() {
        val missing = File(temporaryFolder.root, "missing.onnx")

        val error = try {
            OnnxModelSession.open(missing)
            null
        } catch (exception: IllegalArgumentException) {
            exception
        }

        org.junit.Assert.assertNotNull(error)
        org.junit.Assert.assertTrue(error!!.message!!.contains("missing.onnx"))
    }

    @Test
    fun openRejectsDirectoryBeforeNativeRuntimeAccess() {
        val directory = temporaryFolder.newFolder("not-a-model")

        assertThrows(IllegalArgumentException::class.java) {
            OnnxModelSession.open(directory)
        }
    }

    @Test
    fun packagePreflightResolvesGraphAndExternalWeights() {
        val directory = temporaryFolder.newFolder("valid-package")
        val graph = File(directory, "encoder.onnx").apply { writeText("graph") }
        val weights = File(directory, "encoder.bin").apply { writeText("weights") }

        val resolved = OnnxModelPackageFiles.resolve(
            directory,
            "encoder.onnx",
            setOf("encoder.bin")
        )

        assertEquals(graph.canonicalFile, resolved.graphFile)
        assertEquals(listOf(weights.canonicalFile), resolved.externalDataFiles)
    }

    @Test
    fun packagePreflightRejectsMissingExternalWeightFile() {
        val directory = temporaryFolder.newFolder("missing-weights")
        File(directory, "encoder.onnx").writeText("graph")

        val error = assertThrows(IllegalArgumentException::class.java) {
            OnnxModelPackageFiles.resolve(directory, "encoder.onnx", setOf("encoder.bin"))
        }

        org.junit.Assert.assertTrue(error.message!!.contains("encoder.bin"))
    }

    @Test
    fun packagePreflightRejectsPathTraversal() {
        val directory = temporaryFolder.newFolder("path-traversal")
        File(directory, "encoder.onnx").writeText("graph")

        assertThrows(IllegalArgumentException::class.java) {
            OnnxModelPackageFiles.resolve(directory, "../encoder.onnx", emptySet())
        }
    }

    @Test
    fun packagePreflightRejectsGraphListedAsExternalData() {
        val directory = temporaryFolder.newFolder("duplicate-graph")
        File(directory, "encoder.onnx").writeText("graph")

        assertThrows(IllegalArgumentException::class.java) {
            OnnxModelPackageFiles.resolve(directory, "encoder.onnx", setOf("encoder.onnx"))
        }
    }
}
