package com.iraqipersian.translator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NllbRuntimeContractTest {
    @Test
    fun acceptsDocumentedDecoderBaseInputsAndKvCacheInputs() {
        val inputs = NllbRuntimeContract.decoderRequiredBaseInputNames +
            NllbRuntimeContract.requiredDecoderCacheInputs
        assertTrue(NllbRuntimeContract.decoderInputsAreCompatible(inputs))
    }

    @Test
    fun rejectsMissingDecoderBaseInput() {
        val inputs = NllbRuntimeContract.decoderRequiredBaseInputNames -
            "encoder_attention_mask" + NllbRuntimeContract.requiredDecoderCacheInputs
        assertFalse(NllbRuntimeContract.decoderInputsAreCompatible(inputs))
    }

    @Test
    fun rejectsMissingKvCacheInputs() {
        assertFalse(
            NllbRuntimeContract.decoderInputsAreCompatible(
                NllbRuntimeContract.decoderRequiredBaseInputNames
            )
        )
    }

    @Test
    fun requiresEveryDecoderCacheInputAndOutput() {
        assertEquals(48, NllbRuntimeContract.requiredDecoderCacheInputs.size)
        assertEquals(48, NllbRuntimeContract.requiredDecoderCacheOutputs.size)
        assertTrue(
            NllbRuntimeContract.decoderOutputsAreCompatible(
                NllbRuntimeContract.requiredDecoderCacheOutputs + "next_token"
            )
        )
        assertFalse(
            NllbRuntimeContract.decoderOutputsAreCompatible(
                NllbRuntimeContract.requiredDecoderCacheOutputs - "present.0.decoder.key" + "next_token"
            )
        )
    }

    @Test
    fun recordsExpectedLanguageCodesAndExternalFiles() {
        assertTrue(NllbRuntimeContract.requiredExternalFiles.contains("shared.bin"))
        assertTrue(NllbRuntimeContract.requiredExternalFiles.contains("encoder.bin"))
        assertTrue(NllbRuntimeContract.requiredExternalFiles.contains("decoder.bin"))
        assertTrue(NllbCandidatePackage.IRAQI_LANGUAGE_CODE == "acm_Arab")
        assertTrue(NllbCandidatePackage.PERSIAN_LANGUAGE_CODE == "pes_Arab")
    }
}
