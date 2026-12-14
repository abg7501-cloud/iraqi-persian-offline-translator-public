package com.iraqipersian.translator

import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer
import java.io.File

/**
 * Adapter around DJL's Hugging Face tokenizer for the pinned SMaLL-100 tokenizer.json.
 *
 * The upstream Android reference uses DJL 0.30.0 for this exact file format.
 * This adapter is intentionally not wired into the Activity until real ar/fa
 * golden-vector tests and end-to-end ONNX validation pass.
 */
class Small100DjlTokenizer private constructor(
    private val tokenizer: HuggingFaceTokenizer
) : AutoCloseable {

    /** Returns the IDs emitted by tokenizer.json, including its configured EOS post-processor. */
    fun encode(text: String): LongArray {
        require(text.isNotBlank()) { "Text to tokenize must not be blank" }
        return tokenizer.encode(text).ids
    }

    /** Decodes model output while skipping configured special tokens. */
    fun decode(tokenIds: LongArray): String =
        tokenizer.decode(tokenIds, true)

    override fun close() {
        tokenizer.close()
    }

    companion object {
        fun open(tokenizerJson: File): Small100DjlTokenizer {
            require(tokenizerJson.isFile) {
                "SMaLL-100 tokenizer.json is missing: ${tokenizerJson.name}"
            }
            return Small100DjlTokenizer(
                HuggingFaceTokenizer.newInstance(tokenizerJson.inputStream(), null)
            )
        }
    }
}
