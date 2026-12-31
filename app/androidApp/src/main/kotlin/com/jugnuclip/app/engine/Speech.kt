package com.jugnuclip.app.engine

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.droidhubworld.timeline.host.Speaker
import java.io.File

/** Phone ka apna bolne wala engine (aksar Google ka): likha hua -> wav file. App kuchh bahar nahi bhejta; `online` wali aawaz me engine khud internet leta hai. */
internal object Speech {
    private suspend fun <T> with(context: Context, use: suspend (TextToSpeech) -> T): T? {
        val ready = CompletableDeferred<Boolean>(); val tts = withContext(Dispatchers.Main) { TextToSpeech(context.applicationContext) { ready.complete(it == TextToSpeech.SUCCESS) } }
        try { return if (withTimeoutOrNull(8000) { ready.await() } == true) use(tts) else null } finally { tts.shutdown() }
    }
    private val LANGS = listOf("hi", "en", "mr", "gu", "bn", "ta", "te", "kn", "ml", "pa", "ur")

    /** Hindi aur English pehle, phir Bharat ki baaki; bina internet wali aage. English me Bharat, phir US, UK. */
    suspend fun voices(context: Context): List<Speaker> = with(context) { tts ->
        val home = listOf("IN", "US", "GB")
        // engine taiyar hone ke turant baad soochi kabhi-kabhi khaali aati hai: thodi der me dobara
        var all = runCatching { tts.voices }.getOrNull().orEmpty(); var n = 0; while (all.isEmpty() && n++ < 10) { kotlinx.coroutines.delay(300); all = runCatching { tts.voices }.getOrNull().orEmpty() }
        val fit = all.filter { v -> v.locale.language in LANGS && (v.locale.language != "en" || v.locale.country in home) && !v.name.endsWith("-language") }
        val here = fit.filter { "notInstalled" !in it.features.orEmpty() }
        android.util.Log.d("Speech", "engine ${tts.defaultEngine}: ${all.size} aawazein, kaam ki ${fit.size}, lagi hui ${here.size}")
        // koi lagi hui nahi: engine maangne par khud utaar leta hai (internet chahiye)
        (here.ifEmpty { fit }).sortedWith(compareBy({ LANGS.indexOf(it.locale.language) }, { it.isNetworkConnectionRequired }, { home.indexOf(it.locale.country).let { i -> if (i < 0) 9 else i } }, { it.name }))
            .map { Speaker(it.name, it.locale.language, it.isNetworkConnectionRequired || "notInstalled" in it.features.orEmpty()) }
    }.orEmpty()

    suspend fun speak(context: Context, folder: File, text: String, speaker: String, rate: Double): String? = with(context) { tts ->
        tts.voice = tts.voices?.firstOrNull { it.name == speaker } ?: return@with null; tts.setSpeechRate(rate.toFloat())
        folder.mkdirs(); val name = "speech_${(text + speaker + rate).hashCode().toUInt().toString(16)}"; val out = File(folder, "$name.wav"); if (out.length() > 44) return@with out.path
        val part = File(folder, "$name.part"); val done = CompletableDeferred<Boolean>()
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { done.complete(true) }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { done.complete(false) }
            override fun onError(id: String?, code: Int) { android.util.Log.w("Speech", "error $code"); done.complete(false) } })
        try { if (tts.synthesizeToFile(text.take(TextToSpeech.getMaxSpeechInputLength()), Bundle(), part, name) != TextToSpeech.SUCCESS) return@with null
            if (withTimeoutOrNull(60_000) { done.await() } == true && part.length() > 44 && part.renameTo(out)) out.path else null } finally { part.delete() }
    }
}
