package com.jugnuclip.app.timeline

import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.TimelineModel
import com.jugnuclip.app.engine.Engine

/**
 * Kai videos/photos chunne wala system dialog; desktop `main` aur Android `MainActivity` dete hain. null = is platform par nahi.
 * `dest`: phone par files yahan (project ke andar) copy hoti hain; desktop ise nahi dekhta (copy nahi karta).
 */
object MultiPick {
    var handler: (suspend (dest: String?, imagesOnly: Boolean) -> List<String>)? = null
    /** Sirf in extension ki files (awaaz, subtitles). null = ye kism yahan nahi (editor ka apna Picker chale); phone sirf subtitle deta hai. */
    /** Phone ke gaane (`TimelineHost.phoneSongs`); null = ye system par nahi. */
    var songs: (suspend (ask: Boolean) -> List<org.droidhubworld.timeline.host.PhoneSong>?)? = null
    /** Gaana `dest` folder me copy (null = sirf sunne ke liye). */
    var takeSong: (suspend (org.droidhubworld.timeline.host.PhoneSong, dest: String?) -> String?)? = null
    /** `TimelineHost.hear`. */
    var hear: ((path: String, onEnd: () -> Unit) -> (() -> Unit)?)? = null
    /** File (gaana ya video) ka itna hissa seedhe wahin se bajao: pehle kaatne ka intezaar nahi. Lautta hai rokne wala. */
    var hearPart: ((path: String, from: Double, seconds: Double, onEnd: () -> Unit) -> (() -> Unit)?)? = null
    /** `TimelineHost.blankPicture`: is path par kaali tasveer (na ho to banao). */
    var blank: ((path: String) -> Boolean)? = null
    /** `TimelineHost.colorPicture`: is path par poori ek rang (0xRRGGBB) ki tasveer, `w` x `h` (na ho to banao). */
    var paint: ((path: String, rgb: Int, w: Int, h: Int) -> Boolean)? = null
    /** Editor ki bani tasveerein (Draw tool) likhna: path aur bytes. */
    var write: (suspend (path: String, bytes: ByteArray) -> Boolean)? = null
    var files: (suspend (types: Set<String>) -> List<String>?)? = null
}

internal fun mediaFolder(project: String) = project.takeIf { it.isNotBlank() }?.let { it.trimEnd('/') + "/input/raw" }

internal val PHOTOS = setOf("jpg", "jpeg", "png", "webp", "heic", "bmp", "gif")

/** Video poori lambai, photo 3s; lambai na pata ho to 5s. */
internal fun clipFor(path: String, length: Double?): Clip {
    val photo = path.substringAfterLast('.').lowercase() in PHOTOS
    val seconds = if (photo) 3.0 else length?.coerceIn(TimelineModel.MIN, TimelineModel.MAX) ?: 5.0
    return Clip(source = path, duration = TimelineModel.round1(seconds))
}

/** Chuni files: unke folder ko ijazat, lambai naapo, clips banao. Files copy nahi hoti. */
internal suspend fun importClips(engine: Engine, paths: List<String>): List<Clip> {
    paths.map { it.substringBeforeLast('/') }.distinct().forEach { runCatching { engine.allowFolder(it) } }
    return paths.map { clipFor(it, runCatching { engine.mediaDuration(it) }.getOrNull()) }
}
