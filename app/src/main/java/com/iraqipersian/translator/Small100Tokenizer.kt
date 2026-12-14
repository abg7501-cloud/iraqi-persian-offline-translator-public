package com.iraqipersian.translator

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import java.io.File
import java.io.Reader

/**
 * Pure-JVM SentencePiece-BPE tokenizer for the pinned SMaLL-100 tokenizer.json.
 * It reads model vocabulary and merge ranks locally; no native tokenizer is used.
 * Exact parity with upstream token IDs remains a release gate.
 */
class Small100Tokenizer private constructor(
    private val vocab: Map<String, Int>,
    private val idToToken: Array<String?>,
    private val mergeRanks: Map<String, Int>,
    private val specialIds: Set<Int>,
    private val unknownId: Int
) {
    fun encode(text: String, maxSequenceLength: Int = Small100SequenceFraming.MAX_SEQUENCE_LENGTH): LongArray {
        require(text.isNotBlank()) { "Text to tokenize must not be blank" }
        require(maxSequenceLength in 2..Small100SequenceFraming.MAX_SEQUENCE_LENGTH)
        val normalized = normalizeInput(text)
        val ids = ArrayList<Long>()
        var previousWasUnknown = false

        normalized.trim().split(WHITESPACE).filter { it.isNotEmpty() }.forEach { word ->
            merge("$METASPACE$word").forEach { piece ->
                val id = vocab[piece]
                if (id == null) {
                    if (!previousWasUnknown) ids += unknownId.toLong()
                    previousWasUnknown = true
                } else {
                    ids += id.toLong()
                    previousWasUnknown = false
                }
            }
        }

        // The pinned tokenizer post-processor appends EOS.
        ids += Small100SequenceFraming.EOS_TOKEN_ID
        require(ids.size + 1 <= maxSequenceLength) {
            "Tokenized input exceeds the SMaLL-100 encoder sequence limit"
        }
        return ids.toLongArray()
    }

    fun decode(ids: LongArray): String {
        val text = StringBuilder()
        ids.forEach { value ->
            require(value >= 0 && value < idToToken.size.toLong()) {
                "Token ID is outside the SMaLL-100 vocabulary"
            }
            val id = value.toInt()
            if (id !in specialIds) text.append(idToToken[id] ?: UNKNOWN)
        }
        return text.toString().replace(METASPACE, " ").trim()
    }

    private fun merge(word: String): List<String> {
        val pieces = word.codePoints().toArray()
            .map { String(Character.toChars(it)) }
            .toMutableList()
        while (pieces.size > 1) {
            var bestAt = -1
            var bestRank = Int.MAX_VALUE
            for (i in 0 until pieces.lastIndex) {
                val rank = mergeRanks[pairKey(pieces[i], pieces[i + 1])]
                if (rank != null && rank < bestRank) {
                    bestAt = i
                    bestRank = rank
                }
            }
            if (bestAt < 0) break
            pieces[bestAt] = pieces[bestAt] + pieces[bestAt + 1]
            pieces.removeAt(bestAt + 1)
        }
        return pieces
    }

    companion object {
        private const val METASPACE = "▁"
        private const val UNKNOWN = "<unk>"
        private val WHITESPACE = Regex("[\\s\\p{Z}]+")
        private val PUNCTUATION_NORMALIZATION = mapOf(
            "，" to ",", "？" to "?", "！" to "!", "：" to ":",
            "；" to ";", "（" to "(", "）" to ")", "％" to "%", "　" to " "
        )

        internal fun normalizeInput(text: String): String = buildString {
            text.forEach { character ->
                append(PUNCTUATION_NORMALIZATION[character.toString()] ?: character)
            }
        }

        fun open(file: File): Small100Tokenizer {
            require(file.isFile) { "SMaLL-100 tokenizer.json is missing" }
            return file.reader(Charsets.UTF_8).use(::fromReader)
        }

        internal fun fromReader(reader: Reader): Small100Tokenizer {
            val root = JsonParser.parseReader(reader).asJsonObject
            val model = root.getAsJsonObject("model")
                ?: error("Tokenizer model section is missing")
            require(model.get("type")?.asString == "BPE") {
                "Expected the pinned SMaLL-100 BPE tokenizer"
            }

            val rawVocab = model.getAsJsonObject("vocab")
                ?: error("Tokenizer vocabulary is missing")
            val vocab = LinkedHashMap<String, Int>(rawVocab.size())
            var maxId = -1
            val seenIds = HashSet<Int>(rawVocab.size())
            rawVocab.entrySet().forEach { (token, value) ->
                val id = value.asInt
                require(id >= 0 && id < Small100SequenceFraming.VOCABULARY_SIZE)
                require(seenIds.add(id)) { "Duplicate vocabulary ID: $id" }
                require(vocab.put(token, id) == null) { "Duplicate vocabulary token" }
                maxId = maxOf(maxId, id)
            }
            val unknownId = vocab[UNKNOWN] ?: error("Unknown token is missing")
            require(unknownId == Small100SequenceFraming.UNK_TOKEN_ID.toInt()) {
                "Unknown-token ID does not match the pinned SMaLL-100 contract"
            }

            val rawMerges = model.getAsJsonArray("merges")
                ?: error("BPE merge list is missing")
            val ranks = HashMap<String, Int>(rawMerges.size())
            rawMerges.forEachIndexed { rank, entry ->
                val (left, right) = parseMerge(entry)
                require(vocab.containsKey(left + right)) {
                    "BPE merge result is missing from the vocabulary: $left$right"
                }
                require(ranks.put(pairKey(left, right), rank) == null) {
                    "Duplicate BPE merge"
                }
            }

            require(hasMetaspace(root.get("pre_tokenizer"))) {
                "Expected a Metaspace pre-tokenizer"
            }

            val special = mutableSetOf(
                Small100SequenceFraming.EOS_TOKEN_ID.toInt(),
                Small100SequenceFraming.PAD_TOKEN_ID.toInt(),
                Small100SequenceFraming.UNK_TOKEN_ID.toInt()
            )
            root.getAsJsonArray("added_tokens")?.forEach { item ->
                val token = item.asJsonObject
                if (token.get("special")?.asBoolean == true) {
                    special += token.get("id").asInt
                }
            }

            val reverse = arrayOfNulls<String>(maxId + 1)
            vocab.forEach { (token, id) -> reverse[id] = token }
            return Small100Tokenizer(vocab, reverse, ranks, special, unknownId)
        }

        private fun parseMerge(entry: JsonElement): Pair<String, String> {
            if (entry.isJsonPrimitive && entry.asJsonPrimitive.isString) {
                val value = entry.asString
                val split = value.indexOf(' ')
                require(split > 0 && split < value.lastIndex) { "Invalid BPE merge" }
                return value.substring(0, split) to value.substring(split + 1)
            }
            if (entry.isJsonArray) {
                val pair = entry.asJsonArray
                require(pair.size() == 2) { "Invalid BPE merge pair" }
                return pair[0].asString to pair[1].asString
            }
            error("Unsupported BPE merge representation")
        }

        private fun hasMetaspace(element: JsonElement?): Boolean {
            if (element == null || element.isJsonNull) return false
            if (element.isJsonArray) return element.asJsonArray.any(::hasMetaspace)
            if (!element.isJsonObject) return false
            val obj = element.asJsonObject
            if (obj.get("type")?.asString == "Metaspace") {
                return obj.get("replacement")?.asString == METASPACE
            }
            return obj.getAsJsonArray("pretokenizers")?.any(::hasMetaspace) == true
        }

        private fun pairKey(left: String, right: String) = "$left\u0000$right"
    }
}
