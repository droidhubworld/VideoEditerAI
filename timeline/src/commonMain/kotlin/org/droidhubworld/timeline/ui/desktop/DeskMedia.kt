package org.droidhubworld.timeline.ui.desktop

import androidx.compose.runtime.mutableStateMapOf
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.*

internal enum class MediaType { VIDEO, IMAGE, AUDIO }

/** Media panel ka ek khana. `overlay` = video ke upar lagi cheez. */
internal data class MediaItem(val source: String, val type: MediaType, val overlay: Boolean = false)

private val VIDEOS = setOf("mp4", "mov", "m4v", "mkv", "avi", "webm", "3gp")
private val IMAGES = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")
private val AUDIOS = setOf("mp3", "wav", "m4a", "aac")

/** File ke naam se; anjaan ho to null. */
internal fun mediaType(source: String): MediaType? = when (source.substringAfterLast('.').lowercase()) {
    in VIDEOS -> MediaType.VIDEO; in IMAGES -> MediaType.IMAGE; in AUDIOS -> MediaType.AUDIO; else -> null
}

/** Timeline ka saara media: clips, folder ki files, overlay, awaaz. */
internal fun mediaItems(t: Timeline, folder: List<String>): List<MediaItem> {
    val main = t.clips.map { it.source }.filter { it.isNotBlank() }.distinct()
    val rest = folder.filter { n -> main.none { it.substringAfterLast('/') == n.substringAfterLast('/') } }
    val over = t.overlays.map { it.source }.filter { !Stickers.isSticker(it) }.distinct()
    val sound = (t.voices.map { it.file } + listOfNotNull(t.music) + t.shelf.filterValues { it != "sfx" }.keys).distinct()
    return ((main + rest).map { MediaItem(it, mediaType(it) ?: MediaType.VIDEO) } + over.map { MediaItem(it, mediaType(it) ?: MediaType.IMAGE, overlay = true) } +
        sound.filter { mediaType(it) == MediaType.AUDIO }.map { MediaItem(it, MediaType.AUDIO) }).distinct()
}

/** Panel se hataya hua? (khali naam = hataya; timeline par ho to phir bhi dikhta hai) */
internal fun Timeline.dropped(source: String) = names[source] == ""

/** Media ka naam: user ka diya hua, warna file ka (import ke waqt lage number ke bina). */
internal fun Timeline.nameOf(source: String) = names[source]?.ifEmpty { null } ?: source.substringAfterLast('/').replace(Regex("^\\d{13}-"), "")

/** `source` ko timeline se hatao (file disk par rehti hai). */
internal fun withoutMedia(t: Timeline, item: MediaItem): Timeline {
    var r = t
    if (item.overlay) r = r.copy(overlays = r.overlays.filter { it.source != item.source })
    else if (item.type == MediaType.AUDIO) r = r.copy(voices = r.voices.filter { it.file != item.source }, music = r.music.takeIf { it != item.source }, shelf = r.shelf - item.source)
    else for (i in t.clips.indices.reversed()) if (t.clips[i].source == item.source) r = TimelineModel.delete(r, i)
    return r
}

/** File kitni lambi; ek baar poochho. 0 = pata nahi. */
internal object MediaLength {
    private val known = mutableStateMapOf<String, Double>()
    fun of(path: String?) = path?.let { known[it] } ?: 0.0
    suspend fun load(host: TimelineHost, path: String): Double = known.getOrPut(path) { host.audioLength(path) ?: 0.0 }
}

/** Nayi clip kis number par jaye agar `at` second par chhodi. */
internal fun insertAt(t: Timeline, at: Double): Int { val starts = TimelineModel.starts(t); return t.clips.indices.count { starts[it] + t.clips[it].duration / 2 < at } }

/** Chhodne par cheez kis second se shuru hogi (video / photo do clips ke beech, baaki wahin). */
internal fun dropSecond(t: Timeline, item: MediaItem?, at: Double): Double =
    if (item == null || item.overlay || item.type == MediaType.AUDIO) at else { val i = insertAt(t, at); TimelineModel.starts(t).getOrNull(i) ?: t.totalSeconds }

/** `item` ko `at` second par jodo (null = aakhir me; awaaz shuru se). Awaaz ke liye pehle koi clip chahiye. */
internal suspend fun addMedia(host: TimelineHost, t: Timeline, item: MediaItem, at: Double?, lane: Int = 0): Timeline {
    val path = host.resolve(t, item.source) ?: item.source
    val length = if (item.type == MediaType.IMAGE) 0.0 else MediaLength.load(host, path)
    if (item.type == MediaType.AUDIO) {
        val start = (at ?: 0.0).coerceIn(0.0, maxOf(0.0, t.totalSeconds - Voices.SHORTEST))
        val room = t.totalSeconds - start
        if (room < Voices.SHORTEST) return t
        return Voices.add(t, Voice(item.source, start, if (length > 0) minOf(length, room) else room, total = length, lane = lane))
    }
    if (item.overlay) return TimelineModel.addOverlay(t, item.source, at ?: 0.0, length = length)
    val seconds = if (item.type == MediaType.IMAGE) 3.0 else if (length > 0) length.coerceIn(TimelineModel.MIN, TimelineModel.MAX) else 5.0
    return insertClips(t, listOf(Clip(source = item.source, duration = TimelineModel.round1(seconds))), at)
}

/** Purane project ki ek lambi music (`Timeline.music`) ko bhi aam patti bana do, taaki kati / khiskayi ja sake. */
internal suspend fun looseMusic(host: TimelineHost, t: Timeline): Timeline {
    val music = t.music?.takeIf { it.isNotBlank() } ?: return t
    val length = host.audioLength(host.resolve(t, music) ?: music) ?: 0.0
    return Voices.add(t.copy(music = null), Voice(music, 0.0, if (length > Voices.SHORTEST) minOf(length, t.totalSeconds) else t.totalSeconds, total = length))
}

internal fun insertClips(t: Timeline, clips: List<Clip>, at: Double?) = TimelineModel.insert(t, clips, if (at == null) t.clips.size else insertAt(t, at))
