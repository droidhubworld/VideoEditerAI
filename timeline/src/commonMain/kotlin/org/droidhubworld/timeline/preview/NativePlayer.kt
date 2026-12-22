package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.ImageBitmap
import org.droidhubworld.timeline.model.ChromaKey
import org.droidhubworld.timeline.model.Voice
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Player ke liye ek clip. `path` null / photo = video nahi (tasveer host dikhata hai, samay chalta rahta hai). */
data class PlayClip(val path: String?, val start: Double, val speed: Double, val duration: Double, val volume: Double = 1.0, val fadeIn: Double = 0.0, val fadeOut: Double = 0.0, val sound: String = "",
    val curve: String = "")

private val PHOTO_EXT = setOf("jpg", "jpeg", "png", "webp", "heic", "bmp", "gif")
fun PlayClip.isVideo() = path != null && path.substringAfterLast('.').lowercase() !in PHOTO_EXT

/** Is platform par apna video player hai? (nahi to preview JPEG frames se chalta hai) */
expect val hasNativePlayer: Boolean

/**
 * Poori timeline ka player: `playing` false ho to `time` wala frame dikhata hai; true ho to chalta hai aur
 * `onTime` se samay batata hai, khatam hone par `onEnd`.
 */
@Composable
expect fun NativePlayer(
    clips: List<PlayClip>, music: String?, time: Double, playing: Boolean,
    onTime: (Double) -> Unit, onEnd: () -> Unit, modifier: Modifier,
    /** Abhi dikh rahi clip ka `Filters.look` (12 ank). */
    colorMatrix: FloatArray?,
    /** Voiceover (`source` = asli path). */
    voices: List<Voice> = emptyList(),
    /** Abhi dikh rahi clip ka chroma key. */
    chroma: ChromaKey? = null,
    /** Cut out ka is pal wala mask. */
    matte: ImageBitmap? = null,
)
