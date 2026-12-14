package com.iraqipersian.translator

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import java.io.File

/**
 * Owns one ONNX session opened from an app-private model file.
 *
 * This is a runtime loading primitive, not a translation engine: callers must
 * still provide the exact tokenizer, tensor inputs, decoder loop, and output
 * decoding for the selected model before exposing translation to the UI.
 */
class OnnxModelSession private constructor(
    val session: OrtSession
) : AutoCloseable {

    /** Input names read from the actual loaded graph, not copied from model-card metadata. */
    val inputNames: Set<String>
        get() = session.inputInfo.keys.toSet()

    /** Output names read from the actual loaded graph, not copied from model-card metadata. */
    val outputNames: Set<String>
        get() = session.outputInfo.keys.toSet()

    /** Checks the loaded graph against the pinned SMaLL-100 merged-decoder name contract. */
    fun validateSmall100DecoderGraph() {
        Small100DecoderGraphContract.validate(inputNames, outputNames)
    }

    /** Reads actual tensor type and shape metadata from the loaded graph. */
    fun inspectInputTensors(): Map<String, OnnxTensorMetadata> = inspectTensors(session.inputInfo)

    /** Reads actual tensor type and shape metadata from the loaded graph. */
    fun inspectOutputTensors(): Map<String, OnnxTensorMetadata> = inspectTensors(session.outputInfo)

    private fun inspectTensors(nodes: Map<String, ai.onnxruntime.NodeInfo>): Map<String, OnnxTensorMetadata> =
        nodes.mapValues { (name, node) ->
            val info = node.info
            require(info is TensorInfo) { "ONNX node is not a tensor: $name" }
            OnnxTensorMetadata(
                name = name,
                javaType = info.type.name,
                onnxType = info.onnxType.name,
                shape = info.shape.toList()
            )
        }

    override fun close() {
        session.close()
    }

    companion object {
        /**
         * Opens a local ONNX graph. External tensor data must remain beside the
         * graph in the relative layout expected by the ONNX export.
         */
        fun open(modelFile: File): OnnxModelSession {
            require(modelFile.isFile) { "ONNX model file does not exist: ${modelFile.name}" }
            val options = OrtSession.SessionOptions()
            return try {
                OnnxModelSession(
                    OrtEnvironment.getEnvironment().createSession(
                        modelFile.absolutePath,
                        options
                    )
                )
            } finally {
                options.close()
            }
        }

        /**
         * Validates a flat app-private model package before opening one graph.
         * The caller must pass the external-data files required by that graph;
         * this method does not infer or rewrite ONNX external-data locations.
         */
        fun openFromPackage(
            modelDirectory: File,
            graphFileName: String,
            requiredSiblingFiles: Set<String>
        ): OnnxModelSession {
            val files = OnnxModelPackageFiles.resolve(
                modelDirectory,
                graphFileName,
                requiredSiblingFiles
            )
            return open(files.graphFile)
        }
    }
}

/** Immutable snapshot of the type and shape declared by an ONNX graph tensor. */
data class OnnxTensorMetadata(
    val name: String,
    val javaType: String,
    val onnxType: String,
    val shape: List<Long>
)

/** Resolved paths for a flat ONNX graph package. */
data class ResolvedOnnxModelFiles(
    val graphFile: File,
    val externalDataFiles: List<File>
)

/**
 * Pure filesystem preflight. It rejects path traversal, duplicate/blank names,
 * missing files, and symlinks that escape the selected package directory.
 */
object OnnxModelPackageFiles {
    fun resolve(
        modelDirectory: File,
        graphFileName: String,
        requiredSiblingFiles: Set<String>
    ): ResolvedOnnxModelFiles {
        require(modelDirectory.isDirectory) { "ONNX model package directory is missing" }
        val root = modelDirectory.canonicalFile
        validateFlatName(graphFileName)
        requiredSiblingFiles.forEach(::validateFlatName)
        require(graphFileName !in requiredSiblingFiles) {
            "ONNX graph must not also be listed as external data"
        }

        val graph = resolveChild(root, graphFileName)
        require(graph.isFile) { "ONNX graph file is missing: $graphFileName" }
        val external = requiredSiblingFiles.map { name ->
            resolveChild(root, name).also { file ->
                require(file.isFile) { "ONNX external data file is missing: $name" }
            }
        }
        return ResolvedOnnxModelFiles(graph, external)
    }

    private fun validateFlatName(name: String) {
        require(name.isNotBlank() && name != "." && name != "..") {
            "Invalid ONNX package file name"
        }
        require(!name.contains('/') && !name.contains(92.toChar()) && File(name).name == name) {
            "ONNX package files must use flat file names"
        }
    }

    private fun resolveChild(root: File, name: String): File {
        val child = File(root, name).canonicalFile
        require(child.parentFile == root) { "ONNX package path escapes its directory" }
        return child
    }
}
