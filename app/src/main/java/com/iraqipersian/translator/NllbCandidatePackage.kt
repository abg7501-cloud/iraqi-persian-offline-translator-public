package com.iraqipersian.translator

import java.io.File

/**
 * Pinned metadata for the evaluated NLLB mobile candidate.
 *
 * This is verification metadata only: it does not install, download, tokenize,
 * or execute the model. Keep it synchronized with the candidate JSON manifest.
 */
object NllbCandidatePackage {
    const val PACKAGE_ID = "nllb-200-distilled-600m-int8-mobile"
    const val SOURCE_REVISION = "194ce94e41ac1403a2ad4e45c1cf6463e44af69c"
    const val IRAQI_LANGUAGE_CODE = "acm_Arab"
    const val PERSIAN_LANGUAGE_CODE = "pes_Arab"
    const val TOTAL_SIZE_BYTES = 658182611L

    val files = listOf(
        ModelFileSpec("encoder.onnx", 4590467L, "c776129b906fff1a29cddde26d7f6b1980fba3a91da5963ff759e8aba338f192"),
        ModelFileSpec("encoder.bin", 155353088L, "17b46e94fb7bf5cce244356d3a45d4d2c99b22791d82d0a9d3bda937406da85b"),
        ModelFileSpec("decoder.onnx", 10115640L, "2ff9baa71ae0ff15f848fc71e7e30c2753afffa4c1481cd42e6bca671f76d6bb"),
        ModelFileSpec("decoder.bin", 208437248L, "a5a9a6cfcbb7bcccf09bef86ead95ba0e6e6bfb993b005631e4fc57b72e6f053"),
        ModelFileSpec("shared.bin", 262354944L, "db4bec614ad38a9aacbb3c5be9e7dffb55630050b9e3994025759c5668bfd60a"),
        ModelFileSpec("tokenizer.json", 17331224L, "8ac789ad7dabea44d41537822d48c516ba358374c51813e2cba78c006e150c94")
    )

    fun verifyInstalledPackage(directory: File): ModelPackageVerification =
        ModelPackageIntegrity.verify(directory, files)
}
