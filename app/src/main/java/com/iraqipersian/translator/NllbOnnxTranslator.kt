package com.iraqipersian.translator

import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer
import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.ByteBuffer
import java.nio.FloatBuffer
import java.nio.LongBuffer

/**
 * Android CPU runtime for the pinned NLLB mobile ONNX package.
 *
 * The package uses a merged decoder with KV cache and returns next_token
 * directly, avoiding a 256k-wide logits tensor. The UI selects this runtime
 * after the imported package passes its pinned size and SHA-256 verification.
 * Device performance and translation quality still require separate validation.
 * The pinned Android-emulator smoke test exercises the installed package in both directions.
 */
internal class NllbOnnxTranslator private constructor(
    private val environment: OrtEnvironment,
    private val encoder: OrtSession,
    private val decoder: OrtSession,
    private val tokenizer: HuggingFaceTokenizer
) : AutoCloseable {

    fun translate(
        text: String,
        iraqiToPersian: Boolean,
        maxNewTokens: Int = DEFAULT_MAX_NEW_TOKENS
    ): String {
        require(text.isNotBlank()) { "Text to translate must not be blank" }
        require(maxNewTokens in 1..MAX_ALLOWED_NEW_TOKENS) { "Invalid generation length" }

        val sourceLanguageId = NllbSequenceFraming.sourceLanguageTokenId(iraqiToPersian)
        val targetLanguageId = NllbSequenceFraming.targetLanguageTokenId(iraqiToPersian)
        val encoded = tokenizer.encode(text).ids
        require(encoded.isNotEmpty()) { "Tokenizer returned an empty sequence" }
        val contentIds = encoded.toList().map { it.toLong() }.filterNot { it == EOS_TOKEN_ID }
        val sourceIds = NllbSequenceFraming.frameSource(contentIds, sourceLanguageId, EOS_TOKEN_ID)
        require(sourceIds.size <= NllbSequenceFraming.MAX_SEQUENCE_LENGTH) {
            "Input exceeds the NLLB sequence limit"
        }

        val sourceTensor = longTensor(sourceIds.toLongArray())
        val sourceMaskValues = LongArray(sourceIds.size) { 1L }
        val sourceMask = longTensor(sourceMaskValues)
        var encoderResult: OrtSession.Result? = null
        var decoderMask: OnnxTensor? = null
        val past = LinkedHashMap<String, OnnxTensor>()

        try {
            encoderResult = encoder.run(
                mapOf("input_ids" to sourceTensor, "attention_mask" to sourceMask)
            )
            val hidden = encoderResult.get("last_hidden_state").orElseThrow() as OnnxTensor
            decoderMask = longTensor(sourceMaskValues)

            // Match the pinned reference smoke path: the first merged-decoder input is [EOS, target-language].
            // Its next_token tensor contains a position per decoder input token; select the final position.
            // The merged decoder requires all self/cross KV inputs on its first call.
            for (layer in 0 until DECODER_LAYERS) {
                for (kind in listOf("decoder", "encoder")) {
                    for (kv in listOf("key", "value")) {
                        val name = "past_key_values.$layer.$kind.$kv"
                        past[name] = OnnxTensor.createTensor(
                            environment,
                            FloatBuffer.allocate(0),
                            longArrayOf(1L, ATTENTION_HEADS, 0L, HEAD_DIMENSION)
                        )
                    }
                }
            }

            var decoderInput = longArrayOf(EOS_TOKEN_ID, targetLanguageId)
            var useCache = false
            val generated = ArrayList<Long>()

            repeat(maxNewTokens) {
                val inputTensor = longTensor(decoderInput)
                val cacheFlag = boolTensor(useCache)
                val feeds = HashMap<String, OnnxTensor>()
                feeds["input_ids"] = inputTensor
                feeds["encoder_hidden_states"] = hidden
                feeds["encoder_attention_mask"] = decoderMask
                feeds["use_cache_branch"] = cacheFlag
                feeds.putAll(past)

                val result = try {
                    decoder.run(feeds)
                } finally {
                    inputTensor.close()
                    cacheFlag.close()
                }

                try {
                    val nextTokenTensor = result.get("next_token").orElseThrow() as OnnxTensor
                    val nextTokenBuffer = nextTokenTensor.longBuffer.duplicate()
                    val tokenIds = LongArray(nextTokenBuffer.remaining())
                    nextTokenBuffer.get(tokenIds)
                    val nextToken = NllbDecoderOutput.selectNextToken(tokenIds)
                    if (nextToken == EOS_TOKEN_ID) {
                        val decoded = tokenizer.decode(generated.toLongArray(), true).trim()
                        require(decoded.isNotEmpty()) {
                            "NLLB decoder ended without producing translatable text"
                        }
                        return decoded
                    }
                    require(nextToken in 0 until NllbSequenceFraming.VOCABULARY_SIZE) {
                        "NLLB decoder returned an invalid token ID"
                    }
                    generated += nextToken

                    val nextPast = copyPastFromResult(result, keepEncoderCache = !useCache)
                    val obsolete = past.keys.filter { name ->
                        name.contains(".decoder.") || (!useCache && name.contains(".encoder."))
                    }
                    obsolete.forEach { name -> past.remove(name)?.close() }
                    past.putAll(nextPast)
                    decoderInput = longArrayOf(nextToken)
                    useCache = true
                } finally {
                    result.close()
                }
            }
            throw IllegalStateException(
                "NLLB generation reached its token limit before EOS; incomplete output was discarded"
            )
        } finally {
            past.values.forEach { runCatching { it.close() } }
            decoderMask?.close()
            encoderResult?.close()
            sourceTensor.close()
            sourceMask.close()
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
                        val output = result.get(outputName).orElseThrow() as OnnxTensor
                        val values = output.floatBuffer.duplicate()
                        val data = FloatArray(values.remaining())
                        values.get(data)
                        copied[inputName] = OnnxTensor.createTensor(
                            environment,
                            FloatBuffer.wrap(data),
                            output.info.shape
                        )
                    }
                }
            }
            return copied
        } catch (error: Throwable) {
            copied.values.forEach { runCatching { it.close() } }
            throw error
        }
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
        private const val DECODER_LAYERS = NllbRuntimeContract.DECODER_LAYERS
        private const val ATTENTION_HEADS = 16L
        private const val HEAD_DIMENSION = 64L
        private const val EOS_TOKEN_ID = 2L
        private const val CPU_INTRA_OP_THREADS = 2
        private const val CPU_INTER_OP_THREADS = 1
        private const val DEFAULT_MAX_NEW_TOKENS = 256
        private const val MAX_ALLOWED_NEW_TOKENS = 256

        fun open(modelDirectory: File): NllbOnnxTranslator {
            val verification = NllbCandidatePackage.verifyInstalledPackage(modelDirectory)
            require(verification.isValid) {
                "Invalid NLLB model package: ${verification.errors.joinToString()}"
            }
            // ONNX external-data locations in this package are relative to each
            // graph file. Keep all verified .bin files beside the graphs.
            val encoderFile = File(modelDirectory, NllbRuntimeContract.ENCODER_GRAPH)
            val decoderFile = File(modelDirectory, NllbRuntimeContract.DECODER_GRAPH)
            require(encoderFile.isFile && decoderFile.isFile) {
                "NLLB encoder or decoder graph is missing"
            }
            require(NllbRuntimeContract.requiredExternalFiles.all { File(modelDirectory, it).isFile }) {
                "NLLB external weight data is incomplete"
            }
            val environment = OrtEnvironment.getEnvironment()
            var encoder: OrtSession? = null
            var decoder: OrtSession? = null
            var tokenizer: HuggingFaceTokenizer? = null
            try {
                // Match the conservative CPU settings used by the pinned reference
                // smoke test. Explicit limits avoid letting ONNX Runtime create a large
                // worker pool on phones, where each autoregressive decoder step is small.
                val sessionOptions = OrtSession.SessionOptions()
                val encoderSession: OrtSession
                val decoderSession: OrtSession
                try {
                    sessionOptions.setIntraOpNumThreads(CPU_INTRA_OP_THREADS)
                    sessionOptions.setInterOpNumThreads(CPU_INTER_OP_THREADS)
                    sessionOptions.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                    sessionOptions.setExecutionMode(OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL)
                    encoderSession = environment.createSession(encoderFile.absolutePath, sessionOptions)
                    encoder = encoderSession
                    decoderSession = environment.createSession(decoderFile.absolutePath, sessionOptions)
                    decoder = decoderSession
                } finally {
                    sessionOptions.close()
                }
                require(encoderSession.inputInfo.keys.containsAll(setOf("input_ids", "attention_mask"))) {
                    "Unexpected NLLB encoder inputs"
                }
                require(encoderSession.outputInfo.containsKey("last_hidden_state")) {
                    "Unexpected NLLB encoder outputs"
                }
                require(NllbRuntimeContract.decoderInputsAreCompatible(decoderSession.inputInfo.keys)) {
                    "NLLB decoder inputs do not match the pinned merged-cache contract"
                }
                require(NllbRuntimeContract.decoderOutputsAreCompatible(decoderSession.outputInfo.keys)) {
                    "NLLB decoder outputs do not match the pinned next-token and KV-cache contract"
                }
                val tokenizerInstance = HuggingFaceTokenizer.newInstance(
                    File(modelDirectory, "tokenizer.json").inputStream(),
                    null
                )
                tokenizer = tokenizerInstance
                return NllbOnnxTranslator(environment, encoderSession, decoderSession, tokenizerInstance)
            } catch (error: Throwable) {
                runCatching { tokenizer?.close() }
                runCatching { decoder?.close() }
                runCatching { encoder?.close() }
                throw error
            }
        }
    }
}
