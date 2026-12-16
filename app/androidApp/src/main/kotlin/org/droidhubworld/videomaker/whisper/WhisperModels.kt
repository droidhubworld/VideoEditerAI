package org.droidhubworld.videomaker.whisper

import org.droidhubworld.videomaker.storage.AppPaths
import java.io.File

/** Ek model: file ka naam, size, pakka sha256, aur download ke source (pehla = asli source, baaki = hamari backup). */
data class ModelSpec(val name: String, val sizeBytes: Long, val sha256: String, val urls: List<String>)

/**
 * Whisper `small`, 5-bit quantized (ggml). Poora `small` 488 MB hai (4 GB RAM par bhaari); ye 190 MB aur lagbhag utni hi sahi.
 * Asli source: ggerganov/whisper.cpp (Hugging Face). Sha256 yahin pakka likha hai, isliye server badle to bhi koi dusri file nahi chalti.
 */
object WhisperModels {
    const val SMALL_Q5 = "ggml-small-q5_1.bin"
    private const val HF = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/$SMALL_Q5"

    fun small(cloudUrl: String): ModelSpec = ModelSpec(
        SMALL_Q5, 190_085_487, "ae85e4a935d7a567bd102fe55afc16bb595bdb618e11b2fc7591bc08120411bb",
        listOf(HF) + if (cloudUrl.isNotBlank()) listOf("${cloudUrl.trimEnd('/')}/v1/tools/models/android/$SMALL_Q5") else emptyList())

    fun file(paths: AppPaths, spec: ModelSpec) = File(File(paths.models, "whisper").apply { mkdirs() }, spec.name)
    private fun marker(f: File) = File(f.path + ".ok")

    /** Sahi download ho chuka (size theek + jaanch ka nishaan). Har baar 190 MB ka hash nahi nikalte. */
    fun isReady(paths: AppPaths, spec: ModelSpec): Boolean = file(paths, spec).let { it.isFile && it.length() == spec.sizeBytes && marker(it).isFile }
    fun markReady(f: File) { marker(f).writeText("ok") }
}
