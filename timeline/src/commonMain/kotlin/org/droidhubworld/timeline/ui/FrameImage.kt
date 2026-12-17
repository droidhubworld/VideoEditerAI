package org.droidhubworld.timeline.ui

import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.host.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.roundToInt

/** Video ke frame yaad (ffmpeg baar-baar na chale). Samay aadhe second tak gol. */
private object FrameCache {
    private const val KEEP = 200
    val map = LinkedHashMap<String, ImageBitmap>()
    fun put(k: String, v: ImageBitmap) { map[k] = v; while (map.size > KEEP) map.remove(map.keys.first()) }
}

/** `path` ka `seconds` wala frame; naya aane tak pichhla dikhta rahta hai (scrub karte waqt jhilmil nahi). */
@Composable
internal fun rememberFrame(host: TimelineHost, path: String?, seconds: Double): ImageBitmap? {
    val t = (seconds * 2).roundToInt() / 2.0
    var shown by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path, t) {
        if (path == null) { shown = null; return@LaunchedEffect }
        val key = "$path@$t"
        FrameCache.map[key]?.let { shown = it; return@LaunchedEffect }
        delay(120)   // tezi se scrub: beech ke frame mat banao
        runCatching { host.frame(path, t).decodeToImageBitmap() }.getOrNull()?.let { FrameCache.put(key, it); shown = it }
    }
    return shown
}
