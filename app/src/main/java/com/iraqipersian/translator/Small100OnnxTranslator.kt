package com.iraqipersian.translator

import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer
import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.google.gson.JsonParser
import java.io.File
import java.nio.ByteBuffer
import java.nio.FloatBuffer
import java.nio.LongBuffer

/**
 * First Android CPU inference adapter for the pinned SMaLL-100 ONNX package.
 *
 * This class is deliberately not selected by MainActivity yet. It must pass
 * real-graph metadata checks, Arabic/Persian tokenizer golden vectors, and
 * on-device end-to-end tests before it can replace the phrasebook fallback.
 *
 * Cache tensors are copied out of each decoder result before that result is
 * closed. This avoids retaining every OrtSession.Result (and all its outputs)
 * for the full generation loop.
 */
internal class Small100OnnxTranslator private constructor(
    private val environment: OrtEnvironment,
    private val encoder: OrtSession,
    private val decoder: OrtSession,
    private val tokenizer: HuggingFaceTokenizer,
    private val languageIds: Map<String, Long>
) : AutoCloseable {

    fun translate(text: String, iraqiToPersian: Boolean, maxNewTokens: Int = DEFAULT_MAX_NEW_TOKENS): String {
        require(text.isNotBlank()) { "Text to translate must not be blank" }
        require(maxNewTokens in 1..MAX_ALLOWED_NEW_TOKENS) { "Invalid generation length" }

        val targetLanguage = if (iraqiToPersian) "fa" else "ar"
        val targetLanguageId = languageIds[targetLanguage]
            ?: error("The model package does not contain language '$targetLanguage'")

        val tokenized = tokenizer.encode(text).ids
        require(tokenized.isNotEmpty()) { "Tokenizer returned an empty sequence" }
        require(tokenized.last() == EOS_TOKEN_ID) {
            "Tokenizer output must include the SMaLL-100 EOS token"
        }
        require(tokenized.size + 1 <= MAX_ENCODER_TOKENS) {
            "Input is longer than the supported SMaLL-100 encoder sequence"
        }

        val encoderIds = LongArray(tokenized.size + 1)
        encoderIds[0] = targetLanguageId
        tokenized.copyInto(encoderIds, destinationOffset = 1)
        val attentionMask = LongArray(encoderIds.size) { 1L }

        val inputIdsTensor = longTensor(encoderIds)
        val attentionMaskTensor = longTensor(attentionMask)
        var encoderResult: OrtSession.Result? = null
        var decoderMask: OnnxTensor? = null
        val past = LinkedHashMap<String, OnnxTensor>()

        try {
            val encoded = encoder.run(
                mapOf(
                    "input_ids" to inputIdsTensor,
                    "attention_mask" to attentionMaskTensor
                )
            )
            encoderResult = encoded
            val hiddenStates = encoded.get(0) as OnnxTensor
            val maskTensor = longTensor(attentionMask)
            decoderMask = maskTensor
            // The merged decoder requires all twelve past-cache inputs even
            // on its first call; zero-length tensors select the no-cache branch.
            for (layer in 0 until DECODER_LAYERS) {
                for (kind in listOf("decoder", "encoder")) {
                    for (kv in listOf("key", "value")) {
                        val name = "past_key_values.$layer.$kind.$kv"
                        past[name] = OnnxTensor.createTensor(
                            environment,
                            FloatBuffer.allocate(0),
                            longArrayOf(1L, HEADS, 0L, HEAD_DIM)
                        )
                    }
                }
            }

            var currentToken = DECODER_START_TOKEN_ID
            var useCache = false
            val generated = ArrayList<Long>()

            repeat(maxNewTokens) {
                val currentIdTensor = longTensor(longArrayOf(currentToken))
                val cacheFlag = boolTensor(useCache)
                val feeds = HashMap<String, OnnxTensor>()
                feeds["input_ids"] = currentIdTensor
                feeds["encoder_hidden_states"] = hiddenStates
                feeds["encoder_attention_mask"] = maskTensor
                feeds["use_cache_branch"] = cacheFlag
                feeds.putAll(past)

                val result = try {
                    decoder.run(feeds)
                } finally {
                    currentIdTensor.close()
                    cacheFlag.close()
                }

                try {
                    val logits = result.get("logits") as OnnxTensor
                    val nextToken = argmaxLast(logits)
                    if (nextToken == EOS_TOKEN_ID) return tokenizer.decode(generated.toLongArray(), true)

                    generated += nextToken
                    val nextPast = copyPastFromResult(result, keepEncoderCache = !useCache)
                    val oldDecoderCacheNames = past.keys.filter { it.contains(".decoder.") }
                    oldDecoderCacheNames.forEach { name -> past.remove(name)?.close() }
                    if (!useCache) {
                        val oldEncoderCacheNames = past.keys.filter { it.contains(".encoder.") }
                        oldEncoderCacheNames.forEach { name -> past.remove(name)?.close() }
                    }
                    past.putAll(nextPast)
                    currentToken = nextToken
                    useCache = true
                } finally {
                    result.close()
                }
            }
            return tokenizer.decode(generated.toLongArray(), true)
        } finally {
            past.values.forEach { runCatching { it.close() } }
            decoderMask?.close()
            encoderResult?.close()
            // encoderHidden is owned by encoderResult and must not be closed twice.
            inputIdsTensor.close()
            attentionMaskTensor.close()
        }
    }

    private fun copyPastFromResult(
        result: OrtSession.Result,
        keepEncoderCache: Boolean
    ): Map<String, OnnxTensor> {
        val copied = LinkedHashMap<String, OnnxTensor>()
        try {
            for (layer in 0 until DECODER_LAYERS) {
                for (kind in listOf("decoder", "encoder")) {
                    if (kind == "encoder" && !keepEncoderCache) continue
                    for (kv in listOf("key", "value")) {
                        val outputName = "present.$layer.$kind.$kv"
                        val inputName = "past_key_values.$layer.$kind.$kv"
                        val output = result.get(outputName) as OnnxTensor
                        copied[inputName] = copyFloatTensor(output)
                    }
                }
            }
            return copied
        } catch (error: Throwable) {
            copied.values.forEach { runCatching { it.close() } }
            throw error
        }
    }

    private fun copyFloatTensor(source: OnnxTensor): OnnxTensor {
        val shape = source.info.shape
        val buffer = source.floatBuffer.duplicate()
        val values = FloatArray(buffer.remaining())
        buffer.get(values)
        return OnnxTensor.createTensor(
            environment,
            FloatBuffer.wrap(values),
            shape
        )
    }

    private fun argmaxLast(logits: OnnxTensor): Long {
        val shape = logits.info.shape
        require(shape.size == 3 && shape[0] == 1L && shape[2] == VOCAB_SIZE) {
            "Unexpected SMaLL-100 logits tensor shape: ${shape.contentToString()}"
        }
        val vocabulary = shape[2].toInt()
        val start = ((shape[1] - 1L) * vocabulary).toInt()
        val buffer = logits.floatBuffer.duplicate()
        var bestId = -1
        var bestScore = Float.NEGATIVE_INFINITY
        for (index in 0 until vocabulary) {
            if (index == PAD_TOKEN_ID.toInt()) continue
            val score = buffer.get(start + index)
            if (score.isFinite() && (bestId < 0 || score > bestScore)) {
                bestId = index
                bestScore = score
            }
        }
        require(bestId >= 0) { "Decoder did not produce a finite token score" }
        return bestId.toLong()
    }

    private fun longTensor(values: LongArray): OnnxTensor =
        OnnxTensor.createTensor(
            environment,
            LongBuffer.wrap(values),
            longArrayOf(1L, values.size.toLong())
        )

    private fun boolTensor(value: Boolean): OnnxTensor =
        OnnxTensor.createTensor(
            environment,
            ByteBuffer.wrap(byteArrayOf(if (value) 1 else 0)),
            longArrayOf(1L),
            OnnxJavaType.BOOL
        )

    override fun close() {
        runCatching { tokenizer.close() }
        runCatching { decoder.close() }
        runCatching { encoder.close() }
    }

    companion object {
        private const val DECODER_LAYERS = 3
        private const val HEADS = 16L
        private const val HEAD_DIM = 64L
        private const val EOS_TOKEN_ID = 2L
        private const val DECODER_START_TOKEN_ID = 2L
        private const val PAD_TOKEN_ID = 1L
        private const val VOCAB_SIZE = 128112L
        private const val MAX_ENCODER_TOKENS = 1024
        private const val DEFAULT_MAX_NEW_TOKENS = 128
        private const val MAX_ALLOWED_NEW_TOKENS = 128

        fun open(modelDirectory: File): Small100OnnxTranslator {
            val preflight = Small100PackagePreflight.inspect(modelDirectory)
            require(preflight.valid) {
                "Invalid SMaLL-100 package: ${preflight.errors.joinToString()}"
            }

            val environment = OrtEnvironment.getEnvironment()
            var encoder: OrtSession? = null
            var decoder: OrtSession? = null
            var tokenizer: HuggingFaceTokenizer? = null
            try {
                val encoderSession = environment.createSession(
                    File(modelDirectory, "encoder_model.onnx").absolutePath
                )
                encoder = encoderSession
                val decoderSession = environment.createSession(
                    File(modelDirectory, "decoder_model_merged.onnx").absolutePath
                )
                decoder = decoderSession
                Small100TensorContract.validateEncoder(
                    encoderSession.inputInfo,
                    encoderSession.outputInfo
                )
                Small100TensorContract.validateDecoder(
                    decoderSession.inputInfo,
                    decoderSession.outputInfo
                )
                val tokenizerInstance = HuggingFaceTokenizer.newInstance(
                    File(modelDirectory, "tokenizer.json").inputStream(),
                    null
                )
                tokenizer = tokenizerInstance
                val languageMap = File(modelDirectory, "lang_tokens.json").reader(Charsets.UTF_8).use {
                    JsonParser.parseReader(it).asJsonObject
                        .getAsJsonObject("lang_to_id")
                        .entrySet()
                        .associate { entry -> entry.key to entry.value.asLong }
                }
                return Small100OnnxTranslator(
                    environment,
                    encoderSession,
                    decoderSession,
                    tokenizerInstance,
                    languageMap
                )
            } catch (error: Throwable) {
                runCatching { tokenizer?.close() }
                runCatching { decoder?.close() }
                runCatching { encoder?.close() }
                throw error
            }
        }
    }
}
