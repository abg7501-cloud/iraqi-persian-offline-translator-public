package com.iraqipersian.translator

import com.google.gson.JsonParser
import java.io.File
import java.security.MessageDigest

/**
 * Structural preflight for a locally selected SMaLL-100 package.
 *
 * This verifies the four-file layout, pinned SHA-256 digests, language map,
 * and tokenizer vocabulary. It does not load or execute ONNX graphs.
 */
data class Small100PackagePreflightResult(
    val valid: Boolean,
    val errors: List<String>
)

object Small100PackagePreflight {
    fun inspect(
        directory: File,
        expectedSha256ByFile: Map<String, String> = Small100ModelPackage.expectedSha256ByInstalledName
    ): Small100PackagePreflightResult {
        val errors = mutableListOf<String>()
        if (!directory.isDirectory) {
            return Small100PackagePreflightResult(false, listOf("SMaLL-100 package directory is missing"))
        }

        val root = directory.canonicalFile
        val files = Small100ModelPackage.requiredFiles.associateWith { name ->
            File(root, name).canonicalFile
        }
        files.forEach { (name, file) ->
            if (file.parentFile != root) {
                errors += "Package path escapes selected directory: $name"
            } else if (!file.isFile) {
                errors += "Required package file is missing: $name"
            } else if (file.length() <= 0L) {
                errors += "Required package file is empty: $name"
            }
        }
        if (errors.isNotEmpty()) return Small100PackagePreflightResult(false, errors)

        if (expectedSha256ByFile.keys != Small100ModelPackage.requiredFiles) {
            errors += "Pinned SHA-256 manifest does not contain exactly the required package files"
        } else {
            files.forEach { (name, file) ->
                val expected = expectedSha256ByFile.getValue(name)
                val actual = sha256(file)
                if (!actual.equals(expected, ignoreCase = true)) {
                    errors += "SHA-256 mismatch for $name: file does not match the pinned SMaLL-100 revision"
                }
            }
        }
        if (errors.isNotEmpty()) return Small100PackagePreflightResult(false, errors)

        try {
            val languageMap = files.getValue("lang_tokens.json").reader(Charsets.UTF_8).use {
                JsonParser.parseReader(it).asJsonObject
            }
            val ids = languageMap.getAsJsonObject("lang_to_id")
                ?: error("lang_tokens.json is missing lang_to_id")
            require(ids.get(Small100ModelPackage.IRAQI_LANGUAGE_CODE)?.asLong ==
                Small100ModelPackage.IRAQI_LANGUAGE_TOKEN_ID) {
                "Arabic language token ID does not match the pinned model contract"
            }
            require(ids.get(Small100ModelPackage.PERSIAN_LANGUAGE_CODE)?.asLong ==
                Small100ModelPackage.PERSIAN_LANGUAGE_TOKEN_ID) {
                "Persian language token ID does not match the pinned model contract"
            }
            require(languageMap.get("eos")?.asLong == Small100SequenceFraming.EOS_TOKEN_ID) {
                "EOS token ID does not match the pinned model contract"
            }
            require(languageMap.get("pad")?.asLong == Small100SequenceFraming.PAD_TOKEN_ID) {
                "PAD token ID does not match the pinned model contract"
            }
            require(languageMap.get("unk")?.asLong == Small100SequenceFraming.UNK_TOKEN_ID) {
                "UNK token ID does not match the pinned model contract"
            }
            require(languageMap.get("decoder_start")?.asLong ==
                Small100SequenceFraming.DECODER_START_TOKEN_ID) {
                "Decoder start token ID does not match the pinned model contract"
            }
        } catch (error: Exception) {
            errors += "Invalid lang_tokens.json: ${error.message ?: "unknown error"}"
        }

        try {
            val tokenizer = files.getValue("tokenizer.json").reader(Charsets.UTF_8).use {
                JsonParser.parseReader(it).asJsonObject
            }
            val model = tokenizer.getAsJsonObject("model")
                ?: error("tokenizer.json is missing model")
            require(model.get("type")?.asString == "BPE") {
                "Tokenizer model type is not BPE"
            }
            val vocab = model.getAsJsonObject("vocab")
                ?: error("tokenizer.json is missing model.vocab")
            require(vocab.size() == Small100ModelPackage.VOCABULARY_SIZE) {
                "Tokenizer vocabulary size does not match the pinned model contract"
            }
            val ids = vocab.entrySet().map { it.value.asInt }
            require(ids.toSet().size == ids.size && ids.all { it in 0 until Small100ModelPackage.VOCABULARY_SIZE }) {
                "Tokenizer vocabulary IDs are duplicated or outside the pinned vocabulary"
            }
        } catch (error: Exception) {
            errors += "Invalid tokenizer.json: ${error.message ?: "unknown error"}"
        }

        return Small100PackagePreflightResult(errors.isEmpty(), errors)
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}
