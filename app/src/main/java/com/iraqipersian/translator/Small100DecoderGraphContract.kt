package com.iraqipersian.translator

/**
 * Name-level contract for the pinned SMaLL-100 merged decoder ONNX graph.
 *
 * This validates graph metadata only. It does not construct tensors, run the
 * graph, or prove that tensor types/shapes and cache semantics are compatible.
 */
internal object Small100DecoderGraphContract {
    const val LAYER_COUNT = 3

    private val fixedInputs = setOf(
        "input_ids",
        "encoder_hidden_states",
        "encoder_attention_mask",
        "use_cache_branch"
    )

    fun requiredInputNames(): Set<String> = buildSet {
        addAll(fixedInputs)
        for (layer in 0 until LAYER_COUNT) {
            add(cacheName("past_key_values", layer, "decoder", "key"))
            add(cacheName("past_key_values", layer, "decoder", "value"))
            add(cacheName("past_key_values", layer, "encoder", "key"))
            add(cacheName("past_key_values", layer, "encoder", "value"))
        }
    }

    fun requiredOutputNames(): Set<String> = buildSet {
        add("logits")
        for (layer in 0 until LAYER_COUNT) {
            add(cacheName("present", layer, "decoder", "key"))
            add(cacheName("present", layer, "decoder", "value"))
            add(cacheName("present", layer, "encoder", "key"))
            add(cacheName("present", layer, "encoder", "value"))
        }
    }

    fun validate(inputNames: Set<String>, outputNames: Set<String>) {
        val expectedInputs = requiredInputNames()
        val expectedOutputs = requiredOutputNames()
        val missingInputs = expectedInputs - inputNames
        val unexpectedInputs = inputNames - expectedInputs
        val missingOutputs = expectedOutputs - outputNames
        val unexpectedOutputs = outputNames - expectedOutputs
        require(missingInputs.isEmpty()) {
            "SMaLL-100 decoder is missing required inputs: ${missingInputs.sorted().joinToString()}"
        }
        require(unexpectedInputs.isEmpty()) {
            "SMaLL-100 decoder has unexpected inputs: ${unexpectedInputs.sorted().joinToString()}"
        }
        require(missingOutputs.isEmpty()) {
            "SMaLL-100 decoder is missing required outputs: ${missingOutputs.sorted().joinToString()}"
        }
        require(unexpectedOutputs.isEmpty()) {
            "SMaLL-100 decoder has unexpected outputs: ${unexpectedOutputs.sorted().joinToString()}"
        }
    }

    private fun cacheName(prefix: String, layer: Int, block: String, tensor: String) =
        "$prefix.$layer.$block.$tensor"
}
