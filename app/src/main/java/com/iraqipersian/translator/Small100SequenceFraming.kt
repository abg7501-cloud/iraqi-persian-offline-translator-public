package com.iraqipersian.translator

/**
 * SMaLL-100 language-token and sequence contract for the pinned ONNX export.
 *
 * Unlike NLLB, SMaLL-100 prepends the TARGET language token to the source
 * encoder sequence. The tokenizer.json is expected to append EOS itself.
 * This helper only frames IDs returned by that tokenizer; it does not tokenize.
 */
object Small100SequenceFraming {
    const val TOKENIZER_REPOSITORY = "casawolice/small100-onnx"
    const val TOKENIZER_REVISION = "a0d8498bbf489866eeff5e53b53f6997d2b299db"
    const val EOS_TOKEN_ID = 2L
    const val PAD_TOKEN_ID = 1L
    const val UNK_TOKEN_ID = 3L
    const val DECODER_START_TOKEN_ID = 2L
    const val VOCABULARY_SIZE = 128112L
    const val MAX_SEQUENCE_LENGTH = 1024
    const val IRAQI_LANGUAGE_CODE = "ar"
    const val PERSIAN_LANGUAGE_CODE = "fa"
    const val IRAQI_LANGUAGE_TOKEN_ID = 128006L
    const val PERSIAN_LANGUAGE_TOKEN_ID = 128025L

    fun targetLanguageCode(iraqiToPersian: Boolean): String =
        if (iraqiToPersian) PERSIAN_LANGUAGE_CODE else IRAQI_LANGUAGE_CODE

    fun targetLanguageTokenId(iraqiToPersian: Boolean): Long =
        if (iraqiToPersian) PERSIAN_LANGUAGE_TOKEN_ID else IRAQI_LANGUAGE_TOKEN_ID

    /**
     * Adds the target-language token before tokenizer-produced IDs.
     * tokenizerTokenIds must already include the trailing EOS token.
     */
    fun frameEncoderInput(
        tokenizerTokenIds: LongArray,
        iraqiToPersian: Boolean,
        maxSequenceLength: Int = MAX_SEQUENCE_LENGTH
    ): LongArray {
        require(maxSequenceLength > 1) { "Maximum sequence length must exceed one" }
        require(maxSequenceLength <= MAX_SEQUENCE_LENGTH) {
            "Maximum sequence length exceeds the pinned SMaLL-100 limit"
        }
        require(tokenizerTokenIds.isNotEmpty()) { "Tokenizer output must not be empty" }
        require(tokenizerTokenIds.last() == EOS_TOKEN_ID) {
            "Tokenizer output must end with the SMaLL-100 EOS token"
        }
        require(tokenizerTokenIds.all { it in 0 until VOCABULARY_SIZE }) {
            "Tokenizer returned an ID outside the SMaLL-100 vocabulary"
        }
        require(tokenizerTokenIds.size + 1 <= maxSequenceLength) {
            "Input exceeds the maximum SMaLL-100 encoder sequence length"
        }
        return LongArray(tokenizerTokenIds.size + 1).also { result ->
            result[0] = targetLanguageTokenId(iraqiToPersian)
            tokenizerTokenIds.copyInto(result, destinationOffset = 1)
        }
    }
}
