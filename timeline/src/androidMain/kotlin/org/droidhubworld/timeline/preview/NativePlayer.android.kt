package org.droidhubworld.timeline.preview

import android.graphics.Matrix
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import android.view.TextureView
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import kotlinx.coroutines.delay
import java.io.File

actual val hasNativePlayer = true

private const val TAG = "TimelinePlayer"

/**
 * Ek hi ExoPlayer: saari video clips uski playlist me (katne ke liye clipping), isliye agli clip pehle se buffer hoti hai.
 * Music alag halka `MediaPlayer` (sirf aawaz). Photo wali jagah par player ruka rehta hai aur ghadi samay badhati hai.
 */
@Composable
actual fun NativePlayer(
    clips: List<PlayClip>, music: String?, time: Double, playing: Boolean,
    onTime: (Double) -> Unit, onEnd: () -> Unit, modifier: Modifier,
) {
    val context = LocalContext.current
    // ek hi player; bas agli clip ka video decoder pehle se tayyar rehta hai (beech se shuru hone wali clip par cut na atke)
    val player = remember {
        ExoPlayer.Builder(context, DefaultRenderersFactory(context).experimentalSetEnableMediaCodecVideoRendererPrewarming(true)).build()
    }
    val speeds = remember { mutableListOf<Float>() }   // playlist ke har item ki speed
    var aspect by remember { mutableStateOf(0f) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(size: VideoSize) {
                if (size.height > 0) aspect = size.width * size.pixelWidthHeightRatio / size.height
            }
        }
        player.addListener(listener)
        // speed cut ke usi pal badle (ghadi ke chakkar ka intezaar nahi)
        val speed = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                speeds.getOrNull(player.currentMediaItemIndex)?.let(player::setPlaybackSpeed)
            }
        }
        player.addListener(speed)
        // cut par kya hota hai: `adb logcat -s TimelinePlayer`
        val trace = object : AnalyticsListener {
            override fun onPositionDiscontinuity(e: AnalyticsListener.EventTime, from: Player.PositionInfo, to: Player.PositionInfo, reason: Int) {
                Log.d(TAG, "jump reason=$reason item ${from.mediaItemIndex}@${from.positionMs} -> ${to.mediaItemIndex}@${to.positionMs}")
            }
            override fun onPlaybackStateChanged(e: AnalyticsListener.EventTime, state: Int) { Log.d(TAG, "state=$state item ${player.currentMediaItemIndex}") }
            override fun onDroppedVideoFrames(e: AnalyticsListener.EventTime, count: Int, elapsedMs: Long) { Log.d(TAG, "dropped $count frames in $elapsedMs ms") }
            override fun onAudioUnderrun(e: AnalyticsListener.EventTime, size: Int, sizeMs: Long, sinceFeed: Long) { Log.d(TAG, "audio underrun ${sinceFeed} ms") }
            override fun onRenderedFirstFrame(e: AnalyticsListener.EventTime, output: Any, renderTimeMs: Long) { Log.d(TAG, "first frame item ${player.currentMediaItemIndex}") }
        }
        player.addAnalyticsListener(trace)
        // screen par do frame ke beech 70 ms se zyada = dikhne wala atkav
        var last = 0L
        player.setVideoFrameMetadataListener { _, releaseNs, _, _ ->
            val gap = (releaseNs - last) / 1_000_000
            if (last != 0L && gap in 70..2000) Log.d(TAG, "freeze $gap ms")
            last = releaseNs
        }
        onDispose { player.removeAnalyticsListener(trace); player.removeListener(speed); player.removeListener(listener); player.release() }
    }
    val song = remember(music) {
        music?.takeIf { File(it).isFile }?.let { p ->
            runCatching { MediaPlayer().apply { setDataSource(p); prepare(); isLooping = true } }.getOrNull()
        }
    }
    DisposableEffect(song) { onDispose { song?.release() } }

    // halki preview files: rukne par ek-ek karke banti hain; chalte waqt nahi (player se muqabla na ho)
    var made by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { PreviewProxies.clean(context) }
    LaunchedEffect(clips, playing) {
        if (playing) return@LaunchedEffect
        delay(700)   // trim khinchte waqt har kadam par nahi
        for (c in clips) if (c.isVideo() && PreviewProxies.make(context, c)) made++
    }
    // har item: (kaunsi file, kahan se, kahan tak). Chalte waqt list nahi badalti.
    var sources by remember { mutableStateOf(emptyList<Triple<String, Long, Long?>>()) }
    val wanted = remember(clips, made) {
        clips.filter { it.isVideo() }.map { c ->
            val light = PreviewProxies.file(context, c)
            if (light.isFile) Triple(light.path, 0L, null)
            else Triple(c.path!!, (c.start * 1000).toLong(), ((c.start + c.duration * c.speed) * 1000).toLong())
        }
    }
    if (!playing && sources != wanted) SideEffect { sources = wanted }

    val videos = remember(clips) { clips.indices.filter { clips[it].isVideo() } }   // timeline ke index
    val starts = remember(clips) { clips.runningFold(0.0) { t, c -> t + c.duration }.dropLast(1) }
    val total = clips.sumOf { it.duration }
    fun indexAt(t: Double) = starts.indexOfLast { it <= t + 1e-6 }.coerceAtLeast(0)
    fun positionMs(i: Int, t: Double) = ((clips[i].start + (t - starts[i]).coerceIn(0.0, clips[i].duration) * clips[i].speed) * 1000).toLong() -
        (clips[i].start * 1000).toLong()

    LaunchedEffect(clips) { speeds.clear(); speeds.addAll(videos.map { clips[it].speed.toFloat() }) }
    LaunchedEffect(sources) {
        player.setMediaItems(sources.map { (path, from, to) ->
            MediaItem.Builder().setUri(Uri.fromFile(File(path))).apply {
                if (to != null) setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder().setStartPositionMs(from).setEndPositionMs(to).build())
            }.build()
        })
        player.prepare()
    }
    // music ho to clip ki apni aawaz dheemi (render jaisa mix)
    LaunchedEffect(song) { player.volume = if (song != null) 0.35f else 1f }

    // ruka hua: playhead wala frame
    LaunchedEffect(clips, sources, time, playing) {
        if (playing || clips.isEmpty()) return@LaunchedEffect
        player.pause()
        val i = indexAt(time)
        val item = videos.indexOf(i)
        if (item >= 0) player.seekTo(item, positionMs(i, time))
    }

    val now by rememberUpdatedState(time)
    LaunchedEffect(playing, clips, song) {
        if (!playing || clips.isEmpty() || sources.size != videos.size) return@LaunchedEffect
        var t = now.coerceIn(0.0, total)
        try {
            song?.let { runCatching { it.seekTo(((t * 1000).toLong() % it.duration.coerceAtLeast(1)).toInt()); it.start() } }
            var first = true
            while (t < total - 0.05) {
                val i = indexAt(t)
                val c = clips[i]
                val end = starts[i] + c.duration
                val item = videos.indexOf(i)
                if (item >= 0) {
                    player.setPlaybackSpeed(c.speed.toFloat())
                    // agli timeline-clip video na ho to is clip ke ant par ruko
                    player.pauseAtEndOfMediaItems = videos.getOrNull(item + 1) != i + 1
                    if (first || player.currentMediaItemIndex != item) player.seekTo(item, positionMs(i, t))
                    player.play()
                    val cutAt = SystemClock.elapsedRealtime()
                    var waited = false
                    while (player.currentMediaItemIndex == item && player.playerError == null) {
                        delay(30)
                        if (player.playbackState == Player.STATE_ENDED || !player.playWhenReady) break
                        if (!waited && player.isPlaying) { waited = true; Log.d(TAG, "clip $i chalu hone me ${SystemClock.elapsedRealtime() - cutAt} ms") }
                        t = (starts[i] + player.currentPosition / 1000.0 / c.speed).coerceIn(starts[i], end)
                        onTime(t)
                    }
                }
                // photo, ya video na chal paye: ghadi se aage badho
                if (item < 0 || player.playerError != null) {
                    player.pause()
                    val from = t
                    val mark = SystemClock.elapsedRealtime()
                    while (t < end) { delay(33); t = minOf(end, from + (SystemClock.elapsedRealtime() - mark) / 1000.0); onTime(t) }
                    if (player.playerError != null) { Log.w(TAG, "playback", player.playerError); player.prepare() }
                }
                t = end
                first = false
            }
            onTime(total)
            onEnd()
        } finally {
            player.pause()
            song?.let { runCatching { if (it.isPlaying) it.pause() } }
        }
    }

    AndroidView(factory = { TextureView(it).also(player::setVideoTextureView) }, modifier = modifier, update = { view ->
        val a = aspect
        view.post {
            if (a <= 0f || view.width == 0 || view.height == 0) return@post
            // dabbe ko bharo, anupaat na bigde (beech se kaato)
            val box = view.width.toFloat() / view.height
            view.setTransform(Matrix().apply { setScale(maxOf(1f, a / box), maxOf(1f, box / a), view.width / 2f, view.height / 2f) })
        }
    })
}
