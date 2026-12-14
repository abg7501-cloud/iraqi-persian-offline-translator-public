package com.iraqipersian.translator

import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class Small100ModelPackageImporterTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun languageJson() = """
        {"lang_to_id":{"ar":128006,"fa":128025},"eos":2,"pad":1,"unk":3,"decoder_start":2}
    """.trimIndent()

    private fun tokenizerJson(): String {
        val vocab = (0 until Small100ModelPackage.VOCABULARY_SIZE).joinToString(",") { id ->
            "\"token_$id\":$id"
        }
        return """{"model":{"type":"BPE","vocab":{$vocab}}}"""
    }

    private fun files() = mapOf(
        "encoder_model.onnx" to byteArrayOf(1, 2, 3),
        "decoder_model_merged.onnx" to byteArrayOf(4, 5, 6),
        "tokenizer.json" to tokenizerJson().toByteArray(),
        "lang_tokens.json" to languageJson().toByteArray()
    )

    private fun fixtureHashes(source: Map<String, ByteArray>): Map<String, String> =
        source.mapValues { (_, bytes) ->
            java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        }

    @Test
    fun importsValidPackageAsCandidateWithoutActivatingRuntime() {
        val source = files()
        val destination = File(temporaryFolder.root, "candidate")
        val result = Small100ModelPackageImporter.importCandidate(
            destination,
            openFile = { name -> source[name]?.let(::ByteArrayInputStream) },
            expectedSha256ByFile = fixtureHashes(source)
        )
        assertTrue(result.errors.joinToString(), result.imported)
        assertNotNull(result.destination)
        assertTrue(File(destination, "encoder_model.onnx").isFile)
        assertTrue(result.sha256ByFile["encoder_model.onnx"] == "039058c6f2c0cb492c533b0a4d14ef77cc0f78abccced5287d84a1a2011cfb81")
        assertTrue(result.sha256ByFile.keys == Small100ModelPackage.requiredFiles)
        assertTrue(File(destination, "decoder_model_merged.onnx").isFile)
    }

    @Test
    fun rejectsPackageThatDoesNotMatchPinnedModelChecksums() {
        val source = files()
        val result = Small100ModelPackageImporter.importCandidate(
            File(temporaryFolder.root, "wrong-checksum"),
            openFile = { name -> source[name]?.let(::ByteArrayInputStream) }
        )
        assertFalse(result.imported)
        assertTrue(result.errors.any { it.contains("SHA-256 mismatch") })
    }

    @Test
    fun rejectsPackageWithMismatchedLanguageMetadata() {
        val source = files().toMutableMap()
        source["lang_tokens.json"] = languageJson().replace("128025", "128024").toByteArray()
        val result = Small100ModelPackageImporter.importCandidate(
            File(temporaryFolder.root, "candidate"),
            openFile = { name -> source[name]?.let(::ByteArrayInputStream) },
            expectedSha256ByFile = fixtureHashes(source)
        )
        assertFalse(result.imported)
        assertTrue(result.errors.any { it.contains("Persian language token ID") })
    }

    @Test
    fun preservesPreviousCandidateWhenNewPackageIsInvalid() {
        val destination = File(temporaryFolder.root, "candidate")
        destination.mkdirs()
        File(destination, "previous.marker").writeText("keep")
        val source = files().toMutableMap()
        source.remove("tokenizer.json")
        val result = Small100ModelPackageImporter.importCandidate(destination, openFile = { name ->
            source[name]?.let(::ByteArrayInputStream)
        })
        assertFalse(result.imported)
        assertTrue(File(destination, "previous.marker").readText() == "keep")
    }

    @Test
    fun rejectsOversizedModelFile() {
        val source = files().toMutableMap()
        source["lang_tokens.json"] = ByteArray(1_000_001) { 1 }
        val result = Small100ModelPackageImporter.importCandidate(
            File(temporaryFolder.root, "candidate"),
            openFile = { name -> source[name]?.let(::ByteArrayInputStream) }
        )
        assertFalse(result.imported)
        assertTrue(result.errors.any { it.contains("safe size limit") })
    }

    @Test
    fun stopsDuringCopyAndPreservesPreviousCandidate() {
        val destination = File(temporaryFolder.root, "candidate")
        destination.mkdirs()
        File(destination, "previous.marker").writeText("keep")
        val cancelled = AtomicBoolean(false)
        val result = Small100ModelPackageImporter.importCandidate(
            destination,
            openFile = {
                object : ByteArrayInputStream(ByteArray(256 * 1024) { 7 }) {
                    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                        val count = super.read(buffer, offset, length)
                        if (count > 0) cancelled.set(true)
                        return count
                    }
                }
            },
            isCancelled = { cancelled.get() }
        )
        assertFalse(result.imported)
        assertTrue(result.cancelled)
        assertTrue(File(destination, "previous.marker").readText() == "keep")
    }

    @Test
    fun sourceReadFailurePreservesPreviousCandidate() {
        val destination = File(temporaryFolder.root, "candidate")
        destination.mkdirs()
        File(destination, "previous.marker").writeText("keep")
        val result = Small100ModelPackageImporter.importCandidate(
            destination,
            openFile = {
                object : InputStream() {
                    override fun read(): Int = throw IOException("simulated provider failure")
                }
            }
        )
        assertFalse(result.imported)
        assertTrue(result.errors.any { it.contains("simulated provider failure") })
        assertTrue(File(destination, "previous.marker").readText() == "keep")
    }

    @Test
    fun stopsWhenCancelledBeforeCopy() {
        val result = Small100ModelPackageImporter.importCandidate(
            File(temporaryFolder.root, "candidate"),
            openFile = { ByteArrayInputStream(byteArrayOf(1)) },
            isCancelled = { true }
        )
        assertFalse(result.imported)
        assertTrue(result.cancelled)
    }
}
