package com.iraqipersian.translator

/**
 * Builds a single-example encoder input row after a real tokenizer has produced
 * and NLLB framing has added the language and EOS tokens.
 *
 * This is tensor-input preparation only. It does not tokenize text, create an
 * ONNX tensor, or execute the encoder.
 */
data class NllbEncoderInput(
    val inputIds: LongArray,
    val attentionMask: LongArray
)

object NllbEncoderInputBuilder {
    /**
     * Frames already-tokenized source content for the selected direction and
     * builds its padded encoder row. Content IDs must come from the real
     * tokenizer; this helper does not tokenize text.
     */
    fun buildSourceForDirection(
        contentTokenIds: List<Long>,
        iraqiToPersian: Boolean,
        maxSequenceLength: Int = NllbSequenceFraming.MAX_SEQUENCE_LENGTH
    ): NllbEncoderInput {
        val framed = NllbSequenceFraming.frameSourceForDirection(
            contentTokenIds,
            iraqiToPersian
        )
        return build(framed, maxSequenceLength)
    }

    fun build(
        framedTokenIds: List<Long>,
        maxSequenceLength: Int,
        padTokenId: Long = NllbSequenceFraming.PAD_TOKEN_ID,
        vocabularySize: Long = NllbSequenceFraming.VOCABULARY_SIZE
    ): NllbEncoderInput {
        require(maxSequenceLength > 0) { "Maximum sequence length must be positive" }
        require(maxSequenceLength <= NllbSequenceFraming.MAX_SEQUENCE_LENGTH) {
            "Maximum sequence length exceeds the pinned tokenizer limit"
        }
        require(vocabularySize > 0L) { "Vocabulary size must be positive" }
        require(padTokenId in 0 until vocabularySize) { "PAD token ID is outside the vocabulary" }
        require(framedTokenIds.isNotEmpty()) { "Framed input must not be empty" }
        require(framedTokenIds.all { it in 0 until vocabularySize }) {
            "Token ID is outside the vocabulary"
        }
        require(framedTokenIds.size <= maxSequenceLength) {
            "Input exceeds maximum sequence length"
        }

        val inputIds = LongArray(maxSequenceLength) { padTokenId }
        val attentionMask = LongArray(maxSequenceLength)
        framedTokenIds.forEachIndexed { index, tokenId ->
            inputIds[index] = tokenId
            attentionMask[index] = 1L
        }
        return NllbEncoderInput(inputIds, attentionMask)
    }
}
