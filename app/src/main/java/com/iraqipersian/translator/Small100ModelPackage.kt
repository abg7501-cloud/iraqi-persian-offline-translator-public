package com.iraqipersian.translator

/**
 * Exact four-file deployment contract for the pinned SMaLL-100 ONNX export.
 *
 * Pinned package metadata and observed SHA-256 digests. This does not download,
 * stage, load, or run the model. A selected file set is only a candidate.
 */
object Small100ModelPackage {
    const val REPOSITORY = "casawolice/small100-onnx"
    const val REVISION = "a0d8498bbf489866eeff5e53b53f6997d2b299db"
    const val LICENSE = "MIT"
    const val APPROXIMATE_MODEL_BYTES = 609_000_000L
    const val VOCABULARY_SIZE = 128112
    const val IRAQI_LANGUAGE_CODE = "ar"
    const val PERSIAN_LANGUAGE_CODE = "fa"
    const val IRAQI_LANGUAGE_TOKEN_ID = 128006L
    const val PERSIAN_LANGUAGE_TOKEN_ID = 128025L

    /** Flat names used inside the app-private installed model directory. */
    val requiredFiles: Set<String> = linkedSetOf(
        "encoder_model.onnx",
        "decoder_model_merged.onnx",
        "tokenizer.json",
        "lang_tokens.json"
    )

    /** Exact paths at the pinned upstream revision; graph files live under onnx/. */
    val upstreamPathsByInstalledName: Map<String, String> = linkedMapOf(
        "encoder_model.onnx" to "onnx/encoder_model.onnx",
        "decoder_model_merged.onnx" to "onnx/decoder_model_merged.onnx",
        "tokenizer.json" to "tokenizer.json",
        "lang_tokens.json" to "lang_tokens.json"
    )

    /**
     * SHA-256 digests observed from the exact pinned Hub revision and rechecked
     * by CI. These pin the candidate bytes; they are not an upstream signature.
     */
    val expectedSha256ByInstalledName: Map<String, String> = linkedMapOf(
        "encoder_model.onnx" to "a130f553106646e56c1908094074f354353c45d86b3e8d222b037784035e6dcd",
        "decoder_model_merged.onnx" to "f966ce4f1f484c2307dc007ef0beadc3a1651220c1ff9b33ea8dddbce468a4b0",
        "tokenizer.json" to "e4fb8024a6278640a0e4a2f813e4ed4e0b531cadb12a54e10283a2ed5faf6bf3",
        "lang_tokens.json" to "c638e65941c57577fff6321d5be72b2b25afc39fde7d6a48adecd2e44b504ddf"
    )

    fun upstreamPathFor(installedFileName: String): String =
        upstreamPathsByInstalledName[installedFileName]
            ?: throw IllegalArgumentException("Unknown SMaLL-100 package file: $installedFileName")

    /** Accepts a discovered document only at its exact relative path in the selected upstream folder. */
    fun isExpectedUpstreamPath(installedFileName: String, relativePath: String): Boolean {
        // Accept both the original Hugging Face layout (graphs under onnx/)
        // and a flat folder produced by extracting the four-file ZIP.
        return relativePath == installedFileName ||
            upstreamPathsByInstalledName[installedFileName] == relativePath
    }

    fun inspectSelection(selectedNames: List<String?>): ModelPackageSelectionResult =
        ModelPackageSelection.inspect(selectedNames, requiredFiles)
}
