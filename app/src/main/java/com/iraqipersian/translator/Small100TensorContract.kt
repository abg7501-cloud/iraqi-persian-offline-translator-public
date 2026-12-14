package com.iraqipersian.translator

import ai.onnxruntime.NodeInfo
import ai.onnxruntime.TensorInfo

/**
 * Runtime tensor contract for the pinned SMaLL-100 ONNX export.
 * Dynamic dimensions are accepted; fixed architecture dimensions are checked.
 */
internal object Small100TensorContract {
    private const val VOCAB_SIZE = 128112L
    private const val HEADS = 16L
    private const val HEAD_DIM = 64L

    data class Tensor(val name: String, val type: String, val shape: List<Long>)

    fun validateEncoder(inputs: Map<String, NodeInfo>, outputs: Map<String, NodeInfo>) =
        validateEncoderMetadata(tensors(inputs), tensors(outputs))

    fun validateDecoder(inputs: Map<String, NodeInfo>, outputs: Map<String, NodeInfo>) =
        validateDecoderMetadata(tensors(inputs), tensors(outputs))

    internal fun validateEncoderMetadata(inputs: Map<String, Tensor>, outputs: Map<String, Tensor>) {
        require(inputs.keys == setOf("input_ids", "attention_mask")) {
            "Unexpected SMaLL-100 encoder inputs: ${inputs.keys}"
        }
        require(outputs.size == 1) {
            "Expected one SMaLL-100 encoder output, got: ${outputs.keys}"
        }
        requireTensor(inputs.getValue("input_ids"), "INT64", 2)
        requireTensor(inputs.getValue("attention_mask"), "INT64", 2)
        requireTensor(outputs.values.single(), "FLOAT", 3)
        requireBatchOne(inputs.getValue("input_ids"))
        requireBatchOne(inputs.getValue("attention_mask"))
        requireBatchOne(outputs.values.single())
    }

    internal fun validateDecoderMetadata(inputs: Map<String, Tensor>, outputs: Map<String, Tensor>) {
        Small100DecoderGraphContract.validate(inputs.keys, outputs.keys)
        requireTensor(inputs.getValue("input_ids"), "INT64", 2)
        requireTensor(inputs.getValue("encoder_hidden_states"), "FLOAT", 3)
        requireTensor(inputs.getValue("encoder_attention_mask"), "INT64", 2)
        requireTensor(inputs.getValue("use_cache_branch"), "BOOL", 1)
        listOf("input_ids", "encoder_hidden_states", "encoder_attention_mask", "use_cache_branch")
            .forEach { requireBatchOne(inputs.getValue(it)) }

        for (layer in 0 until Small100DecoderGraphContract.LAYER_COUNT) {
            for (kind in listOf("decoder", "encoder")) {
                for (kv in listOf("key", "value")) {
                    val inputName = "past_key_values.$layer.$kind.$kv"
                    val outputName = "present.$layer.$kind.$kv"
                    requireCache(inputs.getValue(inputName))
                    requireCache(outputs.getValue(outputName))
                }
            }
        }
        val logits = outputs.getValue("logits")
        requireTensor(logits, "FLOAT", 3)
        requireBatchOne(logits)
        requireFixedDimension(logits, 2, VOCAB_SIZE)
    }

    private fun tensors(nodes: Map<String, NodeInfo>): Map<String, Tensor> =
        nodes.mapValues { (name, node) ->
            val info = node.info
            require(info is TensorInfo) { "ONNX node is not a tensor: $name" }
            Tensor(name, info.type.name, info.shape.toList())
        }

    private fun requireTensor(tensor: Tensor, expectedType: String, rank: Int) {
        require(tensor.type == expectedType) {
            "Unexpected ONNX tensor type for ${tensor.name}: expected $expectedType, got ${tensor.type}"
        }
        require(tensor.shape.size == rank) {
            "Unexpected ONNX tensor rank for ${tensor.name}: expected $rank, got ${tensor.shape.size}"
        }
        require(tensor.shape.all { it == -1L || it >= 0L }) {
            "Invalid ONNX tensor dimension for ${tensor.name}: ${tensor.shape}"
        }
    }

    private fun requireBatchOne(tensor: Tensor) = requireFixedDimension(tensor, 0, 1L)

    private fun requireCache(tensor: Tensor) {
        requireTensor(tensor, "FLOAT", 4)
        requireBatchOne(tensor)
        requireFixedDimension(tensor, 1, HEADS)
        requireFixedDimension(tensor, 3, HEAD_DIM)
    }

    private fun requireFixedDimension(tensor: Tensor, axis: Int, expected: Long) {
        val actual = tensor.shape[axis]
        require(actual == -1L || actual == expected) {
            "Unexpected dimension $axis for ${tensor.name}: expected $expected or dynamic, got $actual"
        }
    }
}
