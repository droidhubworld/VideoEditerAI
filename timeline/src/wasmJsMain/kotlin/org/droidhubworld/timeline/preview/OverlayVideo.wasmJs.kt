package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.ImageBitmap
import org.droidhubworld.timeline.model.ChromaKey
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.droidhubworld.timeline.model.CropRect

@Composable
actual fun OverlayVideo(
    path: String, at: Double, playing: Boolean, speed: Double, volume: Double,
    window: CropRect, alpha: Float, look: FloatArray?, modifier: Modifier, chroma: ChromaKey?, matte: ImageBitmap?, blur: Float, blend: String, mattes: String?, ink: Int, smear: org.droidhubworld.timeline.model.MotionBlur?, table: List<FloatArray>?, cube: org.droidhubworld.timeline.model.Lut?,) = Unit
