package com.iraqipersian.translator

import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer
import com.google.gson.JsonParser
import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Verifies the tokenizer actually used by Small100OnnxTranslator.
 *
 * CI downloads tokenizer.json from the immutable upstream revision and sets
 * SMALL100_TOKENIZER_JSON. The same DJL Hugging Face tokenizer adapter used
 * by the production ONNX translator is compared with checked-in upstream
 * token-ID and decoded-text vectors in both language directions.
 *
 * Small100Tokenizer is a separate pure-JVM BPE experiment and is not the
 * production tokenizer; it must not be used by the ONNX translator unless
 * it independently passes its own parity suite.
 */
class Small100TokenizerParityTest {
    @Test
    fun productionDjlTokenizerMatchesPinnedUpstreamArabicAndPersianVectors() {
        val tokenizerPath = System.getenv("SMALL100_TOKENIZER_JSON")
            ?: error("CI must provide SMALL100_TOKENIZER_JSON from the pinned upstream revision")
        val tokenizerFile = File(tokenizerPath)
        check(tokenizerFile.isFile) { "Pinned upstream tokenizer.json is missing: $tokenizerPath" }

        val fixtureStream = javaClass.classLoader!!.getResourceAsStream(
            "small100/small100-tokenizer-golden-vectors.json"
        ) ?: error("Upstream tokenizer golden-vector fixture is missing")
        val fixture = fixtureStream.bufferedReader(Charsets.UTF_8).use {
            JsonParser.parseReader(it).asJsonObject
        }
        val vectors = fixture.getAsJsonArray("vectors")
        require(vectors.size() == 8) { "Expected the reviewed eight-case bilingual fixture" }

        val tokenizer = HuggingFaceTokenizer.newInstance(tokenizerFile.inputStream(), null)
        try {
            vectors.forEach { element ->
                val vector = element.asJsonObject
                val id = vector.get("id").asString
                val text = vector.get("text").asString
                val expectedIds = vector.getAsJsonArray("tokenizer_ids")
                    .map { it.asLong }.toLongArray()
                val expectedDecoded = vector.get("decoded_text").asString

                val actualIds = tokenizer.encode(text).ids
                assertArrayEquals(
                    "$id: expected ${expectedIds.contentToString()}, got ${actualIds.contentToString()}",
                    expectedIds,
                    actualIds
                )
                assertEquals(
                    "$id: decoded text differs from upstream reference",
                    expectedDecoded,
                    tokenizer.decode(expectedIds, true)
                )
            }
        } finally {
            tokenizer.close()
        }
    }
}
