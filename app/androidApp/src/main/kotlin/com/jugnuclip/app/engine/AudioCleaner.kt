package com.jugnuclip.app.engine

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Aawaz par shor-kami aur/ya voice effect (`AudioFx`) lagakar nayi file (app ke ffmpeg se).
 * Video jaisa ka taisa copy hota hai, isliye clip ke start / trim wahi rehte hain.
 */
internal object AudioCleaner {
    /** `highpass` = neeche ki gadgadahat; `afftdn` = lagatar shor (nr = kitne dB ghatana, nf = shor ka andaazan star). */
    private const val CLEAN = "highpass=f=80,afftdn=nr=20:nf=-30"

    /** asetrate = sur aur raftaar saath badlo; atempo raftaar wapas laata hai. */
    private val VOICE = mapOf(
        "alien" to "aresample=44100,asetrate=57330,aresample=44100,atempo=0.769231,aecho=0.8:0.9:6|13:0.7|0.5,aecho=0.8:0.8:35:0.35",
        "ghost" to "aresample=44100,afftfilt=real='hypot(re,im)*cos(random(0)*6.283)':imag='hypot(re,im)*sin(random(1)*6.283)':win_size=256:overlap=0.8,aecho=0.8:0.9:120|260:0.5|0.3,volume=2.5",
        "helium" to "aresample=44100,asetrate=70560,aresample=44100,atempo=0.625,highpass=f=250",
        "monster" to "aresample=44100,asetrate=28665,aresample=44100,atempo=1.538462,aecho=0.8:0.8:45:0.35,lowpass=f=3200,volume=1.4",
        "deep" to "aresample=44100,asetrate=35280,aresample=44100,atempo=1.25",
        "high" to "aresample=44100,asetrate=59535,aresample=44100,atempo=0.740741",
        "echo" to "aecho=0.8:0.85:180|360:0.45|0.25",
        "robot" to "aresample=44100,afftfilt=real='hypot(re,im)*cos(0)':imag='hypot(re,im)*sin(0)':win_size=512:overlap=0.75,volume=3.5",
        "phone" to "highpass=f=400,lowpass=f=3000,volume=1.6",
        "cave" to "aecho=0.8:0.9:500|900:0.45|0.25",
    )

    fun filter(effects: String) = effects.split(',').mapNotNull { if (it == "clean") CLEAN else VOICE[it] }.joinToString(",")

    /** Har source + effects ki ek hi file: naam me source ka size, taaki file badle to nayi bane. */
    fun target(source: File, folder: File, effects: String): File {
        val kind = if (source.extension.lowercase() in setOf("m4a", "aac", "mp3", "wav")) "m4a" else "mp4"
        return File(folder, "${source.nameWithoutExtension}_${effects.replace(',', '-')}_${source.length()}.$kind")
    }

    suspend fun run(ffmpeg: File, source: File, effects: String, seconds: Double, out: File, progress: (Int) -> Unit): Boolean = withContext(Dispatchers.IO) {
        if (out.length() > 0) return@withContext true   // pehle ban chuki; poori hi hoti hai (.part se rename)
        if (filter(effects).isEmpty()) return@withContext false
        out.parentFile?.mkdirs()
        val part = File(out.path + ".part")
        val process = ProcessBuilder(ffmpeg.path, "-y", "-nostdin", "-v", "error", "-progress", "pipe:1", "-i", source.path,
            "-map", "0:v:0?", "-map", "0:a:0", "-c:v", "copy", "-af", filter(effects), "-c:a", "aac", "-b:a", "160k", "-movflags", "+faststart", "-f", "mp4", part.path)
            .redirectErrorStream(true).start()
        val log = StringBuilder()
        val reader = thread {
            runCatching {
                process.inputStream.bufferedReader().forEachLine { line ->
                    val done = line.substringAfter("out_time_us=", "").toLongOrNull()
                    if (done != null) { if (seconds > 0) progress((done / 10_000 / seconds).toInt().coerceIn(0, 99)) }
                    else if ('=' !in line && log.length < 2000) log.appendLine(line)
                }
            }
        }
        try {
            while (!process.waitFor(100, TimeUnit.MILLISECONDS)) ensureActive()
            reader.join(500)
            if (process.exitValue() != 0) Log.w("AudioCleaner", "ffmpeg ${process.exitValue()}: $log")
            process.exitValue() == 0 && part.renameTo(out)
        } finally {
            if (process.isAlive) process.destroyForcibly()
            part.delete()
        }
    }
}
