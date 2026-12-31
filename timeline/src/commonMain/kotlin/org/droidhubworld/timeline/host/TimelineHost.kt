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
/** Phone me pehle se rakha gaana; `id` = host ka pata (`takeSong` use file bana deta hai). */
data class PhoneSong(val id: String, val name: String, val seconds: Double)

data class LibrarySound(val path: String, val kind: String, val seconds: Double)

/** Bolne wali ek aawaz: `lang` = "hi", "en"... ; `online` = internet chahiye. */
data class Speaker(val id: String, val lang: String, val online: Boolean = false)

/** Editor ko jo cheezein app se chahiye: media kahan hai, uski tasveer/aawaz, aur file chunna. */
interface TimelineHost {
    /** `source` ka asli path; na mile to null. */
    fun resolve(timeline: Timeline, source: String): String?

    /** Ek frame ki JPEG bytes. */
    suspend fun frame(path: String, seconds: Double): ByteArray

    /** Bilkul usi pal ka frame (transition ke liye); `frame` paas ka keyframe de sakta hai. */
    suspend fun exactFrame(path: String, seconds: Double): ByteArray = frame(path, seconds)

    /** Preview me dikhne wala ruka frame; chaudai `previewWidth` jitni. */
    suspend fun previewFrame(path: String, seconds: Double): ByteArray = frame(path, seconds)

    /** View › Preview quality: preview ke frame itne pixel chaude (jahan frame ffmpeg se bante hain). */
    var previewWidth: Int
        get() = 360
        set(value) {}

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

    /** `path` ke `start` se `seconds` ki nayi file (`Remake`: ulta, sthir, narm slow motion, sirf aawaz); null = nahi bani / host nahi karta. */
    /** Badi video ki halki copy user ke kehne par (`PlaybackCopies`); false = player khud sambhalta hai. */
    val lightCopies: Boolean get() = false
    suspend fun lightCopy(path: String, onProgress: (Int) -> Unit): Boolean = false
    suspend fun dropLightCopies() {}

    suspend fun remake(path: String, start: Double, seconds: Double, how: String, onProgress: (Int) -> Unit): String? = null
    /** Ye kaam is device par ho sakta hai? */
    fun canRemake(how: String): Boolean = false

    /** `path` ke `seconds` wale pal ki poore naap ki tasveer; nayi file ka path. null = nahi bani / host nahi karta. */
    suspend fun still(path: String, seconds: Double): String? = null

    /** Project se user ka apna template ban sakta hai? */
    val canTemplate: Boolean get() = false
    /** `t` ko template bana kar rakho: `slots` = badalne wali cheezein, `sound` = gaana aur aawaz bhi. Ban gaya to true. */
    suspend fun saveTemplate(t: Timeline, name: String, slots: List<org.droidhubworld.timeline.model.Molds.Slot>, sound: Boolean): Boolean = false

    /** Frame ko phone ki gallery me photo bana kar rakhna (`saveFrame`) yahan ho sakta hai? */
    val canSaveFrame: Boolean get() = false
    /** `path` (video ya tasveer) ka `seconds` wala pal, asli naap me, gallery me. Ho gaya to true. */
    suspend fun saveFrame(path: String, seconds: Double): Boolean = false
    /** Aawaz is roop me ("aac" / "mp3" / "wav") phone ke Music me rakhi ja sakti hai? */
    fun canSaveSound(type: String): Boolean = false
    /** `path` ke is hisse ki aawaz phone ke Music me. Ho gaya to true. */
    suspend fun saveSound(path: String, from: Double, seconds: Double, type: String, onProgress: (Int) -> Unit): Boolean = false

    /** `effects` (`AudioFx`) lagi aawaz wali nayi file (video wahi); nahi bana / host nahi karta to null. */
    suspend fun processAudio(path: String, effects: String, onProgress: (Int) -> Unit): String? = null

    /** Overlay ki tasveer poori (PNG ki paardarshita ke saath). */
    suspend fun image(path: String): ByteArray = frame(path, 0.0)

    /** Sirf tasveerein chunne ka system dialog; null = ye host nahi karta (tab `Picker(IMAGE)` chalega). */
    suspend fun pickImages(timeline: Timeline): List<String>? = null
    /** Project me pehle se lagi files se nayi clips (video apni poori lambai). `source` jaisa ka taisa rahe. */
    suspend fun clipsOf(timeline: Timeline, sources: List<String>): List<Clip> = sources.map { Clip(source = it, duration = if (org.droidhubworld.timeline.model.Cutout.isPhoto(it)) 3.0 else 5.0) }

    /**
     * Har tukde ki bol (source ke second me), usi kram me. `language` = "auto" / "hi" / "en"…; `translate` = English me.
     * null = ye host captions nahi banata.
     */
    suspend fun transcribe(parts: List<SpeechPart>, language: String, translate: Boolean, onProgress: (Int) -> Unit): List<List<Caption>>? = null

    /** Aawaz ki file kitne second ki hai (null = pata nahi). */
    suspend fun audioLength(path: String): Double? = null

    /** Phone ke saare gaane, naye pehle. null = ijazat nahi mili; `ask` = ijazat maango. Khali = is host par aisi soochi nahi. */
    suspend fun phoneSongs(ask: Boolean): List<PhoneSong>? = emptyList()
    /** Gaane ki padhne layak file: `keep` = project me copy, warna sirf sunne ke liye. null = nahi khula. */
    suspend fun takeSong(song: PhoneSong, keep: Boolean): String? = null

    /** Aawaz ki file system ke player se sunao (`onEnd` = khatam); lautata hai "band karo". null = ye host nahi karta (tab `PreviewSound`). */
    fun hear(path: String, onEnd: () -> Unit): (() -> Unit)? = null

    /** Poori kaali tasveer (`Ending.FILE`) ka path, project ke andar; null = nahi bana sakta. */
    fun blankPicture(): String? = null

    /** Poori `hex` rang ki tasveer (`ColorClip.file`) ka path, project ke andar; null = nahi bana sakta (tab rang wale dabbe nahi dikhte). */
    fun colorPicture(hex: String, format: String): String? = null

    /** Draw tool ki files (`Drawing`) project me; tasveer ka path lautata hai. null = nahi likhi. */
    suspend fun saveDrawing(name: String, picture: ByteArray, map: ByteArray, notes: String): String? = null

    /** Ek halka vibration (beat / guide par pahunchne ka ishara). */
    fun buzz() {}

    /** Gaane ke beat, file ke second me; khali = is platform par nahi. */
    suspend fun beatLevels(path: String): List<Float> = emptyList()

    /** Aawaz ka tukda (video ho to uski aawaz): mono, 8000 Hz, s16le. null = ye host nahi deta (tab lehar sajawati rahti hai). */
    suspend fun pcm(path: String, from: Double, seconds: Double): ByteArray? = null

    /** Khinch kar daali gayi files ki clips (poori lambai, ijazat ke saath); aawaz ki file bhi aa sakti hai. */
    suspend fun clipsFrom(paths: List<String>): List<Clip> = paths.map { Clip(source = it) }

    /** Finder / Explorer me file dikhao; false = nahi mili. */
    suspend fun showInFolder(path: String): Boolean = false

    /** Chhota sandesh (phone par toast). */
    fun message(text: String) {}

    /** Awaaz ke effect wali nayi file yahan ban sakti hai? Na ho to "jald aayega". */
    val canMakeFiles: Boolean get() = false


    /** Is device ka sabse bada export (chhoti taraf ke pixel): phone 1080 / 2160, desktop 4320. */
    fun maxExportHeight(): Int = 4320

    /** Cut out ke mask banao (`Cutout`). true = ban gaye, false = nakam, null = yahan pehle se nahi bante (export me bante hain). */
    suspend fun cutout(path: String, from: Double, seconds: Double, onProgress: (Int) -> Unit): Boolean? = null

    /** Cut out ka saaman abhi download hona baaki hai? (tabhi dialog me download wali baat dikhe) */
    suspend fun cutoutDownload(): Boolean = false
    /** Brush wali screen khuli: `follow` ke liye frame pehle se taiyar karo (screen band hote hi ruk jata hai). */
    suspend fun followReady(path: String, from: Double, seconds: Double) {}
    /** Brush se chuni cheez (`marks`) ka mask `from` se `seconds` tak har pal banao. Wapas: naya nishaan (`Cutout.custom`); null = nahi bana. */
    suspend fun follow(path: String, from: Double, seconds: Double, marks: List<org.droidhubworld.timeline.model.Marked>, onProgress: (Int) -> Unit): String? = null
    /** Us pal ka mask (PNG); null = nahi hai. */
    suspend fun matte(path: String, seconds: Double): ByteArray? = null

    /** System ka dialog, ek saath kai files, sirf in extension ki (ijazat ke saath). null = ye host nahi karta. */
    suspend fun pickFiles(types: Set<String>): List<String>? = null

    /** Chhoti text file (subtitles) ka matn; na padhi jaye to null. */
    suspend fun readText(path: String): String? = null
    /** Chhoti project (`Compound.inner`) ko ek video banao; null = nahi bani. `unfold` = us video ke andar ki project. */
    suspend fun fold(inner: Timeline, /** Hamesha isi naam ki jagah (dobara = purani ke upar); khali = har cheez apni. */ name: String = "", onProgress: (Int) -> Unit): String? = null
    suspend fun unfold(source: String): Timeline? = null
    val canFold: Boolean get() = false

    /** Is project me record ki hui saari awaazein, purani pehle (timeline par ho ya na ho). */
    suspend fun recordings(): List<String> = emptyList()

    /** App ke apne sound effects; khali = is platform par nahi. */
    suspend fun sounds(): List<LibrarySound> = emptyList()

    /** Is video ke achhe pal (second), `seconds` lambe, `taken` se alag; pehli baar video dekhni padti hai. */
    suspend fun moments(path: String, seconds: Double, taken: List<ClosedFloatingPointRange<Double>>, onProgress: (Int) -> Unit = {}): List<Double> = emptyList()

    /** Likhe hue ko bolne wali aawazein (phone ka apna bolne wala engine); khali = is phone par nahi. */
    suspend fun speakers(): List<Speaker> = emptyList()
    /** `text` bolkar project ki file me; `rate` 1 = aam raftaar. Na bane to null. */
    suspend fun speak(text: String, speaker: String, rate: Double): String? = null

    /** Editor ke test (sirf maalik ke chune khate): suchi (null = nahi mili), nateeja server par, aur abhi bolna (khatm hone tak rukta hai; cancel = chup). */
    val canTest: Boolean get() = false
    suspend fun tests(): List<org.droidhubworld.timeline.model.EditorTest>? = null
    suspend fun testResult(id: String, status: String): Boolean = false
    suspend fun say(text: String, hindi: Boolean): Boolean = false

    /** App ki yaad, project ki nahi: presets, pasand, script. */
    fun recall(key: String): String? = null
    fun keep(key: String, value: String) {}

    /** File chunne ka dialog; `onPick` ko `Clip.source` / music ka path do. */
    @Composable
    fun Picker(kind: MediaKind, timeline: Timeline, onPick: (String) -> Unit, onClose: () -> Unit)
}
