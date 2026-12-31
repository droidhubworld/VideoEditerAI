package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.ImageBitmap
import org.droidhubworld.timeline.model.ChromaKey
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.droidhubworld.timeline.model.CropRect

/** Ye kata overlay neeche ki main clip ka hi, usi pal ka hai (`twinStart`): apna player nahi, main player ka frame. Maan = main clip file me kahan se shuru; null = nahi. */
/** Bina kata overlay jo main video ke usi frame se banta hai: poori tasveer ka aakar (chaudai / unchai). null = kata hua, uska mask chahiye. */
val LocalTwinShape = androidx.compose.runtime.compositionLocalOf<Float?> { null }
val LocalTwin = androidx.compose.runtime.compositionLocalOf<Double?> { null }

/**
 * Video overlay ka apna chhota player (`hasNativePlayer` wali jagah par; baaki jagah frame tasveer bante hain).
 * `at` = source me kahan (second). `window` = source ka dikhne wala hissa, `look` = `Filters.look` (12 ank).
 */
@Composable
expect fun OverlayVideo(
    path: String, at: Double, playing: Boolean, speed: Double, volume: Double,
    window: CropRect, alpha: Float, look: FloatArray?, modifier: Modifier, chroma: ChromaKey? = null, matte: ImageBitmap? = null, blur: Float = 0f,
    /** `Blend.IDS` me se. */
    blend: String = "",
    /** `matte` sirf cut out ka hai: chalte video me har frame apna mask (`MatteStore`, `Cutout.source` ka raasta) khud chune, ghadi ke farak se kinara peechhe na chhoote. */
    mattes: String? = null,
    /** Kati cheez ki lakeer ka rang (`strokedMatte`). */
    ink: Int = 0,
    /** Motion blur, asli tasveer par (kaat aur mask se pehle). */
    smear: org.droidhubworld.timeline.model.MotionBlur? = null,
    /** Graphs / pahiye (`Grade.table(256)`), rang wale matrix (`look`) ke baad. */
    table: List<FloatArray>? = null, cube: org.droidhubworld.timeline.model.Lut? = null,
)
