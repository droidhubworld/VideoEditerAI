package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.ImageBitmap
import org.droidhubworld.timeline.model.ChromaKey
import org.droidhubworld.timeline.model.Voice
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

actual val hasNativePlayer = false

@Composable
actual fun NativePlayer(
    clips: List<PlayClip>, music: String?, time: Double, playing: Boolean,
    onTime: (Double) -> Unit, onEnd: () -> Unit, modifier: Modifier,
    colorMatrix: FloatArray?, voices: List<Voice>, chroma: ChromaKey?, matte: ImageBitmap?, ink: Int,
    blur: org.droidhubworld.timeline.model.MotionBlur?,
) = Unit
