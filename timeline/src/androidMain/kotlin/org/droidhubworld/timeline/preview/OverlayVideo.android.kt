package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.asComposeRenderEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import android.util.Log
import java.io.File
import kotlin.math.abs

@Composable
actual fun OverlayVideo(
    path: String, at: Double, playing: Boolean, speed: Double, volume: Double,
    window: CropRect, alpha: Float, look: FloatArray?, modifier: Modifier, chroma: ChromaKey?, matte: ImageBitmap?, blur: Float, blend: String, mattes: String?, ink: Int, smear: org.droidhubworld.timeline.model.MotionBlur?, table: List<FloatArray>?, cube: org.droidhubworld.timeline.model.Lut?,) {
    val twin = LocalTwin.current; val sharp = LocalOverDetail.current
    val plain = LocalTwinShape.current
    if (twin != null && blur == 0f && (matte != null || mattes != null || plain != null)) MainFrame.view?.let { return TwinVideo(it, at, twin, playing, window, alpha, look, if (sharp == null) modifier else modifier.graphicsLayer { renderEffect = sharp }, matte, mattes, ink, plain) }
    val context = LocalContext.current
    val player = remember(path) {
        ExoPlayer.Builder(context).build().apply { setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path)))) }   // `prepare` parda milne par (`videoView`)
    }
    val booster = remember(player) { Booster({ player.audioSessionId }) { player.volume = it } }
    DisposableEffect(player) { onDispose { booster.release(); player.release() } }
    val pace = rememberUpdatedState(speed)
    var push by remember(player) { mutableStateOf(1f) }   // main video se milne ke liye thodi der tez / dheema
    LaunchedEffect(player, speed, push) { player.setPlaybackSpeed((speed * push).toFloat()) }
    LaunchedEffect(player, volume) { booster.set(volume.toFloat()) }
    LaunchedEffect(player, playing) {
        push = 1f
        // pehle se usi jagah ruka ho to dobara seek nahi: usi se shuru me der lagti thi
        if (playing) { if (abs(player.currentPosition - at * 1000) > 15) player.seekTo((at * 1000).toLong()); player.play() } else player.pause()
    }
    // chalte waqt: is player ka dikh raha frame, main video ke dikh rahe frame ke barabar
    val frame = remember(player) { LongArray(2) }
    val clock = remember(player) { longArrayOf(0L) }
    val want by rememberUpdatedState(at)
    remember(at) { clock[0] = System.nanoTime(); at }
    LaunchedEffect(player, playing) {
        if (!playing) return@LaunchedEffect
        var behind = 0.0; var seen = 0; var jumped = System.nanoTime(); var from = frame[1]
        while (true) {
            kotlinx.coroutines.delay(50)
            val now = System.nanoTime(); val (us, ns) = synchronized(frame) { frame[0] to frame[1] }
            if (ns == 0L || ns == from || !player.isPlaying || now - clock[0] > 200_000_000L) continue   // abhi naya frame aaya hi nahi
            val rate = pace.value
            val here = us / 1e6 + (now - ns) / 1e9 * rate * push
            val there = want + ((now - clock[0]) / 1e9 + MainFrame.lead) * rate
            val gap = (there - here) / rate
            behind = if (seen++ == 0) gap else behind + (gap - behind) * .35
            if (seen < 4) continue
            val next = Together.pace(behind, push)
            if (next != null) push = next
            else if (now - jumped > 1_500_000_000L) {
                Log.d("OverlayVideo", "jump ${(behind * 1000).toInt()} ms"); push = 1f
                player.seekTo(((there + .12 * rate) * 1000).toLong()); jumped = now; from = ns; seen = 0
            }
            if (seen % 20 == 0) Log.d("OverlayVideo", "behind ${(behind * 1000).toInt()} ms, push $push, lead ${(MainFrame.lead * 1000).toInt()} ms")
        }
    }
    // ruka hua: usi pal ka frame; chalte waqt sirf tab jab playhead kahin aur koode
    LaunchedEffect(player, at) {
        val ms = (at * 1000).toLong()
        if (!playing || abs(player.currentPosition - ms) > 1500) player.seekTo(ms)
    }
    // TextureView ka bada kiya (crop) hissa apne dabbe se bahar bhi banta hai, isliye kaatna zaroori
    // ek baar chroma laga to wahi view rahta hai (surface baar-baar na badle)
    var keyable by remember(path) { mutableStateOf(false) }
    if (chroma != null || matte != null || smear != null) keyable = true
    // matrix, phir curves: main clip wala hi kram
    val toned = remember(table, cube, look?.toList(), sharp) { if (table == null && cube == null && sharp == null) null else {
        val under = look?.let { m -> android.graphics.RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrixOf(m))).asComposeRenderEffect() }
        val graded = if (table == null) under else gradeEffect(table, under)
        val coloured = if (cube == null) graded else lutEffect(cube, graded)
        (if (sharp == null) coloured else if (coloured == null) sharp else android.graphics.RenderEffect.createChainEffect(sharp.asAndroidRenderEffect(), coloured.asAndroidRenderEffect()).asComposeRenderEffect())?.asAndroidRenderEffect() } }
    key(keyable) {
    AndroidView(factory = { videoView(it, player, keyable) { us, ns -> synchronized(frame) { frame[0] = us; frame[1] = ns } }.apply {
        // dabba bada-chhota hua to usi frame me hissa dobara baithao
        addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ -> (v as TextureView).showWindow() }
    } }, modifier = modifier.clipToBounds(), update = { view ->
        // blend: halkapan bhi usi rang ke saath (View ka alpha alag parat bana deta hai, tab neeche ki tasveer dikhti hi nahi)
        view.alpha = if (blend.isEmpty()) alpha else 1f
        // peechhe ka dhundhla video (Canvas / Background): View par hi blur, taaki video chalta rahe
        if (android.os.Build.VERSION.SDK_INT >= 31) view.setRenderEffect(if (blur > 0f) android.graphics.RenderEffect.createBlurEffect(blur, blur, android.graphics.Shader.TileMode.CLAMP) else toned)
        (view as? KeyTextureView)?.let {
            it.key = chroma; it.blur = smear
            it.matteAt = if (mattes != null && matte != null) ({ us -> org.droidhubworld.timeline.ui.MatteStore.near(mattes, us / 1e6)?.asAndroidBitmap() }) else null
            it.ink = ink
            it.matte = matte?.asAndroidBitmap()
        }
        view.setLayerPaint(if ((look == null || toned != null) && blend.isEmpty()) null else Paint().apply {
            if (look != null && toned == null) look.let { m ->
                colorFilter = ColorMatrixColorFilter(matrixOf(m))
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

/** `Filters.look` ke 12 ank -> Android ka 4x5. */
internal fun matrixOf(m: FloatArray) = ColorMatrix(floatArrayOf(m[0], m[1], m[2], 0f, m[9] * 255f, m[3], m[4], m[5], 0f, m[10] * 255f, m[6], m[7], m[8], 0f, m[11] * 255f, 0f, 0f, 0f, 1f, 0f))

private fun Paint.mix(blend: String) {
    if (android.os.Build.VERSION.SDK_INT >= 29) blendMode = when (blend) {
        "overlay" -> android.graphics.BlendMode.OVERLAY; "screen" -> android.graphics.BlendMode.SCREEN; "multiply" -> android.graphics.BlendMode.MULTIPLY
        "lighten" -> android.graphics.BlendMode.LIGHTEN; "darken" -> android.graphics.BlendMode.DARKEN; "hardlight" -> android.graphics.BlendMode.HARD_LIGHT; else -> null
    } else xfermode = android.graphics.PorterDuffXfermode(when (blend) {
        "overlay" -> android.graphics.PorterDuff.Mode.OVERLAY; "screen" -> android.graphics.PorterDuff.Mode.SCREEN; "multiply" -> android.graphics.PorterDuff.Mode.MULTIPLY
        "lighten" -> android.graphics.PorterDuff.Mode.LIGHTEN; "darken" -> android.graphics.PorterDuff.Mode.DARKEN; "hardlight" -> android.graphics.PorterDuff.Mode.OVERLAY; else -> android.graphics.PorterDuff.Mode.SRC_OVER
    })
}
