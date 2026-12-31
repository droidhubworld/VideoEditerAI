package com.jugnuclip.app.engine

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.*
import java.util.Locale

/** Abhi bolna (file nahi banti), phone ke apne engine se. Ek engine khula rehta hai: "phir se sunein" turant chale. */
internal object Talker {
    private var tts: TextToSpeech? = null; private var ready: CompletableDeferred<Boolean>? = null
    private suspend fun engine(context: Context): TextToSpeech? {
        val r = ready ?: CompletableDeferred<Boolean>().also { d -> ready = d; tts = TextToSpeech(context.applicationContext) { d.complete(it == TextToSpeech.SUCCESS) } }
        if (withTimeoutOrNull(8000) { r.await() } == true) return tts
        runCatching { tts?.shutdown() }; tts = null; ready = null; return null
    }

    /** Khatm hone tak rukta hai; cancel karte hi chup. false = aawaz nahi ya engine ne mana kiya. */
    suspend fun say(context: Context, text: String, hindi: Boolean): Boolean = withContext(Dispatchers.Main) {
        val t = engine(context) ?: return@withContext false; val lang = if (hindi) "hi" else "en"
        val voice = runCatching { t.voices }.getOrNull().orEmpty().filter { it.locale.language == lang && "notInstalled" !in it.features.orEmpty() }.minWithOrNull(compareBy({ it.isNetworkConnectionRequired }, { it.locale.country != "IN" }, { it.name }))
        if (voice != null) t.voice = voice else if (t.setLanguage(Locale(lang, "IN")) < TextToSpeech.LANG_AVAILABLE) return@withContext false
        val done = CompletableDeferred<Boolean>(); val mine = "test-" + System.nanoTime()
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { if (id == mine) done.complete(true) }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { if (id == mine) done.complete(false) }
            override fun onError(id: String?, code: Int) { android.util.Log.w("Talker", "error $code"); if (id == mine) done.complete(false) } })
        try { t.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), mine) == TextToSpeech.SUCCESS && withTimeoutOrNull(90_000) { done.await() } == true } finally { if (!done.isCompleted) runCatching { t.stop() } }
    }
}
