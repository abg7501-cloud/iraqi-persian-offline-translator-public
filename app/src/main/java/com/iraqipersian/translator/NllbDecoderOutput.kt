package com.iraqipersian.translator

/**
 * Selects the final decoder position from the mobile graph's next_token
 * tensor. The first merged-decoder call contains [EOS, target-language],
 * so selecting position zero would discard the requested target prefix step.
 */
object NllbDecoderOutput {
    fun selectNextToken(tokenIds: LongArray): Long {
        require(tokenIds.isNotEmpty()) { "Decoder returned an empty next_token tensor" }
        return tokenIds.last()
    }
}
