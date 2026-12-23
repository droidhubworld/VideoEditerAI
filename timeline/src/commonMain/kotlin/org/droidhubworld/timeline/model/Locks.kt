package org.droidhubworld.timeline.model

/** Kaun si aawaz kis patti ki (desktop timeline ke naam). */
enum class Sound { AUDIO, VOICE, MUSIC }

/** Desktop timeline ke taale: tala lagi cheez na khiskti hai, na kat-ti, na hatti (`Timeline.videoLocked`, `Overlay.locked`, `Voice.locked`). */
object Locks {
    private val VIDEOS = setOf("mp4", "mov", "mkv", "webm", "m4v", "3gp", "avi")

    /** "Extract audio" ki bani file: `camA_audio_<samay>.mp3` (computer par `camA_audio-mp3_<samay>`). */
    private val PULLED = Regex("_audio(-[a-z0-9]+)?_\\d{13}\\.\\w+$")

    fun sound(v: Voice): Sound {
        val name = v.original.ifEmpty { v.source }.substringAfterLast('/')
        return if (name.startsWith("voice-")) Sound.VOICE else if (name.substringAfterLast('.').lowercase() in VIDEOS || PULLED.containsMatchIn(name)) Sound.AUDIO else Sound.MUSIC
    }

    /** `before` se `after` jaate waqt tala lagi cheezein jaisi thi waisi rakho. Kuchh bacha hi na ho to `before` lautta hai. */
    fun keep(before: Timeline, after: Timeline): Timeline {
        // mukhya video badli to baaki cheezein bhi saath khiski hongi: poora badlav wapas
        if (before.videoLocked && before.clips != after.clips) return before
        // patti ka number (`lane`) doosri patti jodne se badal sakta hai: wo chhed-chhad nahi
        fun pictures(t: Timeline) = t.overlays.filter { it.locked }.map { it.copy(lane = 0) }
        fun sounds(t: Timeline) = t.voices.filter { it.locked }.map { it.copy(lane = 0) }
        return after.copy(
            overlays = if (pictures(before) == pictures(after)) after.overlays else before.overlays,
            voices = if (sounds(before) == sounds(after)) after.voices else before.voices,
        )
    }
}

/** Timeline ke nishaan. */
object Markers {
    /** `at` par nishaan lagao; `near` second ke andar pehle se ho to wahi hatao. */
    fun toggle(t: Timeline, at: Double, near: Double): Timeline {
        val old = t.markers.filter { kotlin.math.abs(it - at) <= near }
        return t.copy(markers = if (old.isNotEmpty()) t.markers - old.toSet() else (t.markers + kotlin.math.round(at * 1000) / 1000).sorted())
    }
}
