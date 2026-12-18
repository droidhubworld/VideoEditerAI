package com.jugnuclip.app.tools.clip

import com.jugnuclip.app.storage.AppPaths
import com.jugnuclip.app.whisper.ModelSpec
import java.io.File

/**
 * Smart clip-matching ke teen files (desktop wala hi model, int8 ONNX me): tasveer, text, aur shabd-kaatne ki file.
 * Tasveer/text hamare apne banaye hain (koi aur "asli source" nahi), isliye hamare server se; sha256 yahin pakka.
 * Tokenizer ka asli source Hugging Face (xlm-roberta-base) hai.
 */
object ClipModels {
    const val IMAGE = "clip-image.onnx"
    const val TEXT = "clip-text.onnx"
    const val TOKENIZER = "clip-tokenizer.model"

    fun specs(cloudUrl: String): List<ModelSpec> {
        fun ours(n: String) = if (cloudUrl.isNotBlank()) listOf("${cloudUrl.trimEnd('/')}/v1/tools/models/android/$n") else emptyList()
        return listOf(
            ModelSpec(TOKENIZER, 5_069_051, "cfc8146abe2a0488e9e2a0c56de7952f7c11ab059eca145a0a727afce0db2865",
                listOf("https://huggingface.co/FacebookAI/xlm-roberta-base/resolve/main/sentencepiece.bpe.model") + ours(TOKENIZER)),
            ModelSpec(IMAGE, 96_429_996, "de2e42a2c1002f3884d9bbc898a544c769f75c3e24fcbe4eac172634edc20b76", ours(IMAGE)),
            ModelSpec(TEXT, 279_095_819, "13f1eb1bbf1adb98270bd5b020d4e613adcd86da37ba396fc23f08fd083debd8", ours(TEXT)),
        )
    }

    val totalBytes get() = 5_069_051L + 96_429_996L + 279_095_819L

    fun folder(paths: AppPaths) = File(paths.models, "clip").apply { mkdirs() }
    fun file(paths: AppPaths, spec: ModelSpec) = File(folder(paths), spec.name)
    private fun marker(f: File) = File(f.path + ".ok")
    fun isReady(paths: AppPaths, cloudUrl: String = ""): Boolean = specs(cloudUrl).all { s -> file(paths, s).let { it.isFile && it.length() == s.sizeBytes && marker(it).isFile } }
}
