package com.iraqipersian.translator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelPackageSelectionTest {
    private val expected = setOf("encoder.onnx", "encoder.bin", "decoder.onnx")

    @Test
    fun acceptsExactlyTheExpectedUniqueFiles() {
        val result = ModelPackageSelection.inspect(
            listOf("encoder.onnx", "encoder.bin", "decoder.onnx"),
            expected
        )

        assertTrue(result.isValid)
        assertTrue(result.missingNames.isEmpty())
        assertTrue(result.unexpectedNames.isEmpty())
        assertTrue(result.duplicateNames.isEmpty())
        assertEquals(0, result.invalidEntryCount)
    }

    @Test
    fun rejectsMissingFiles() {
        val result = ModelPackageSelection.inspect(
            listOf("encoder.onnx", "encoder.bin"),
            expected
        )

        assertFalse(result.isValid)
        assertEquals(setOf("decoder.onnx"), result.missingNames)
    }

    @Test
    fun rejectsUnexpectedFiles() {
        val result = ModelPackageSelection.inspect(
            listOf("encoder.onnx", "encoder.bin", "extra.bin"),
            expected
        )

        assertFalse(result.isValid)
        assertEquals(setOf("decoder.onnx"), result.missingNames)
        assertEquals(setOf("extra.bin"), result.unexpectedNames)
    }

    @Test
    fun rejectsDuplicateNamesEvenWhenAllExpectedNamesArePresent() {
        val result = ModelPackageSelection.inspect(
            listOf("encoder.onnx", "encoder.onnx", "encoder.bin", "decoder.onnx"),
            expected
        )

        assertFalse(result.isValid)
        assertEquals(setOf("encoder.onnx"), result.duplicateNames)
    }

    @Test
    fun rejectsNullAndBlankDisplayNames() {
        val result = ModelPackageSelection.inspect(
            listOf("encoder.onnx", null, " ", "decoder.onnx"),
            expected
        )

        assertFalse(result.isValid)
        assertEquals(2, result.invalidEntryCount)
        assertEquals(setOf("encoder.bin"), result.missingNames)
    }

    @Test
    fun rejectsEmptySelection() {
        val result = ModelPackageSelection.inspect(emptyList(), expected)

        assertFalse(result.isValid)
        assertEquals(expected, result.missingNames)
    }
}
