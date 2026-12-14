package com.iraqipersian.translator

/**
 * Selects the next greedy token from a flattened decoder logits tensor.
 *
 * The input is expected to contain [sequenceLength, vocabularySize] values
 * for a single batch. Only the final sequence position is considered.
 * This helper is independent of ONNX Runtime and is not an inference engine.
 */
internal object Small100GreedyTokenSelector {
    fun selectLastToken(
        logits: FloatArray,
        sequenceLength: Int,
        vocabularySize: Int,
        forbiddenTokenIds: Set<Int> = emptySet()
    ): Int {
        require(sequenceLength > 0) { "Sequence length must be positive" }
        require(vocabularySize > 0) { "Vocabulary size must be positive" }
        require(logits.size.toLong() == sequenceLength.toLong() * vocabularySize.toLong()) {
            "Logits size does not match sequence and vocabulary dimensions"
        }
        forbiddenTokenIds.forEach { id ->
            require(id in 0 until vocabularySize) { "Forbidden token ID is outside vocabulary" }
        }
        require(Small100SequenceFraming.PAD_TOKEN_ID in 0 until vocabularySize.toLong()) {
            "Vocabulary does not contain the pinned SMaLL-100 pad token"
        }

        val offset = (sequenceLength - 1) * vocabularySize
        var bestId = -1
        var bestScore = Float.NEGATIVE_INFINITY
        for (tokenId in 0 until vocabularySize) {
            // The upstream SMaLL-100 decoder reference always suppresses PAD.
            if (tokenId == Small100SequenceFraming.PAD_TOKEN_ID.toInt() || tokenId in forbiddenTokenIds) continue
            val score = logits[offset + tokenId]
            if (!score.isFinite()) continue
            // Strict comparison makes ties deterministic: the lower token ID wins.
            if (bestId < 0 || score > bestScore) {
                bestId = tokenId
                bestScore = score
            }
        }
        require(bestId >= 0) { "No finite, selectable token exists at the final position" }
        return bestId
    }
}
