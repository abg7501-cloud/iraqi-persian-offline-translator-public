package com.iraqipersian.translator

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Validates the checked-in reference fixture and encoder framing.
 *
 * This is deliberately not called tokenizer parity: it does not run the Kotlin
 * BPE implementation against the upstream tokenizer.json. That remains a gate.
 */
class Small100GoldenVectorFixtureTest {
    @Test
    fun checkedInVectorsHaveConsistentLanguagesEosAndEncoderPrefix() {
        val stream = javaClass.classLoader!!.getResourceAsStream(
            "small100/small100-tokenizer-golden-vectors.json"
        ) ?: error("Upstream tokenizer golden-vector fixture is missing")
        val root = stream.bufferedReader(Charsets.UTF_8).use {
            JsonParser.parseReader(it).asJsonObject
        }

        assertEquals(1, root.get("schema_version").asInt)
        assertEquals(128006, root.getAsJsonObject("language_ids").get("ar").asInt)
        assertEquals(128025, root.getAsJsonObject("language_ids").get("fa").asInt)
        val eos = root.get("eos_id").asInt
        val vectors = root.getAsJsonArray("vectors")
        assertEquals(8, vectors.size())

        vectors.forEach { element ->
            val vector = element.asJsonObject
            val source = vector.get("source_language").asString
            val target = vector.get("target_language").asString
            assertTrueLanguagePair(source, target)

            val tokenIds = vector.getAsJsonArray("tokenizer_ids").map { it.asLong }
            val encoderIds = vector.getAsJsonArray("encoder_input_ids").map { it.asLong }
            val expectedPrefix = if (target == "ar") 128006L else 128025L
            assertEquals(eos.toLong(), tokenIds.last())
            assertEquals(expectedPrefix, encoderIds.first())
            assertEquals(tokenIds, encoderIds.drop(1))
            assertFalse(vector.get("decoded_text").asString.isBlank())
        }
    }

    private fun assertTrueLanguagePair(source: String, target: String) {
        assertEquals(true, source in setOf("ar", "fa"))
        assertEquals(true, target in setOf("ar", "fa"))
        assertEquals(true, source != target)
    }
}
