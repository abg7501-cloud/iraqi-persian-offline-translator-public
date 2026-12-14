package com.iraqipersian.translator

/**
 * Pure stopping policy for a future autoregressive NLLB decoder loop.
 *
 * [generatedTokenCount] includes the token just produced by the decoder.
 * This policy does not run ONNX, choose tokens, manage KV cache, or decode text.
 */
object NllbGenerationStopPolicy {
    /**
     * Returns true when the just-produced token is EOS or the output-token
     * budget has been reached.
     */
    fun shouldStop(
        nextTokenId: Long,
        generatedTokenCount: Int,
        maxNewTokens: Int,
        eosTokenId: Long = NllbSequenceFraming.EOS_TOKEN_ID,
        vocabularySize: Long = NllbSequenceFraming.VOCABULARY_SIZE
    ): Boolean {
        require(vocabularySize > 0L) { "Vocabulary size must be positive" }
        require(eosTokenId in 0 until vocabularySize) {
            "EOS token ID is outside the vocabulary"
        }
        require(nextTokenId in 0 until vocabularySize) {
            "Generated token ID is outside the vocabulary"
        }
        require(generatedTokenCount > 0) {
            "Generated token count must include at least the newly produced token"
        }
        require(maxNewTokens > 0) { "Maximum new-token count must be positive" }
        return nextTokenId == eosTokenId || generatedTokenCount >= maxNewTokens
    }
}
