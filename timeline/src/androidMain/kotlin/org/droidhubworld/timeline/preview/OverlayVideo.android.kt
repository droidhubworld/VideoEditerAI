package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.ImageBitmap
import org.droidhubworld.timeline.model.ChromaKey
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.view.TextureView
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import org.droidhubworld.timeline.model.CropRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.draw.clipToBounds
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import java.io.File
import kotlin.math.abs

@Composable
actual fun OverlayVideo(
    path: String, at: Double, playing: Boolean, speed: Double, volume: Double,
    window: CropRect, alpha: Float, look: FloatArray?, modifier: Modifier, chroma: ChromaKey?, matte: ImageBitmap?, blur: Float, blend: String, exact: Boolean,) {
    val context = LocalContext.current
    val player = remember(path) {
        ExoPlayer.Builder(context).build().apply { setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path)))); prepare() }
    }
    val booster = remember(player) { Booster({ player.audioSessionId }) { player.volume = it } }
    DisposableEffect(player) { onDispose { booster.release(); player.release() } }
    LaunchedEffect(player, speed) { player.setPlaybackSpeed(speed.toFloat()) }
    LaunchedEffect(player, volume) { booster.set(volume.toFloat()) }
    LaunchedEffect(player, playing) { if (playing) { player.seekTo((at * 1000).toLong()); player.play() } else player.pause() }
    // ruka hua: usi pal ka frame; chalte waqt sirf tab jodo jab saaf peechhe / aage ho
    LaunchedEffect(player, at) {
        val ms = (at * 1000).toLong()
        if (!playing || abs(player.currentPosition - ms) > 400) player.seekTo(ms)
    }
    // TextureView ka bada kiya (crop) hissa apne dabbe se bahar bhi banta hai, isliye kaatna zaroori
    // ek baar chroma laga to wahi view rahta hai (surface baar-baar na badle)
    var keyable by remember(path) { mutableStateOf(false) }
    if (chroma != null || matte != null) keyable = true
    key(keyable) {
    AndroidView(factory = { videoView(it, player, keyable).apply {
        // dabba bada-chhota hua to usi frame me hissa dobara baithao
        addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ -> (v as TextureView).showWindow() }
    } }, modifier = modifier.clipToBounds(), update = { view ->
        // blend: halkapan bhi usi rang ke saath (View ka alpha alag parat bana deta hai, tab neeche ki tasveer dikhti hi nahi)
        view.alpha = if (blend.isEmpty()) alpha else 1f
        // peechhe ka dhundhla video (Canvas / Background): View par hi blur, taaki video chalta rahe
        if (android.os.Build.VERSION.SDK_INT >= 31) view.setRenderEffect(if (blur > 0f) android.graphics.RenderEffect.createBlurEffect(blur, blur, android.graphics.Shader.TileMode.CLAMP) else null)
        (view as? KeyTextureView)?.let {
            it.key = chroma
            it.matteAt = if (exact && matte != null) ({ us -> org.droidhubworld.timeline.ui.MatteStore.near(path, us / 1e6)?.asAndroidBitmap() }) else null
            it.matte = matte?.asAndroidBitmap()
        }
        view.setLayerPaint(if (look == null && blend.isEmpty()) null else Paint().apply {
            if (look != null) look.let { m ->
                colorFilter = ColorMatrixColorFilter(ColorMatrix(floatArrayOf(
                    m[0], m[1], m[2], 0f, m[9] * 255f, m[3], m[4], m[5], 0f, m[10] * 255f, m[6], m[7], m[8], 0f, m[11] * 255f, 0f, 0f, 0f, 1f, 0f)))
            }
            if (blend.isNotEmpty()) { this.alpha = (alpha * 255).toInt(); mix(blend) }
        })
        view.tag = window
        view.showWindow()
    })
    }
}

/**
 * `tag` me rakha hissa dikhao. Transform badalne ke baad `invalidate` zaroori hai: ruke video me naya frame nahi aata,
 * to zoom / khiskav screen par dikhta hi nahi tha.
 */
private fun TextureView.showWindow() {
    val window = tag as? CropRect ?: return
    setTransform(Matrix().apply {
        setScale((1 / window.w).toFloat(), (1 / window.h).toFloat())
        postTranslate((-window.x / window.w * width).toFloat(), (-window.y / window.h * height).toFloat())
    })
    invalidate()
}

private fun Paint.mix(blend: String) {
    if (android.os.Build.VERSION.SDK_INT >= 29) blendMode = when (blend) {
        "overlay" -> android.graphics.BlendMode.OVERLAY; "screen" -> android.graphics.BlendMode.SCREEN; "multiply" -> android.graphics.BlendMode.MULTIPLY
        "lighten" -> android.graphics.BlendMode.LIGHTEN; "darken" -> android.graphics.BlendMode.DARKEN; else -> null
    } else xfermode = android.graphics.PorterDuffXfermode(when (blend) {
        "overlay" -> android.graphics.PorterDuff.Mode.OVERLAY; "screen" -> android.graphics.PorterDuff.Mode.SCREEN; "multiply" -> android.graphics.PorterDuff.Mode.MULTIPLY
        "lighten" -> android.graphics.PorterDuff.Mode.LIGHTEN; "darken" -> android.graphics.PorterDuff.Mode.DARKEN; else -> android.graphics.PorterDuff.Mode.SRC_OVER
    })
}
