package com.iraqipersian.translator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Small100ModelPackageTest {
    @Test
    fun pinsTheUpstreamRevisionAndFourUniversalFiles() {
        assertEquals("a0d8498bbf489866eeff5e53b53f6997d2b299db", Small100ModelPackage.REVISION)
        assertEquals(
            setOf("encoder_model.onnx", "decoder_model_merged.onnx", "tokenizer.json", "lang_tokens.json"),
            Small100ModelPackage.requiredFiles
        )
        assertEquals("MIT", Small100ModelPackage.LICENSE)
    }

    @Test
    fun pinsSha256ForEveryFileAtTheSelectedRevision() {
        assertEquals(Small100ModelPackage.requiredFiles, Small100ModelPackage.expectedSha256ByInstalledName.keys)
        assertTrue(Small100ModelPackage.expectedSha256ByInstalledName.values.all { it.matches(Regex("[0-9a-f]{64}")) })
    }

    @Test
    fun usesTheModelLanguageCodesAndTokenIdsForBothDirections() {
        assertEquals("ar", Small100ModelPackage.IRAQI_LANGUAGE_CODE)
        assertEquals("fa", Small100ModelPackage.PERSIAN_LANGUAGE_CODE)
        assertEquals(128006L, Small100ModelPackage.IRAQI_LANGUAGE_TOKEN_ID)
        assertEquals(128025L, Small100ModelPackage.PERSIAN_LANGUAGE_TOKEN_ID)
    }

    @Test
    fun mapsFlatInstalledNamesToExactPinnedUpstreamPaths() {
        assertEquals("onnx/encoder_model.onnx", Small100ModelPackage.upstreamPathFor("encoder_model.onnx"))
        assertEquals("onnx/decoder_model_merged.onnx", Small100ModelPackage.upstreamPathFor("decoder_model_merged.onnx"))
        assertEquals("tokenizer.json", Small100ModelPackage.upstreamPathFor("tokenizer.json"))
        assertEquals("lang_tokens.json", Small100ModelPackage.upstreamPathFor("lang_tokens.json"))
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            Small100ModelPackage.upstreamPathFor("encoder.onnx")
        }
    }

    @Test
    fun acceptsOriginalAndFlatExtractedPackageLayouts() {
        Small100ModelPackage.upstreamPathsByInstalledName.forEach { (name, path) ->
            assertTrue(Small100ModelPackage.isExpectedUpstreamPath(name, path))
            assertTrue(Small100ModelPackage.isExpectedUpstreamPath(name, name))
            assertFalse(Small100ModelPackage.isExpectedUpstreamPath(name, "unrelated/$path"))
        }
        assertFalse(Small100ModelPackage.isExpectedUpstreamPath("tokenizer.json", "onnx/tokenizer.json"))
        assertFalse(Small100ModelPackage.isExpectedUpstreamPath("encoder_model.onnx", "onnx/decoder_model_merged.onnx"))
    }

    @Test
    fun acceptsExactlyTheFourExpectedFiles() {
        val result = Small100ModelPackage.inspectSelection(
            listOf("encoder_model.onnx", "decoder_model_merged.onnx", "tokenizer.json", "lang_tokens.json")
        )
        assertTrue(result.isValid)
    }

    @Test
    fun rejectsOldNllbFilesAndIncompleteSelections() {
        val result = Small100ModelPackage.inspectSelection(
            listOf("encoder.onnx", "decoder.onnx", "tokenizer.json", "shared.bin")
        )
        assertFalse(result.isValid)
        assertTrue(result.missingNames.contains("encoder_model.onnx"))
        assertTrue(result.unexpectedNames.contains("encoder.onnx"))
    }
    @Test
    fun packageLanguageIdsMatchSequenceFramingContract() {
        assertEquals(Small100SequenceFraming.IRAQI_LANGUAGE_CODE, Small100ModelPackage.IRAQI_LANGUAGE_CODE)
        assertEquals(Small100SequenceFraming.PERSIAN_LANGUAGE_CODE, Small100ModelPackage.PERSIAN_LANGUAGE_CODE)
        assertEquals(Small100SequenceFraming.IRAQI_LANGUAGE_TOKEN_ID, Small100ModelPackage.IRAQI_LANGUAGE_TOKEN_ID)
        assertEquals(Small100SequenceFraming.PERSIAN_LANGUAGE_TOKEN_ID, Small100ModelPackage.PERSIAN_LANGUAGE_TOKEN_ID)
    }

}
