package com.iraqipersian.translator

import org.junit.Assert.assertThrows
import org.junit.Test

class Small100TensorContractTest {
    private fun tensor(name: String, type: String, vararg shape: Long) =
        Small100TensorContract.Tensor(name, type, shape.toList())

    private fun encoderInputs() = mapOf(
        "input_ids" to tensor("input_ids", "INT64", 1, -1),
        "attention_mask" to tensor("attention_mask", "INT64", 1, -1)
    )

    private fun encoderOutputs() = mapOf(
        "hidden" to tensor("hidden", "FLOAT", 1, -1, 1024)
    )

    private fun decoderInputs(): Map<String, Small100TensorContract.Tensor> = buildMap {
        put("input_ids", tensor("input_ids", "INT64", 1, 1))
        put("encoder_hidden_states", tensor("encoder_hidden_states", "FLOAT", 1, -1, 1024))
        put("encoder_attention_mask", tensor("encoder_attention_mask", "INT64", 1, -1))
        put("use_cache_branch", tensor("use_cache_branch", "BOOL", 1))
        for (layer in 0 until Small100DecoderGraphContract.LAYER_COUNT) {
            for (kind in listOf("decoder", "encoder")) {
                for (kv in listOf("key", "value")) {
                    val name = "past_key_values.$layer.$kind.$kv"
                    put(name, tensor(name, "FLOAT", 1, 16, -1, 64))
                }
            }
        }
    }

    private fun decoderOutputs(): Map<String, Small100TensorContract.Tensor> = buildMap {
        put("logits", tensor("logits", "FLOAT", 1, 1, 128112))
        for (layer in 0 until Small100DecoderGraphContract.LAYER_COUNT) {
            for (kind in listOf("decoder", "encoder")) {
                for (kv in listOf("key", "value")) {
                    val name = "present.$layer.$kind.$kv"
                    put(name, tensor(name, "FLOAT", 1, 16, -1, 64))
                }
            }
        }
    }

    @Test
    fun acceptsPinnedEncoderAndDecoderTensorShapes() {
        Small100TensorContract.validateEncoderMetadata(encoderInputs(), encoderOutputs())
        Small100TensorContract.validateDecoderMetadata(decoderInputs(), decoderOutputs())
    }

    @Test
    fun rejectsEncoderInputsWithWrongElementType() {
        val inputs = encoderInputs().toMutableMap()
        inputs["input_ids"] = tensor("input_ids", "INT32", 1, -1)
        assertThrows(IllegalArgumentException::class.java) {
            Small100TensorContract.validateEncoderMetadata(inputs, encoderOutputs())
        }
    }

    @Test
    fun rejectsDecoderCacheWithWrongHeadCount() {
        val inputs = decoderInputs().toMutableMap()
        inputs["past_key_values.0.decoder.key"] =
            tensor("past_key_values.0.decoder.key", "FLOAT", 1, 8, -1, 64)
        assertThrows(IllegalArgumentException::class.java) {
            Small100TensorContract.validateDecoderMetadata(inputs, decoderOutputs())
        }
    }

    @Test
    fun rejectsDecoderLogitsWithWrongVocabularySize() {
        val outputs = decoderOutputs().toMutableMap()
        outputs["logits"] = tensor("logits", "FLOAT", 1, 1, 128000)
        assertThrows(IllegalArgumentException::class.java) {
            Small100TensorContract.validateDecoderMetadata(decoderInputs(), outputs)
        }
    }

    @Test
    fun rejectsMissingDecoderCacheTensor() {
        val inputs = decoderInputs().toMutableMap()
        inputs.remove("past_key_values.2.encoder.value")
        assertThrows(IllegalArgumentException::class.java) {
            Small100TensorContract.validateDecoderMetadata(inputs, decoderOutputs())
        }
    }
}
