package com.iraqipersian.translator

import java.io.StringReader
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class Small100TokenizerTest {
    private val tokenizerJson = """
        {
          "model": {
            "type": "BPE",
            "vocab": {
              "<unk>": 3,
              "▁": 4,
              "h": 5,
              "i": 6,
              "▁h": 7,
              "▁hi": 8
            },
            "merges": ["▁ h", "▁h i"]
          },
          "pre_tokenizer": {
            "type": "Metaspace",
            "replacement": "▁",
            "prepend_scheme": "always"
          },
          "added_tokens": [
            {"id": 1, "content": "<pad>", "special": true},
            {"id": 2, "content": "</s>", "special": true},
            {"id": 3, "content": "<unk>", "special": true}
          ]
        }
    """.trimIndent()

    private fun tokenizer(): Small100Tokenizer =
        Small100Tokenizer.fromReader(StringReader(tokenizerJson))

    @Test
    fun appliesBpeMergesInRankOrderAndAppendsEos() {
        assertArrayEquals(longArrayOf(8L, 2L), tokenizer().encode("hi"))
    }

    @Test
    fun tokenizerOutputFramesTargetLanguageBeforeSingleTrailingEos() {
        val tokenIds = tokenizer().encode("hi")
        assertArrayEquals(
            longArrayOf(128025L, 8L, 2L),
            Small100SequenceFraming.frameEncoderInput(tokenIds, iraqiToPersian = true)
        )
    }

    @Test
    fun normalizesFullWidthTextAndSplitsWhitespace() {
        val tokenizer = tokenizer()
        assertArrayEquals(longArrayOf(8L, 8L, 2L), tokenizer.encode("hi　hi"))
    }

    @Test
    fun normalizesFullWidthPunctuationWithoutBroadUnicodeFolding() {
        assertEquals("hi,?", Small100Tokenizer.normalizeInput("hi，？"))
        assertEquals("Ａ", Small100Tokenizer.normalizeInput("Ａ"))
    }

    @Test
    fun decodesTokensAndSkipsSpecialIds() {
        assertEquals("hi", tokenizer().decode(longArrayOf(8L, 2L)))
    }

    @Test
    fun fusesAdjacentUnknownPieces() {
        val tokenizer = tokenizer()
        assertArrayEquals(longArrayOf(4L, 3L, 2L), tokenizer.encode("zz"))
    }

    @Test
    fun rejectsDuplicateVocabularyIds() {
        val invalid = tokenizerJson.replace("\"i\": 6", "\"i\": 5")
        assertThrows(IllegalArgumentException::class.java) {
            Small100Tokenizer.fromReader(StringReader(invalid))
        }
    }

    @Test
    fun rejectsUnknownTokenIdThatConflictsWithModelContract() {
        val invalid = tokenizerJson.replace("\"<unk>\": 3", "\"<unk>\": 9")
        assertThrows(IllegalArgumentException::class.java) {
            Small100Tokenizer.fromReader(StringReader(invalid))
        }
    }

    @Test
    fun rejectsMergeWhoseResultIsNotInVocabulary() {
        val invalid = tokenizerJson.replace("\"▁hi\": 8", "\"▁hix\": 8")
        assertThrows(IllegalArgumentException::class.java) {
            Small100Tokenizer.fromReader(StringReader(invalid))
        }
    }

    @Test
    fun rejectsNonBpeTokenizer() {
        val invalid = tokenizerJson.replace("\"type\": \"BPE\"", "\"type\": \"WordPiece\"")
        assertThrows(IllegalArgumentException::class.java) {
            Small100Tokenizer.fromReader(StringReader(invalid))
        }
    }

    @Test
    fun rejectsMissingMetaspacePreTokenizer() {
        val invalid = tokenizerJson.replace("\"type\": \"Metaspace\"", "\"type\": \"Whitespace\"")
        assertThrows(IllegalArgumentException::class.java) {
            Small100Tokenizer.fromReader(StringReader(invalid))
        }
    }

    @Test
    fun rejectsOverlongInputInsteadOfSilentlyTruncating() {
        assertThrows(IllegalArgumentException::class.java) {
            tokenizer().encode("hi hi", maxSequenceLength = 3)
        }
    }

    @Test
    fun splitsUnicodeSpaceSeparatorsLikeTheDartReference() {
        assertArrayEquals(longArrayOf(8L, 8L, 2L), tokenizer().encode("hi\u00A0hi"))
    }

}
