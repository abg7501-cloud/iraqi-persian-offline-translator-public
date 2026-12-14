package com.iraqipersian.translator

/**
 * NLLB language-token framing for the pinned tokenizer configuration.
 *
 * The pinned Xenova tokenizer_config.json sets legacy_behaviour=false:
 * both source inputs and target reference sequences use a language-token
 * prefix and EOS suffix. This helper only arranges IDs already produced or
 * resolved by a real tokenizer; it does not tokenize text or load tokenizer.json.
 */
object NllbSequenceFraming {
    const val TOKENIZER_SOURCE_REVISION = "261c31d1a5732c67cdd16d80e8d6088507c7ccea"
    const val LEGACY_BEHAVIOUR = false

    // Special-token IDs from the tokenizer vocabulary pinned by the candidate checksum.
    const val EOS_TOKEN_ID = 2L
    const val PAD_TOKEN_ID = 1L
    const val VOCABULARY_SIZE = 256206L
    const val MAX_SEQUENCE_LENGTH = 1024
    const val IRAQI_LANGUAGE_TOKEN_ID = 256003L // acm_Arab
    const val PERSIAN_LANGUAGE_TOKEN_ID = 256053L // pes_Arab

    fun sourceLanguageTokenId(iraqiToPersian: Boolean): Long =
        if (iraqiToPersian) IRAQI_LANGUAGE_TOKEN_ID else PERSIAN_LANGUAGE_TOKEN_ID

    fun targetLanguageTokenId(iraqiToPersian: Boolean): Long =
        if (iraqiToPersian) PERSIAN_LANGUAGE_TOKEN_ID else IRAQI_LANGUAGE_TOKEN_ID

    /** Initial decoder token is the requested target-language token for NLLB generation. */
    fun decoderStartTokenIdForDirection(iraqiToPersian: Boolean): Long =
        targetLanguageTokenId(iraqiToPersian)

    /** Frames already-tokenized source content using the correct language ID for the direction. */
    fun frameSourceForDirection(
        contentTokenIds: List<Long>,
        iraqiToPersian: Boolean
    ): List<Long> = frameSource(
        contentTokenIds,
        sourceLanguageTokenId(iraqiToPersian),
        EOS_TOKEN_ID
    )

    /** Frames an already-tokenized target reference using the opposite language ID. */
    fun frameTargetReferenceForDirection(
        contentTokenIds: List<Long>,
        iraqiToPersian: Boolean
    ): List<Long> = frameTargetReference(
        contentTokenIds,
        targetLanguageTokenId(iraqiToPersian),
        EOS_TOKEN_ID
    )

    fun frameSource(
        contentTokenIds: List<Long>,
        sourceLanguageTokenId: Long,
        eosTokenId: Long
    ): List<Long> = prefixAndEos(contentTokenIds, sourceLanguageTokenId, eosTokenId)

    fun frameTargetReference(
        contentTokenIds: List<Long>,
        targetLanguageTokenId: Long,
        eosTokenId: Long
    ): List<Long> = prefixAndEos(contentTokenIds, targetLanguageTokenId, eosTokenId)

    private fun prefixAndEos(
        contentTokenIds: List<Long>,
        languageTokenId: Long,
        eosTokenId: Long
    ): List<Long> {
        require(languageTokenId in 0 until VOCABULARY_SIZE) {
            "Language token ID is outside the vocabulary"
        }
        require(eosTokenId in 0 until VOCABULARY_SIZE) {
            "EOS token ID is outside the vocabulary"
        }
        require(contentTokenIds.all { it in 0 until VOCABULARY_SIZE }) {
            "Content token ID is outside the vocabulary"
        }
        require(contentTokenIds.size + 2 <= MAX_SEQUENCE_LENGTH) {
            "Framed sequence exceeds the pinned tokenizer maximum length"
        }
        return buildList(contentTokenIds.size + 2) {
            add(languageTokenId)
            addAll(contentTokenIds)
            add(eosTokenId)
        }
    }
}
