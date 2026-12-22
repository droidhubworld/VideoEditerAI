package org.droidhubworld.timeline.host

import org.droidhubworld.timeline.model.Voice
import org.droidhubworld.timeline.model.Caption
import org.droidhubworld.timeline.model.SpeechPart
import androidx.compose.runtime.Composable
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.Timeline

/** Preview ki aawaz ke liye timeline ka ek hissa (`path` khali = khamoshi). */
data class PreviewClip(val path: String, val start: Double, val speed: Double, val duration: Double, val volume: Double = 1.0, val fadeIn: Double = 0.0, val fadeOut: Double = 0.0, val sound: String = "")

enum class MediaKind { CLIP, MUSIC, IMAGE }

/** Mic se record. `start` ijazat maangta hai (na mile to false); `stop` bani hui file ka path deta hai. */
interface VoiceRecorder {
    suspend fun start(timeline: Timeline): Boolean
    fun stop(): String?
    /** Roko aur bani hui file bhi hata do. */
    fun discard() { stop() }
    /** Mic ke naam; khali = is platform par chunna nahi hota. */
    val inputs: List<String> get() = emptyList()
    /** Chuna hua mic (khali = system wala). */
    var input: String get() = ""; set(_) {}
    /** Record ke dauran aawaz kitni tez, 0..1. */
    val level: Float get() = 0f
}

/** App ke saath aane wala sound effect; `kind` `Shelves.SOUNDS` me se. */
data class LibrarySound(val path: String, val kind: String, val seconds: Double)

/** Editor ko jo cheezein app se chahiye: media kahan hai, uski tasveer/aawaz, aur file chunna. */
interface TimelineHost {
    /** `source` ka asli path; na mile to null. */
    fun resolve(timeline: Timeline, source: String): String?

    /** Ek frame ki JPEG bytes. */
    suspend fun frame(path: String, seconds: Double): ByteArray

    /** Bilkul usi pal ka frame (transition ke liye); `frame` paas ka keyframe de sakta hai. */
    suspend fun exactFrame(path: String, seconds: Double): ByteArray = frame(path, seconds)

    /** `from` second se `seconds` (speed lagne ke baad) tak 24 fps ke JPEG frames. */
    suspend fun previewFrames(path: String, from: Double, seconds: Double, speed: Double, onFrame: suspend (ByteArray) -> Unit)

    /** Timeline ki aawaz `from` se aakhir tak (PCM s16le, stereo, 44100), tukdon me: lambi video ki poori aawaz yaad me nahi rakhi jati. */
    suspend fun previewAudio(clips: List<PreviewClip>, music: String?, from: Double, voices: List<Voice> = emptyList(), limiter: Boolean = false, onSound: suspend (ByteArray) -> Unit) {}

    /** null = is platform par recording nahi. */
    val recorder: VoiceRecorder? get() = null

    /** Is timeline ke liye maujood videos (`Clip.source` jaise naam). */
    suspend fun mediaLibrary(timeline: Timeline): List<String> = emptyList()

    /** Kai videos/photos ek saath chuno, poori lambai wali clips. null = ye host nahi karta (tab `Picker` chalega). */
    suspend fun pickClips(timeline: Timeline): List<Clip>? = null

    /** `path` ke `start` se `seconds` ka ulta video banao; nayi file ka path. null = nahi bana / host nahi karta. */
    suspend fun reverse(path: String, start: Double, seconds: Double, onProgress: (Int) -> Unit): String? = null

    /** `path` ke `seconds` wale pal ki poore naap ki tasveer; nayi file ka path. null = nahi bani / host nahi karta. */
    suspend fun still(path: String, seconds: Double): String? = null

    /** `effects` (`AudioFx`) lagi aawaz wali nayi file (video wahi); nahi bana / host nahi karta to null. */
    suspend fun processAudio(path: String, effects: String, onProgress: (Int) -> Unit): String? = null

    /** Overlay ki tasveer poori (PNG ki paardarshita ke saath). */
    suspend fun image(path: String): ByteArray = frame(path, 0.0)

    /** Sirf tasveerein chunne ka system dialog; null = ye host nahi karta (tab `Picker(IMAGE)` chalega). */
    suspend fun pickImages(timeline: Timeline): List<String>? = null

    /**
     * Har tukde ki bol (source ke second me), usi kram me. `language` = "auto" / "hi" / "en"…; `translate` = English me.
     * null = ye host captions nahi banata.
     */
    suspend fun transcribe(parts: List<SpeechPart>, language: String, translate: Boolean, onProgress: (Int) -> Unit): List<List<Caption>>? = null

    /** Aawaz ki file kitne second ki hai (null = pata nahi). */
    suspend fun audioLength(path: String): Double? = null

    /** Ek halka vibration (beat / guide par pahunchne ka ishara). */
    fun buzz() {}

    /** Gaane ke beat, file ke second me; khali = is platform par nahi. */
    suspend fun beats(path: String): List<Double> = emptyList()

    /** Aawaz ka tukda (video ho to uski aawaz): mono, 8000 Hz, s16le. null = ye host nahi deta (tab lehar sajawati rahti hai). */
    suspend fun pcm(path: String, from: Double, seconds: Double): ByteArray? = null

    /** Khinch kar daali gayi files ki clips (poori lambai, ijazat ke saath); aawaz ki file bhi aa sakti hai. */
    suspend fun clipsFrom(paths: List<String>): List<Clip> = paths.map { Clip(source = it) }

    /** Finder / Explorer me file dikhao; false = nahi mili. */
    suspend fun showInFolder(path: String): Boolean = false

    /** Chhota sandesh (phone par toast). */
    fun message(text: String) {}

    /** Ulta video aur awaaz ke effect wali nayi file yahan ban sakti hai? Na ho to "jald aayega". */
    val canMakeFiles: Boolean get() = false

    /** Sirf ulta video (desktop par ye bana hai, awaaz ke effect abhi nahi). */
    val canReverse: Boolean get() = canMakeFiles

    /** Is device ka sabse bada export (chhoti taraf ke pixel): phone 1080 / 2160, desktop 4320. */
    fun maxExportHeight(): Int = 4320

    /** Cut out ke mask banao (`Cutout`). true = ban gaye, false = nakam, null = yahan pehle se nahi bante (export me bante hain). */
    suspend fun cutout(path: String, from: Double, seconds: Double, onProgress: (Int) -> Unit): Boolean? = null

    /** Cut out ka saaman abhi download hona baaki hai? (tabhi dialog me download wali baat dikhe) */
    suspend fun cutoutDownload(): Boolean = false
    /** Us pal ka mask (PNG); null = nahi hai. */
    suspend fun matte(path: String, seconds: Double): ByteArray? = null

    /** System ka dialog, ek saath kai files, sirf in extension ki (ijazat ke saath). null = ye host nahi karta. */
    suspend fun pickFiles(types: Set<String>): List<String>? = null

    /** Chhoti text file (subtitles) ka matn; na padhi jaye to null. */
    suspend fun readText(path: String): String? = null

    /** Is project me record ki hui saari awaazein, purani pehle (timeline par ho ya na ho). */
    suspend fun recordings(): List<String> = emptyList()

    /** App ke apne sound effects; khali = is platform par nahi. */
    suspend fun sounds(): List<LibrarySound> = emptyList()

    /** App ki yaad, project ki nahi: presets, pasand, script. */
    fun recall(key: String): String? = null
    fun keep(key: String, value: String) {}

    /** File chunne ka dialog; `onPick` ko `Clip.source` / music ka path do. */
    @Composable
    fun Picker(kind: MediaKind, timeline: Timeline, onPick: (String) -> Unit, onClose: () -> Unit)
}
