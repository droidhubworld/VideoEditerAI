package org.droidhubworld.timeline.ui

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Cutout
import org.jetbrains.compose.resources.decodeToImageBitmap

private val mattes = LinkedHashMap<String, ImageBitmap>()

/** Cut out ka is pal wala mask; naya aane tak pichhla dikhta hai. null = `on` nahi ya mask bana hi nahi. */
@Composable
internal fun rememberMatte(host: TimelineHost, path: String?, seconds: Double, on: Boolean, version: Int = 0): ImageBitmap? {
    if (!on || path == null) return null
    val key = Cutout.file(path, seconds)
    var shown by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(key, version) {
        val found = mattes[key] ?: runCatching {
            host.matte(path, seconds)?.let { bytes -> withContext(Dispatchers.Default) { bytes.decodeToImageBitmap() } }
        }.getOrNull()?.also { mattes[key] = it; while (mattes.size > 60) mattes.remove(mattes.keys.first()) }
        if (found != null) shown = found
    }
    return mattes[key] ?: shown
}

/** Tasveer me sirf mask wala hissa. */
internal fun cutImage(image: ImageBitmap, matte: ImageBitmap): ImageBitmap {
    val out = ImageBitmap(image.width, image.height, ImageBitmapConfig.Argb8888, true)
    val canvas = Canvas(out)
    canvas.drawImage(image, androidx.compose.ui.geometry.Offset.Zero, Paint())
    canvas.drawImageRect(matte, IntOffset.Zero, IntSize(matte.width, matte.height), IntOffset.Zero, IntSize(image.width, image.height),
        Paint().apply { blendMode = BlendMode.DstIn; filterQuality = FilterQuality.Low })
    return out
}
