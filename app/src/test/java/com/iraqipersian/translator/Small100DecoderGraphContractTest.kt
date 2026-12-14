package com.iraqipersian.translator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class Small100DecoderGraphContractTest {
    @Test
    fun declaresFourCacheTensorsPerLayer() {
        val inputs = Small100DecoderGraphContract.requiredInputNames()
        val outputs = Small100DecoderGraphContract.requiredOutputNames()
        assertEquals(16, inputs.size)
        assertEquals(13, outputs.size)
        assertEquals(true, "past_key_values.2.encoder.value" in inputs)
        assertEquals(true, "present.2.decoder.key" in outputs)
    }

    @Test
    fun acceptsGraphWithAllRequiredNames() {
        Small100DecoderGraphContract.validate(
            Small100DecoderGraphContract.requiredInputNames(),
            Small100DecoderGraphContract.requiredOutputNames()
        )
    }

    @Test
    fun rejectsUnexpectedInputBecauseItWouldRequireAnUnmodelledTensor() {
        val inputs = Small100DecoderGraphContract.requiredInputNames() + "cache_position"
        assertThrows(IllegalArgumentException::class.java) {
            Small100DecoderGraphContract.validate(
                inputs,
                Small100DecoderGraphContract.requiredOutputNames()
            )
        }
    }

    @Test
    fun rejectsUnexpectedOutputBecauseItIsOutsideThePinnedGraphContract() {
        val outputs = Small100DecoderGraphContract.requiredOutputNames() + "extra_output"
        assertThrows(IllegalArgumentException::class.java) {
            Small100DecoderGraphContract.validate(
                Small100DecoderGraphContract.requiredInputNames(),
                outputs
            )
        }
    }

    @Test
    fun rejectsMissingDecoderCacheInput() {
        val inputs = Small100DecoderGraphContract.requiredInputNames() - "past_key_values.1.decoder.key"
        assertThrows(IllegalArgumentException::class.java) {
            Small100DecoderGraphContract.validate(
                inputs,
                Small100DecoderGraphContract.requiredOutputNames()
            )
        }
    }

    @Test
    fun rejectsMissingCacheOutput() {
        val outputs = Small100DecoderGraphContract.requiredOutputNames() - "present.0.encoder.value"
        assertThrows(IllegalArgumentException::class.java) {
            Small100DecoderGraphContract.validate(
                Small100DecoderGraphContract.requiredInputNames(),
                outputs
            )
        }
    }

    @Test
    fun rejectsMissingLogitsOutput() {
        val outputs = Small100DecoderGraphContract.requiredOutputNames() - "logits"
        assertThrows(IllegalArgumentException::class.java) {
            Small100DecoderGraphContract.validate(
                Small100DecoderGraphContract.requiredInputNames(),
                outputs
            )
        }
    }
}
