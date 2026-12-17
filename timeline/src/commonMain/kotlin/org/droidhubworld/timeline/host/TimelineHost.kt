package org.droidhubworld.timeline.host

import androidx.compose.runtime.Composable
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.Timeline

/** Preview ki aawaz ke liye timeline ka ek hissa (`path` khali = khamoshi). */
data class PreviewClip(val path: String, val start: Double, val speed: Double, val duration: Double)

enum class MediaKind { CLIP, MUSIC }

/** Editor ko jo cheezein app se chahiye: media kahan hai, uski tasveer/aawaz, aur file chunna. */
interface TimelineHost {
    /** `source` ka asli path; na mile to null. */
    fun resolve(timeline: Timeline, source: String): String?

    /** Ek frame ki JPEG bytes. */
    suspend fun frame(path: String, seconds: Double): ByteArray

    /** `from` second se `seconds` (speed lagne ke baad) tak 24 fps ke JPEG frames. */
    suspend fun previewFrames(path: String, from: Double, seconds: Double, speed: Double, onFrame: suspend (ByteArray) -> Unit)

    /** Poori timeline ki aawaz `from` se (PCM s16le, stereo, 44100); null = bina aawaz. */
    suspend fun previewAudio(clips: List<PreviewClip>, music: String?, from: Double): ByteArray? = null

    /** Is timeline ke liye maujood videos (`Clip.source` jaise naam). */
    suspend fun mediaLibrary(timeline: Timeline): List<String> = emptyList()

    /** Kai videos/photos ek saath chuno, poori lambai wali clips. null = ye host nahi karta (tab `Picker` chalega). */
    suspend fun pickClips(timeline: Timeline): List<Clip>? = null

    /** File chunne ka dialog; `onPick` ko `Clip.source` / music ka path do. */
    @Composable
    fun Picker(kind: MediaKind, timeline: Timeline, onPick: (String) -> Unit, onClose: () -> Unit)
}
