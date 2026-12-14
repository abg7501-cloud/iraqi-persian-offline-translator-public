package com.iraqipersian.translator

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class Small100PackagePreflightTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun createPackage(
        directory: File,
        languageJson: String = validLanguageJson(),
        tokenizerJson: String = validTokenizerJson()
    ) {
        directory.mkdirs()
        File(directory, "encoder_model.onnx").writeBytes(byteArrayOf(1))
        File(directory, "decoder_model_merged.onnx").writeBytes(byteArrayOf(1))
        File(directory, "lang_tokens.json").writeText(languageJson)
        File(directory, "tokenizer.json").writeText(tokenizerJson)
    }

    private fun validLanguageJson() = """
        {
          "lang_to_id": {"ar": 128006, "fa": 128025},
          "eos": 2, "pad": 1, "unk": 3, "decoder_start": 2
        }
    """.trimIndent()

    private fun validTokenizerJson(): String {
        val vocab = (0 until Small100ModelPackage.VOCABULARY_SIZE).joinToString(",") { id ->
            "\"" + "token_$id" + "\":" + id
        }
        return """{"model":{"type":"BPE","vocab":{$vocab}}}"""
    }

    private fun fixtureHashes(directory: File): Map<String, String> =
        Small100ModelPackage.requiredFiles.associateWith { name ->
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            File(directory, name).readBytes().let(digest::digest)
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        }

    @Test
    fun acceptsFourFilesWithMatchingLanguageAndTokenizerMetadata() {
        val directory = temporaryFolder.newFolder("valid")
        createPackage(directory)
        val result = Small100PackagePreflight.inspect(directory, fixtureHashes(directory))
        assertTrue(result.errors.joinToString(), result.valid)
    }

    @Test
    fun rejectsPackageFilesThatDoNotMatchPinnedSha256() {
        val directory = temporaryFolder.newFolder("wrong-checksum")
        createPackage(directory)
        val result = Small100PackagePreflight.inspect(directory)
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains("SHA-256 mismatch") })
    }

    @Test
    fun rejectsMissingRequiredFile() {
        val directory = temporaryFolder.newFolder("missing")
        createPackage(directory)
        File(directory, "decoder_model_merged.onnx").delete()
        val result = Small100PackagePreflight.inspect(directory)
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains("decoder_model_merged.onnx") })
    }

    @Test
    fun rejectsWrongPersianLanguageTokenId() {
        val directory = temporaryFolder.newFolder("wrong-language")
        createPackage(directory, validLanguageJson().replace("128025", "128024"))
        val result = Small100PackagePreflight.inspect(directory, fixtureHashes(directory))
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains("Persian language token ID") })
    }

    @Test
    fun rejectsTokenizerVocabularyWithWrongSize() {
        val directory = temporaryFolder.newFolder("wrong-vocab")
        createPackage(directory, tokenizerJson = """{"model":{"type":"BPE","vocab":{"<unk>":3}}}""")
        val result = Small100PackagePreflight.inspect(directory, fixtureHashes(directory))
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains("vocabulary size") })
    }

    @Test
    fun rejectsWrongSpecialTokenIds() {
        val directory = temporaryFolder.newFolder("wrong-special")
        createPackage(directory, validLanguageJson().replace("\"" + "pad" + "\": 1", "\"pad\": 0"))
        val result = Small100PackagePreflight.inspect(directory, fixtureHashes(directory))
        assertFalse(result.valid)
        assertTrue(result.errors.any { it.contains("PAD token ID") })
    }
}
