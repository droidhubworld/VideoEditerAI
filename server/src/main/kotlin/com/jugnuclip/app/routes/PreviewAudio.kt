package com.jugnuclip.app.routes

import com.jugnuclip.app.config.Config
import java.io.File

/** Timeline ka ek hissa. `file` null / bina aawaz = utni der khamoshi. */
internal class AudioPart(val file: File?, val start: Double, val speed: Double, val duration: Double, val volume: Double = 1.0, val fadeIn: Double = 0.0, val fadeOut: Double = 0.0)

/** Voiceover: timeline par `start` se `duration` tak. */
internal class VoicePart(val file: File, val start: Double, val duration: Double, val volume: Double = 1.0, val from: Double = 0.0, val fadeIn: Double = 0.0, val fadeOut: Double = 0.0)

private const val RATE = 44100

/** `ffmpeg -i` ka ब्यौरा (ffprobe ki zaroorat nahi). */
internal fun mediaInfo(f: File): String {
    val p = ProcessBuilder(Config.ffmpegCmd(), "-hide_banner", "-i", f.path).redirectErrorStream(true).start()
    val info = p.inputStream.bufferedReader().readText()
    p.waitFor()
    return info
}

internal fun hasAudio(f: File) = mediaInfo(f).lineSequence().any { it.trimStart().startsWith("Stream #") && "Audio:" in it }

internal fun durationSeconds(f: File): Double? = Regex("Duration: (\\d+):(\\d+):(\\d+(\\.\\d+)?)").find(mediaInfo(f))?.destructured
    ?.let { (h, m, s) -> h.toInt() * 3600 + m.toInt() * 60 + s.toDouble() }

/** ffmpeg ke fade, `seconds` lambe tukde par ("," ke saath shuru). */
private fun fades(fadeIn: Double, fadeOut: Double, seconds: Double) =
    (if (fadeIn > 0) ",afade=t=in:st=0:d=$fadeIn" else "") + (if (fadeOut > 0) ",afade=t=out:st=${maxOf(0.0, seconds - fadeOut)}:d=${minOf(fadeOut, seconds)}" else "")

private fun tempo(speed: Double): String {
    var s = speed
    val out = mutableListOf<String>()
    while (s < 0.5) { out += "atempo=0.5"; s /= 0.5 }
    while (s > 2) { out += "atempo=2"; s /= 2 }
    out += "atempo=$s"
    return out.joinToString(",")
}

private const val WARM = 10.0   // playhead se itna pehle se: loudnorm ko aawaz ka andaza ho jaye

/** `at` se pehle ka hissa hata do: ghanton lambi video beech se chalane par shuru se nahi padhni padti. */
internal fun dropBefore(parts: List<AudioPart>, at: Double): List<AudioPart> {
    var began = 0.0
    return parts.mapNotNull { p ->
        val gone = at - began
        began += p.duration
        if (gone <= 0) p
        else if (gone >= p.duration - 0.01) null
        else AudioPart(p.file, p.start + gone * p.speed, p.speed, p.duration - gone, p.volume, 0.0, p.fadeOut)
    }
}

/**
 * Preview ki aawaz (s16le, stereo, 44.1k): makereel.py wala hi mix (clip 0.35 + music, fade, loudnorm),
 * `from` second se aage ka.
 */
internal fun previewAudioCommand(all: List<AudioPart>, music: File?, at: Double, spoken: List<VoicePart> = emptyList()): List<String> {
    val skip = maxOf(0.0, minOf(at, all.sumOf { it.duration } - 0.1) - WARM)
    val parts = if (skip > 0) dropBefore(all, skip) else all
    val from = at - skip
    val voices = if (skip <= 0) spoken else spoken.mapNotNull { v ->
        val gone = skip - v.start
        if (gone <= 0) VoicePart(v.file, -gone, v.duration, v.volume, v.from, v.fadeIn, v.fadeOut)
        else if (gone >= v.duration - 0.05) null
        else VoicePart(v.file, 0.0, v.duration - gone, v.volume, v.from + gone, 0.0, v.fadeOut)
    }
    val total = parts.sumOf { it.duration }
    val cmd = mutableListOf(Config.ffmpegCmd(), "-v", "error")
    val graph = StringBuilder()
    parts.forEachIndexed { i, p ->
        if (p.file != null && hasAudio(p.file)) {
            cmd += listOf("-ss", p.start.toString(), "-t", (p.duration * p.speed + 0.2).toString(), "-vn", "-i", p.file.path)
            graph.append("[$i:a:0]${tempo(p.speed)},volume=${p.volume},")
        } else {
            cmd += listOf("-f", "lavfi", "-t", p.duration.toString(), "-i", "anullsrc=r=$RATE:cl=stereo")
            graph.append("[$i:a]")
        }
        graph.append("aresample=$RATE,aformat=channel_layouts=stereo,apad,atrim=end=${p.duration},asetpts=N/SR/TB${fades(p.fadeIn, p.fadeOut, p.duration)}[p$i];")
    }
    parts.indices.forEach { graph.append("[p$it]") }
    graph.append("concat=n=${parts.size}:v=0:a=1[a0];")
    if (music != null && hasAudio(music)) {
        val into = if (skip > 0) durationSeconds(music)?.takeIf { it > 0.1 }?.let { skip % it } ?: 0.0 else 0.0   // gaana ghoom kar kahan pahuncha
        cmd += listOf("-stream_loop", "-1", "-vn", "-i", music.path)
        graph.append("[a0]volume=0.35[amb];[${parts.size}:a:0]aresample=$RATE,aformat=channel_layouts=stereo,atrim=start=$into:end=${into + total},asetpts=PTS-STARTPTS${if (skip > 0) "" else ",afade=t=in:d=2"},volume=${if (voices.isEmpty()) 1.0 else 0.35}[mus];")
        graph.append("[amb][mus]amix=inputs=2:normalize=0[a1];")
    } else graph.append("[a0]anull[a1];")
    var mixed = "a1"
    val said = voices.filter { it.start < total && hasAudio(it.file) }
    if (said.isNotEmpty()) {
        var input = cmd.count { it == "-i" }
        said.forEachIndexed { n, v ->
            val seek = maxOf(0.0, v.from - 1)   // lambi file me seedha paas pahuncho
            cmd += listOf("-ss", seek.toString(), "-vn", "-i", v.file.path)
            val ms = (v.start * 1000).toLong()
            graph.append("[${input++}:a:0]atrim=start=${v.from - seek}:end=${v.from - seek + minOf(v.duration, total - v.start)},asetpts=PTS-STARTPTS,aresample=$RATE,aformat=channel_layouts=stereo,volume=${v.volume}${fades(v.fadeIn, v.fadeOut, minOf(v.duration, total - v.start))},adelay=$ms|$ms[v$n];")
        }
        graph.append("[a1]" + said.indices.joinToString("") { "[v$it]" } + "amix=inputs=${said.size + 1}:duration=first:normalize=0[a2];")
        mixed = "a2"
    }
    graph.append("[$mixed]${if (skip > 0) "" else "afade=t=in:d=0.5,"}afade=t=out:st=${maxOf(0.0, total - 1.5)}:d=1.5,loudnorm=I=-14:TP=-1.5,")
    graph.append("aresample=$RATE,atrim=start=$from,asetpts=PTS-STARTPTS[a]")
    cmd += listOf("-filter_complex", graph.toString(), "-map", "[a]", "-ac", "2", "-ar", "$RATE", "-f", "s16le", "pipe:1")
    return cmd
}
