package com.iraqipersian.translator

/**
 * Runtime graph contract for the pinned mobile ONNX package.
 * Names are checked against the actual ONNX sessions before translation.
 */
object NllbRuntimeContract {
    const val DECODER_GRAPH = "decoder.onnx"
    const val ENCODER_GRAPH = "encoder.onnx"
    const val DECODER_OUTPUT_NEXT_TOKEN = "next_token"
    const val DECODING_STRATEGY = "greedy"
    const val PAST_KEY_VALUES_INPUT_PREFIX = "past_key_values."
    const val DECODER_LAYERS = 12

    val decoderRequiredBaseInputNames: Set<String> = linkedSetOf(
        "input_ids",
        "encoder_hidden_states",
        "encoder_attention_mask",
        "use_cache_branch"
    )

    val requiredExternalFiles: Set<String> = linkedSetOf(
        "encoder.bin",
        "decoder.bin",
        "shared.bin"
    )

    val requiredDecoderCacheInputs: Set<String> = buildSet {
        for (layer in 0 until DECODER_LAYERS) {
            for (kind in listOf("decoder", "encoder")) {
                for (kv in listOf("key", "value")) {
                    add("$PAST_KEY_VALUES_INPUT_PREFIX$layer.$kind.$kv")
                }
            }
        }
    }

    val requiredDecoderCacheOutputs: Set<String> =
        requiredDecoderCacheInputs.mapTo(linkedSetOf()) { it.replace(PAST_KEY_VALUES_INPUT_PREFIX, "present.") }

    fun decoderInputsAreCompatible(actualNames: Set<String>): Boolean =
        actualNames.containsAll(decoderRequiredBaseInputNames + requiredDecoderCacheInputs)

    fun decoderOutputsAreCompatible(actualNames: Set<String>): Boolean =
        DECODER_OUTPUT_NEXT_TOKEN in actualNames &&
            actualNames.containsAll(requiredDecoderCacheOutputs)
}
