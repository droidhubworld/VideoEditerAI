package com.jugnuclip.app.engine

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.droidhubworld.timeline.preview.hasVideo
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/** ffmpeg ka kaam poora hua? File band karne ke baad hi wo `progress=end` likhta hai (`ended`). Uske baad kuchh phone ka encoder band hote waqt process gira deta hai
 * (NDK MediaCodec: "destroyed mutex", signal 6 = 134): file tab theek hoti hai, use phenko mat. */
internal fun ffmpegDone(exit: Int, ended: Boolean) = exit == 0 || ended && exit > 128

/** App ka ffmpeg chalao; `seconds` > 0 ho to `out_time` se pratishat. Rad karne par process band. */
internal suspend fun ffmpegRun(ffmpeg: File, args: List<String>, seconds: Double = 0.0, progress: (Int) -> Unit = {}): Boolean = withContext(Dispatchers.IO) {
    val process = ProcessBuilder(listOf(ffmpeg.path, "-y", "-nostdin", "-v", "error", "-progress", "pipe:1") + args).redirectErrorStream(true).start()
    val log = StringBuilder(); val ended = AtomicBoolean(false)
    val reader = thread {
        runCatching {
            process.inputStream.bufferedReader().forEachLine { line ->
                val done = line.substringAfter("out_time_us=", "").toLongOrNull()
                if (done != null) { if (seconds > 0) progress((done / 10_000 / seconds).toInt().coerceIn(0, 99)) }
                else if (line.trim() == "progress=end") ended.set(true)
                else if ('=' !in line && log.length < 2000) log.appendLine(line)
            }
        }
    }
    try {
        while (!process.waitFor(100, TimeUnit.MILLISECONDS)) ensureActive()
        reader.join(500)
        if (process.exitValue() != 0) Log.w("PhoneFfmpeg", "ffmpeg ${process.exitValue()}: $log")
        ffmpegDone(process.exitValue(), ended.get())
    } finally {
        if (process.isAlive) process.destroyForcibly()
    }
}

/** Bani file `.part` se `out` banti hai, taaki adhoori file kabhi na dikhe. */
internal suspend fun ffmpegTo(ffmpeg: File, seconds: Double, out: File, progress: (Int) -> Unit, args: (File) -> List<String>): Boolean {
    val part = File(out.path + ".part")
    try { return ffmpegRun(ffmpeg, args(part), seconds, progress) && part.renameTo(out) } finally { part.delete() }
}

/**
 * Phone ke encoder se video. Kuchh phone (aur emulator) ka encoder saamanya dhang me "safal" kehkar khaali file deta hai;
 * tab `ndk_async` se dobara. `run` ko encoder ke option milte hain, `file` = jahan wo likhta hai. Jo dhang chala wahi yaad rehta hai.
 */
internal object PhoneEncoder {
    private val ways = listOf(emptyList(), listOf("-ndk_async", "1"))
    @Volatile private var first = 0

    suspend fun make(file: File, run: suspend (List<String>) -> Boolean): Boolean {
        for (k in listOf(first, 1 - first)) if (run(listOf("-c:v", "h264_mediacodec") + ways[k]) && hasVideo(file)) { first = k; return true }
        return false
    }
}
