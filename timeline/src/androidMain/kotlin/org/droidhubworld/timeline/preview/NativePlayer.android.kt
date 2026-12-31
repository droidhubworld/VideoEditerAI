package org.droidhubworld.timeline.preview

import kotlin.math.roundToInt
import org.droidhubworld.timeline.model.SpeedCurve
import org.droidhubworld.timeline.model.Loudness
import org.droidhubworld.timeline.model.SoundTune
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.ImageBitmap
import org.droidhubworld.timeline.model.ChromaKey
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import org.droidhubworld.timeline.model.Voice
import android.graphics.Matrix
import android.view.View
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import android.view.TextureView
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.draw.clipToBounds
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
private const val SETTLE = 1.0   // cut ke itne second baad tak player ka bataya samay bharose ka nahi

/** Speed; `tape` ho to sur bhi usi ke saath. */
private fun ExoPlayer.pace(speed: Float, tune: SoundTune?) { playbackParameters = androidx.media3.common.PlaybackParameters(speed, if (tune?.tape == true) speed else 1f) }

/** Aam player, bas awaaz `side` se hokar jaati hai. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
/** Emulator ka apna decoder doosri clip se `KeyTextureView` par purana / kaala frame deta hai; wahan software wala. Asli phone par kuchh nahi badalta. */
private val EMULATOR = android.os.Build.HARDWARE == "ranchu"
private val softFirst = androidx.media3.exoplayer.mediacodec.MediaCodecSelector { mime, secure, tunneling ->
    androidx.media3.exoplayer.mediacodec.MediaCodecSelector.DEFAULT.getDecoderInfos(mime, secure, tunneling).sortedBy { if (it.name.startsWith("c2.android.")) 0 else 1 }
}

private class SideRenderers(context: android.content.Context, private val side: SideProcessor) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(context: android.content.Context, enableFloatOutput: Boolean, enableAudioOutputPlaybackParams: Boolean): androidx.media3.exoplayer.audio.AudioSink =
        androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(context).setEnableFloatOutput(enableFloatOutput)
            .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams).setAudioProcessors(arrayOf(side)).build()
}

/**
 * Ek hi ExoPlayer: saari video clips uski playlist me (katne ke liye clipping), isliye agli clip pehle se buffer hoti hai.
 * Music alag halka `MediaPlayer` (sirf aawaz). Photo wali jagah par player ruka rehta hai aur ghadi samay badhati hai.
 */
/** Main video ka abhi dikh raha frame: `us` = file ka samay, `ns` = parde par aane ka samay; `lead` = wo timeline ki ghadi se kitne second aage hai. */
internal object MainFrame {
    /** Main video ka parda: `TwinVideo` isi ka frame kaatta hai. */
    var view by mutableStateOf<TextureView?>(null)
    @Volatile var us = 0L
    @Volatile var ns = 0L
    @Volatile var lead = 0.0
    /** Player frame ki khabar uske dikhne se pehle deta hai: pichhle kuchh (samay us, dikhne ka pal ns) yaad. */
    private val past = ArrayDeque<LongArray>()
    fun add(us: Long, ns: Long) = synchronized(past) { past.addLast(longArrayOf(us, ns)); while (past.size > 12) past.removeFirst() }
    /** Is pal parde par kaunsa frame hai. */
    fun onScreen(now: Long): LongArray? = synchronized(past) { past.lastOrNull { it[1] <= now + 2_000_000L } ?: past.firstOrNull() }
}

/** view.setTag ki kunji (resource-jaisi sankhya chahiye). */
private const val R_FIT = 0x7f0b0f17

@Composable
actual fun NativePlayer(
    clips: List<PlayClip>, music: String?, time: Double, playing: Boolean,
    onTime: (Double) -> Unit, onEnd: () -> Unit, modifier: Modifier,
    colorMatrix: FloatArray?, voices: List<Voice>, chroma: ChromaKey?, matte: ImageBitmap?, ink: Int,
    blur: org.droidhubworld.timeline.model.MotionBlur?,
) {
    val context = LocalContext.current
    // ek hi player; bas agli clip ka video decoder pehle se tayyar rehta hai (beech se shuru hone wali clip par cut na atke)
    val side = remember { SideProcessor() }
    val player = remember {
        ExoPlayer.Builder(context, SideRenderers(context, side).experimentalSetEnableMediaCodecVideoRendererPrewarming(!EMULATOR).also { if (EMULATOR) it.setMediaCodecSelector(softFirst) }).build()
    }
    val speeds = remember { mutableListOf<Float>() }   // playlist ke har item ki speed
    val volumes = remember { mutableListOf<Float>() }  // aur aawaz (music ka dabav mila kar)
    val booster = remember { Booster({ player.audioSessionId }) { player.volume = it } }
    val tunes = remember { mutableListOf<SoundTune>() }   // har item ka baayan-daayan, sur
    val opening = remember { mutableListOf<Float>() }   // har item ki shuruaati aawaz (fade in ho to chup se)
    DisposableEffect(booster) { onDispose { booster.release() } }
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
                speeds.getOrNull(player.currentMediaItemIndex)?.let { player.pace(it, tunes.getOrNull(player.currentMediaItemIndex)) }
                tunes.getOrNull(player.currentMediaItemIndex)?.let { side.tune = it }
                opening.getOrNull(player.currentMediaItemIndex)?.let(booster::set)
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
    // voiceover: har record ka apna halka MediaPlayer, timeline ki ghadi ke saath chalu / band
    val spoken = remember(voices) {
        voices.mapNotNull { v ->
            if (!File(v.source).isFile) null
            else runCatching { v to MediaPlayer().apply { setDataSource(v.source); prepare() } }.getOrNull()
        }
    }
    val spokenLoud = remember(spoken) { spoken.map { (v, p) -> val x = SoundTune.parse(v.sound); Booster({ p.audioSessionId }) { p.setVolume(it * x.left.toFloat(), it * x.right.toFloat()) } } }
    DisposableEffect(spoken) { onDispose { spokenLoud.forEach { it.release() }; spoken.forEach { it.second.release() } } }
    val clock by rememberUpdatedState(time)
    LaunchedEffect(spoken, playing) {
        // list badalne (mute / trim) par purane player release ho jate hain: unhe chhuna crash na kare
        if (!playing) { spoken.forEach { runCatching { if (it.second.isPlaying) it.second.pause() } }; return@LaunchedEffect }
        val sound = spoken.map { SoundTune.parse(it.first.sound) }
        while (spoken.isNotEmpty()) {
            spoken.forEachIndexed { n, (v, p) -> runCatching {
                val at = clock - v.start
                spokenLoud[n].set(Loudness.gain(v.volume, v.fadeIn, v.fadeOut, at, v.duration, v.fade).times(sound[n].level(at)).toFloat())
                val on = at >= 0 && at < v.duration && (v.from + at) * 1000 < p.duration - 100
                if (on && !p.isPlaying) { p.seekTo(((v.from + at) * 1000).toInt()); p.start() } else if (!on && p.isPlaying) p.pause()
            } }
            withFrameNanos { }
        }
    }
    // bolne ke peeche music dheema (render jaisa)
    LaunchedEffect(song, voices.isEmpty()) { val v = if (voices.isEmpty()) 1f else 0.35f; song?.setVolume(v, v) }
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
    // chalte waqt list nahi badalti; par naya bana player (khali list) chalte waqt bhi le, warna preview ruka rahta hai
    if ((!playing || sources.isEmpty()) && sources != wanted) SideEffect { sources = wanted }

    val videos = remember(clips) { clips.indices.filter { clips[it].isVideo() } }   // timeline ke index
    val starts = remember(clips) { clips.runningFold(0.0) { t, c -> t + c.duration }.dropLast(1) }
    val total = clips.sumOf { it.duration }
    fun indexAt(t: Double) = starts.indexOfLast { it <= t + 1e-6 }.coerceAtLeast(0)
    fun positionMs(i: Int, t: Double): Long {
        val c = clips[i]
        val x = (t - starts[i]).coerceIn(0.0, c.duration) / c.duration
        return ((c.start + SpeedCurve.source(c.curve, x) * c.duration * c.speed) * 1000).toLong() - (c.start * 1000).toLong()
    }
    // curve wali clip me is pal ki speed (thode-thode kadam me, taaki player baar-baar na jhatke)
    fun speedAt(i: Int, t: Double): Float = clips[i].let { c ->
        if (c.curve.isEmpty()) c.speed.toFloat() else (SpeedCurve.speedAt(c.curve, (t - starts[i]) / c.duration) * 10).roundToInt() / 10f
    }

    // music ho to clip ki apni aawaz dheemi (render jaisa mix)
    LaunchedEffect(clips, song, sources) {
        speeds.clear(); speeds.addAll(videos.map { speedAt(it, starts[it]) })
        volumes.clear(); volumes.addAll(videos.map { clips[it].volume.toFloat() * if (song != null) 0.35f else 1f })
        tunes.clear(); tunes.addAll(videos.map { SoundTune.parse(clips[it].sound) })
        opening.clear(); opening.addAll(videos.mapIndexed { n, it -> if (clips[it].fadeIn > 0) 0f else volumes[n] * tunes[n].level(0.0).toFloat() })
        tunes.getOrNull(player.currentMediaItemIndex)?.let { side.tune = it }
        volumes.getOrNull(player.currentMediaItemIndex)?.let(booster::set)
    }
    LaunchedEffect(sources) {
        player.setMediaItems(sources.map { (path, from, to) ->
            MediaItem.Builder().setUri(Uri.fromFile(File(path))).apply {
                if (to != null) setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder().setStartPositionMs(from).setEndPositionMs(to).build())
            }.build()
        })
        player.prepare()
    }

    // ruka hua: playhead wala frame
    LaunchedEffect(clips, sources, time, playing) {
        if (playing || clips.isEmpty()) return@LaunchedEffect
        player.pause()
        val i = indexAt(time)
        val item = videos.indexOf(i)
        if (item >= 0) player.seekTo(item, positionMs(i, time))
    }

    val now by rememberUpdatedState(time)
    LaunchedEffect(playing, clips, song, sources.size) {
        if (!playing || clips.isEmpty() || sources.size != videos.size) return@LaunchedEffect
        var t = now.coerceIn(0.0, total)
        try {
            song?.let { runCatching { it.seekTo(((t * 1000).toLong() % it.duration.coerceAtLeast(1)).toInt()); it.start() } }
            var first = true
            while (t < total - 0.05) {
                var i = indexAt(t)
                val c = clips[i]
                var end = starts[i] + c.duration
                var item = videos.indexOf(i)
                if (item >= 0) {
                    var rate = speedAt(i, t)
                    player.pace(rate, tunes.getOrNull(item))
                    tunes.getOrNull(item)?.let { side.tune = it }
                    opening.getOrNull(item)?.let(booster::set)
                    // agli timeline-clip video na ho to is clip ke ant par ruko
                    player.pauseAtEndOfMediaItems = videos.getOrNull(item + 1) != i + 1
                    if (first || player.currentMediaItemIndex != item) player.seekTo(item, positionMs(i, t))
                    player.play()
                    val cutAt = SystemClock.elapsedRealtime()
                    var waited = false
                    // play dabate hi: player `isPlaying` bolta hai par uski jagah thodi der tak wahin rahti hai
                    var moving = !first
                    val startMs = positionMs(i, t)
                    var last = 0L
                    var since = 0.0   // is clip me kitna chal chuke (ghadi ke hisaab se)
                    while (player.playerError == null) {
                        val frame = withFrameNanos { it }
                        val at = player.currentMediaItemIndex
                        if (at != item) {
                            // agli video clip: isi ghadi me chalte raho (bahar nikal kar dobara shuru karne se playhead uchhalta tha)
                            if (at != item + 1 || videos.getOrNull(at) != i + 1) break
                            item = at; i += 1; end = starts[i] + clips[i].duration
                            t = starts[i]; since = 0.0   // player ne abhi clip badli: yahi cut ka pal hai
                            onTime(t)
                            player.pauseAtEndOfMediaItems = videos.getOrNull(item + 1) != i + 1
                        }
                        if (player.playbackState == Player.STATE_ENDED || !player.playWhenReady) break
                        // agli clip video nahi (photo) ya ant: ghadi poori hote hi nikalo, player ke ruknay ka intezaar nahi
                        if (t >= end - 0.001 && videos.getOrNull(item + 1) != i + 1) break
                        if (!waited && player.isPlaying) { waited = true; Log.d(TAG, "clip $i chalu hone me ${SystemClock.elapsedRealtime() - cutAt} ms") }
                        if (last == 0L) last = frame
                        val step = (frame - last) / 1e9
                        if (step < 0.03) continue   // ~30 baar/second kaafi hai
                        last = frame
                        if (!moving) moving = player.currentPosition > startMs + 20 || SystemClock.elapsedRealtime() - cutAt > 1000
                        if (player.isPlaying && moving) {
                            // Timeline apni ghadi se barabar chaal chalti hai. Cut ke turant baad player apni jagah
                            // aadha second tak aage batata hai (phone par naapa gaya), isliye tab use mat suno;
                            // baad me bhi farq sirf 10% chaal se mitao, taaki kabhi tez bhaagta na dikhe.
                            since += step
                            var next = t + step
                            if (since > SETTLE) {
                                val real = clips[i].let { c -> starts[i] + SpeedCurve.time(c.curve, player.currentPosition / 1000.0 / (c.duration * c.speed)) * c.duration }
                                if (real in starts[i]..end) next += ((real - next) * 0.1).coerceIn(-step * 0.1, step * 0.1)
                            }
                            t = maxOf(t, minOf(end, next))
                        }
                        // parde par dikh raha frame ghadi se kitna aage hai: overlay isi se milte hain
                        if (since > .25) sources.getOrNull(item)?.let { (_, from, to) ->
                            val c = clips[i]; val base = if (to == null) 0.0 else from / 1000.0; val ns = MainFrame.ns
                            val shown = starts[i] + SpeedCurve.time(c.curve, (MainFrame.us / 1e6 - base) / (c.duration * c.speed)) * c.duration + (System.nanoTime() - ns) / 1e9
                            if (ns != 0L && kotlin.math.abs(shown - t) < 1) MainFrame.lead += (shown - t - MainFrame.lead) * .15
                        }
                        speedAt(i, t).let { if (clips[i].curve.isNotEmpty() && it != rate) { rate = it; player.pace(it, tunes.getOrNull(item)) } }
                        // fade in / out: is pal ki aawaz
                        volumes.getOrNull(item)?.let { base -> booster.set(Loudness.gain(base.toDouble(), clips[i].fadeIn, clips[i].fadeOut, t - starts[i], clips[i].duration).times(tunes.getOrNull(item)?.level(t - starts[i]) ?: 1.0).toFloat()) }
                        onTime(t)
                    }
                }
                // photo, ya video na chal paye: ghadi se aage badho
                if (item < 0 || player.playerError != null) {
                    player.pause(); MainFrame.lead = 0.0
                    // photo ke dauran agli video clip ka frame pehle se tayyar (cut par atkav na ho)
                    videos.firstOrNull { it > i }?.let { nv -> videos.indexOf(nv).let { n -> if (n >= 0 && n < sources.size) player.seekTo(n, positionMs(nv, starts[nv])) } }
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

    // screen par do frame ke beech 70 ms se zyada = dikhne wala atkav
    val onFrame = remember { { us: Long, ns: Long ->
        val gap = (ns - MainFrame.ns) / 1_000_000
        if (MainFrame.ns != 0L && gap in 70..2000) Log.d(TAG, "freeze $gap ms")
        MainFrame.us = us; MainFrame.ns = ns; MainFrame.add(us, ns)
    } }
    DisposableEffect(Unit) { onDispose { MainFrame.ns = 0L; MainFrame.lead = 0.0 } }
    var keyable by remember { mutableStateOf(false) }
    if (chroma != null || matte != null || blur != null || clips.any { it.worked }) keyable = true
    key(keyable) {
    AndroidView(factory = { videoView(it, player, keyable, onFrame).also { v -> MainFrame.view = v } }, onRelease = { v -> if (MainFrame.view === v) MainFrame.view = null }, modifier = modifier.clipToBounds(), update = { view ->
        val a = aspect
        (view as? KeyTextureView)?.let { it.key = chroma; it.blur = blur; it.ink = ink; it.matte = matte?.asAndroidBitmap() }
        val look = colorMatrix?.contentHashCode() ?: 0
        if (view.tag != look) view.tag = look.also { view.setLayerPaint(colorMatrix?.let { m ->
            android.graphics.Paint().apply {
                colorFilter = android.graphics.ColorMatrixColorFilter(floatArrayOf(
                    m[0], m[1], m[2], 0f, m[9] * 255f, m[3], m[4], m[5], 0f, m[10] * 255f, m[6], m[7], m[8], 0f, m[11] * 255f, 0f, 0f, 0f, 1f, 0f))
            }
        }) }
        // dabbe ko bharo, anupaat na bigde (beech se kaato); dabba badle (jaise aspect ratio) to dobara
        val fit = { _: Unit ->
            if (a > 0f && view.width > 0 && view.height > 0) {
                val box = view.width.toFloat() / view.height
                view.setTransform(Matrix().apply { setScale(maxOf(1f, a / box), maxOf(1f, box / a), view.width / 2f, view.height / 2f) })
            }
        }
        (view.getTag(R_FIT) as? View.OnLayoutChangeListener)?.let(view::removeOnLayoutChangeListener)
        val again = View.OnLayoutChangeListener { _, l, t, r, b, ol, ot, or, ob -> if (r - l != or - ol || b - t != ob - ot) fit(Unit) }
        view.setTag(R_FIT, again); view.addOnLayoutChangeListener(again)
        view.post { fit(Unit) }
    })
    }
}
