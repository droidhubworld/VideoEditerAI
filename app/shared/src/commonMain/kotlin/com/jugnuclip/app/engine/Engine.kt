package com.jugnuclip.app.engine

import org.droidhubworld.timeline.model.Voice
import org.droidhubworld.timeline.host.PreviewClip
import kotlinx.coroutines.flow.Flow
import com.jugnuclip.app.model.CheckResult
import com.jugnuclip.app.model.CloudSettings
import com.jugnuclip.app.model.EngineEvent
import com.jugnuclip.app.model.KeywordRule
import com.jugnuclip.app.model.SetupStatus

data class JobInfo(val id: String, val script: String, val status: String, val exitCode: Int?) {
    val running get() = status == "running"
}

data class FileEntry(val name: String, val path: String, val kind: String, val size: Long)
data class Project(val name: String, val path: String, val hasFinal: Boolean, val modified: Long)
/** User ka banaya project (naam + tareekh), local suchi me. */
/** path = is project ka folder (banate waqt chuna, fix). raw = kachche videos ka folder (Text2Reel me chunte hain). */
/** Project hatate waqt faltu files: kitni, kitna size (bytes), aur kaun si final files rahengi. */
data class CleanupInfo(val count: Int, val bytes: Long, val keeps: List<String>)

data class AppProject(val id: String, val name: String, val path: String, val raw: String, val createdAt: Long, val updatedAt: Long)
/** `slots` ka `source` = `Molds.name`; `pictures` = unki chhoti tasveerein, usi kram me. */
data class SavedTemplate(val id: String, val name: String, val seconds: Double, val slots: List<org.droidhubworld.timeline.model.Molds.Slot>, val pictures: List<String>, val createdAt: Long)
data class FileListing(val path: String, val parent: String?, val items: List<FileEntry>)

/**
 * Screens sirf is interface se baat karti hain. Desktop aur Android dono me Ktor server wala
 * `HttpEngine` chalega (agla step); isliye UI code ek hi rehta hai.
 */
/** Free user ke vigyapan: chaalu hain, aur taiyari wala loader kam se kam kitne second rahe. */
data class AdConfig(val enabled: Boolean = true, val waitSec: Int = DEFAULT_WAIT) {
    companion object { const val DEFAULT_WAIT = 5 }
}

/** `faces` = (second, sabse bade chehre ki unchai 0..1). */
class Look(val frames: List<org.droidhubworld.timeline.model.Blueprint.Frame>, val faces: List<Pair<Double, Double>>)

/** `temp` = asthayi files; `unused` = app ki banayi files jinhe koi project istemal nahi karta. */
data class StorageUse(val temp: Long, val unused: Long)

interface Engine {
    /** Is device ka sabse bada export (chhoti taraf ke pixel). Phone par encoder se poochhkar chhota. */
    fun maxExportHeight(): Int = 4320
    /** Reverse aur awaaz ke effect (nayi file) is engine me bane hain? */
    val canMakeFiles: Boolean get() = false
    /** `Remake` ka ye kaam yahan ho sakta hai? */
    fun canRemake(how: String): Boolean = false
    suspend fun doctor(): List<CheckResult>
    suspend fun startJob(script: String, args: List<String>): JobInfo
    /** Job ki saari events (purani bhi), job khatam hone par flow band. */
    fun events(jobId: String): Flow<EngineEvent>
    suspend fun job(jobId: String): JobInfo
    suspend fun stop(jobId: String)
    /** Text ko file banao. `projectPath` diya to project ke `input/text.txt` me (hamesha ek hi file, naya text use badal deta hai); warna ऐप ke private folder me. */
    suspend fun saveText(content: String, projectPath: String? = null): String
    /** ऐप ke andar ek naam wala input/output folder (phone par bina project wale औज़ार ke liye). Desktop par null. `clear` = pehle khaali karo. */
    suspend fun inputFolder(name: String, clear: Boolean = false): String? = null
    suspend fun openFolder(path: String)
    /** Finder / Explorer me file dikhao (desktop); false = file nahi mili. */
    suspend fun revealFile(path: String): Boolean = false
    /** Cloud ka /v1/social (YouTube, Instagram, Facebook ka khata): JSON jawab, galti par exception. */
    /** "Koi dikkat batayein": likhawat developer ko. false = nahi gayi. */
    suspend fun report(text: String): Boolean = false
    /** (naya version, kahan se milega); null = pata nahi chala. `appVersion` = ye wala. */
    suspend fun latest(): Pair<String, String>? = null
    val appVersion: String get() = ""
    /** Cloud ka /v1/projects (`CloudProjects`). Galti par EngineException, `code` = cloud ka jawab ("login", "cloudFull", "changed" ...). */
    suspend fun cloudProjects(method: String, path: String, body: ByteArray? = null): ByteArray = throw EngineException("cloud", "notSetUp")
    suspend fun social(method: String, path: String): String = throw EngineException("notSetUp")
    /** User ke chune folder ko ऐप ke padhne/likhne ki ijazat (workspace ke bahar ho to). */
    suspend fun allowFolder(path: String)
    /** App ke apne sound effects (desktop server ke paas); khali = nahi. */
    suspend fun sounds(): List<org.droidhubworld.timeline.host.LibrarySound> = emptyList()
    /** Form ki yaad (paste kiya text jaisi cheezein) ऐप band hone ke baad bhi: server ke private folder me. */
    suspend fun loadForms(): Map<String, String>
    suspend fun saveForms(values: Map<String, String>)
    suspend fun projects(): List<Project>
    /** User ke apne projects (local suchi). Naya pehle. */
    suspend fun myProjects(): List<AppProject>
    /** Naya project. Galti par EngineException: message = server ka text, `code` ke liye EngineException.code. */
    suspend fun createProject(name: String, path: String): AppProject
    suspend fun setProjectRaw(id: String, raw: String): AppProject
    suspend fun deleteProject(id: String, cleanup: Boolean = false)
    suspend fun projectCleanup(id: String): CleanupInfo
    suspend fun listFiles(path: String? = null): FileListing
    suspend fun readText(path: String): String
    /** Sirf reel.json save hoti hai. */
    suspend fun writeText(path: String, content: String)
    /** Video/photo ke ek frame ki JPEG bytes. */
    suspend fun thumbnail(path: String, seconds: Double = 0.0): ByteArray
    fun fileUrl(path: String): String
    /** Video ki lambai (second); na pata ho to null. */
    /** Usi pal ka frame (`thumbnail` paas ka keyframe de sakta hai). */
    suspend fun frameAt(path: String, seconds: Double): ByteArray = thumbnail(path, seconds)

    /** Preview ka ruka frame, `previewWidth` chauda. */
    suspend fun previewFrame(path: String, seconds: Double): ByteArray = thumbnail(path, seconds)
    var previewWidth: Int
        get() = 360
        set(value) {}

    /** Tasveer file jaisi hai (overlay ke liye; PNG ki paardarshita bani rahe). */
    suspend fun imageBytes(path: String): ByteArray = thumbnail(path, 0.0)

    suspend fun mediaDuration(path: String): Double? = null
    /** Preview ke liye `from` second se `seconds` (speed lagane ke baad) tak 24 fps ke JPEG frames, ek-ek karke. */
    suspend fun previewFrames(path: String, from: Double, seconds: Double, speed: Double, onFrame: suspend (ByteArray) -> Unit) {
        throw UnsupportedOperationException("preview frames")
    }
    /** Poori reel ki aawaz `from` second se (PCM s16le, stereo, 44100 Hz); null = is platform par nahi. */
    /** Clip ka ulta roop `dest` folder me; nayi file ka path. null = is platform par nahi / nahi bana. */
    /** GIF ko mp4 video banao (overlay ki tarah chalane ke liye); nayi file ka path, na bane to null. */
    suspend fun gifToVideo(dest: String, path: String): String? = null

    /** Badi video ki halki copy banana yahan user chunta hai? (phone par preview apne aap banata hai) */
    val lightCopies: Boolean get() = false
    /** Editor me chalane ke liye halki copy (`previewFrames` khud use leta hai). */
    suspend fun lightCopy(path: String, onProgress: (Int) -> Unit): Boolean = false
    suspend fun dropLightCopies() {}

    suspend fun remake(dest: String, path: String, start: Double, seconds: Double, how: String, onProgress: (Int) -> Unit): String? = null

    /** `seconds` wale pal ki poore naap ki tasveer `dest` folder me; nayi file ka path, na bane to null. */
    suspend fun still(dest: String, path: String, seconds: Double): String? = null

    /** User ke apne template (`Molds`), naye pehle. Yahan na ho sakein to `canTemplate` = false. */
    val canTemplate: Boolean get() = false
    suspend fun templates(): List<SavedTemplate> = emptyList()
    /** `reel` = project ki reel.json; `slots` ka `source` asli file, `reel` me unki jagah pehle se `Molds.name`. Baaki files template ke saath rakhi jati hain. */
    suspend fun saveTemplate(project: String, name: String, reel: String, seconds: Double, slots: List<org.droidhubworld.timeline.model.Molds.Slot>): Boolean = false
    /** Template ki rakhi files `project` me; lautti hai us project ki reel.json (badalne wali jagah abhi khali). */
    suspend fun useTemplate(id: String, project: String): String? = null
    suspend fun deleteTemplate(id: String) {}

    /** Wahi tasveer seedhe phone ki gallery me (`TimelineHost.saveFrame`). */
    val canSaveFrame: Boolean get() = false
    suspend fun saveFrame(path: String, seconds: Double): Boolean = false
    /** Video ki aawaz is roop me ("aac" / "mp3" / "wav") phone ke Music me rakhi ja sakti hai? */
    fun canSaveSound(type: String): Boolean = false
    /** `path` ka itna hissa, sirf aawaz, phone ke Music/JugnuClip me `name` se. Ho gaya to true. */
    suspend fun saveSound(path: String, from: Double, seconds: Double, type: String, name: String, onProgress: (Int) -> Unit): Boolean = false

    /** `TimelineHost.tests` / `say`: sirf maalik ke chune khate. */
    val canTest: Boolean get() = false
    suspend fun tests(): List<org.droidhubworld.timeline.model.EditorTest>? = null
    suspend fun testResult(id: String, status: String): Boolean = false
    suspend fun say(text: String, hindi: Boolean): Boolean = false

    /** `TimelineHost.speakers` / `speak`. */
    suspend fun speakers(): List<org.droidhubworld.timeline.host.Speaker> = emptyList()
    suspend fun speak(dest: String, text: String, speaker: String, rate: Double): String? = null
    suspend fun processAudio(dest: String, path: String, effects: String, onProgress: (Int) -> Unit): String? = null

    /** Ek halka vibration; sirf phone par. */
    fun buzz() {}

    /** Aawaz ka tukda: mono, 8000 Hz, s16le; null = is platform par nahi. */
    suspend fun pcm(path: String, from: Double, seconds: Double): ByteArray? = null

    /** Gaane ke beat (second me); khali = is platform par nahi. */
    suspend fun beatLevels(path: String): List<Float> = emptyList()
    /** "Video dekhkar banao" is device par hai? */
    /** "Make one like this" dikhana hai? Server tay karta hai; badal sakta hai, isliye UI me `SessionState.canLook` padho. */
    val canLook: Boolean get() = false
    /** Maalik ke "reel log" ke liye: kya samjha, kya nahi. Maalik ne band rakha ho ya user ne ginti bhejna band kiya ho to kuchh nahi jata. */
    suspend fun lookReport(body: kotlinx.serialization.json.JsonObject) {}
    /** Project ka `input/ref` folder (reference ki copy) hatao; aur koi folder nahi. */
    /** Tutorial ki screen par likhe shabd, har second; null = is phone par padhne wala (abhi) nahi. */
    suspend fun readScreens(path: String, from: Double, seconds: Double, /** Padhne wala saaman utar raha hai: %, -1 = pata nahi. */ onReader: (Int) -> Unit = {}, onProgress: (Int) -> Unit = {}): List<org.droidhubworld.timeline.model.TutorialSteps.Screen>? = null
    /** Video ki awaaz (`from` se `seconds`) alag file me, `folder` ke andar; null = awaaz nahi. */
    suspend fun soundOf(video: String, from: Double, seconds: Double, folder: String, name: String): String? = null
    suspend fun dropReference(path: String) {}
    /** Chhote frame aur chehre (`Blueprint`); `spans` khali = photo. */
    suspend fun look(path: String, spans: List<Pair<Double, Double>>, step: Double, facesEvery: Double, onProgress: (Int) -> Unit = {}): Look = throw EngineException("unsupported")

    suspend fun cutout(path: String, from: Double, seconds: Double, onProgress: (Int) -> Unit): Boolean? = null
    suspend fun cutoutDownload(): Boolean = false

    suspend fun followReady(path: String, from: Double, seconds: Double) {}
    suspend fun follow(path: String, from: Double, seconds: Double, marks: List<org.droidhubworld.timeline.model.Marked>, onProgress: (Int) -> Unit): String? = null
    suspend fun matte(path: String, seconds: Double): ByteArray? = null

    /** Jagah jo saaf ho sakti hai; null = is platform par nahi. */
    suspend fun storageUse(): StorageUse? = null
    /** Saaf karo; khali hue bytes, ya null agar koi kaam chal raha hai. */
    suspend fun cleanStorage(): Long? = null

    suspend fun previewAudio(clips: List<PreviewClip>, music: String?, from: Double, voices: List<Voice> = emptyList(), limiter: Boolean = false, onSound: suspend (ByteArray) -> Unit) {}

    // --- setup, settings, keywords ---
    /** Phone: smart clip-matching ke file utre hue hain? (desktop par nahi poochha jata) */
    suspend fun clipReady(): Boolean = false
    suspend fun setupStatus(): SetupStatus
    suspend fun settings(): CloudSettings
    /** Sirf diye hue fields badalte hain. `shareKeywords`: true/false = faisla; clearShare = dobara "poocha nahi" par le jao. */
    suspend fun saveSettings(cloudUrl: String? = null, apiKey: String? = null, shareKeywords: Boolean? = null, shareUsage: Boolean? = null, toolsParent: String? = null, workspace: String? = null)
    /** Nayi notifications (har ek sirf ek baar aati hai). */
    /** Login se chaabi lao. Lautata: null = ho gaya; "badLogin", "keyRevoked", "tooMany" ya error ka text. */
    suspend fun loginForKey(email: String, password: String): String?
    suspend fun notices(): List<com.jugnuclip.app.model.Notice>
    /** Khate ka plan: "free" ho tabhi vigyapan dikhte hain; kharida hua koi bhi plan = vigyapan nahi. */
    suspend fun plan(): String = "free"
    /** Admin ki setting (free user ke liye). `plan()` ke baad padho. */
    suspend fun adConfig(): AdConfig = AdConfig()
    suspend fun keywords(): List<KeywordRule>
    /** Wapas: true = server ko bhi bheja gaya (user ki ijazat se). */
    suspend fun addKeyword(rule: KeywordRule): Boolean
    suspend fun removeKeyword(index: Int)
    /** Wapas: true = server se naya bg_keywords.json aaya. */
    suspend fun syncKeywords(): Boolean
}
