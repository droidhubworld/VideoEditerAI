package com.jugnuclip.app.projects

import com.jugnuclip.app.config.Config
import com.jugnuclip.app.jobs.FfmpegRun
import com.jugnuclip.app.routes.mediaInfo
import java.io.File

/**
 * "Smooth playback copies": badi video ki halki (540p H.264) copy, sirf editor me chalane ke liye. `<appHome>/light` me;
 * final video hamesha asli file se. Samay asli jaisa hi, isliye wahi second dono me ek hi frame hai.
 */
object LightCopies {
    private const val KEEP = 8L * 1024 * 1024 * 1024
    /** Itni chhoti H.264 video waise hi halki hai. */
    private const val EASY = 720
    private val dir get() = File(Config.appHome, "light")
    private fun file(f: File) = File(dir, ProjectCaches.cacheName(f, "light", "mp4"))

    /** Copy bani ho to wo, warna asli. */
    fun of(f: File): File = file(f).takeIf { it.isFile }?.also { it.setLastModified(System.currentTimeMillis()) } ?: f

    /** Zaroorat na ho ya ban jaye to true. */
    fun make(f: File, progress: (Int) -> Unit): Boolean {
        val out = file(f)
        if (out.isFile) return true
        val info = mediaInfo(f)
        val video = info.lineSequence().firstOrNull { it.trimStart().startsWith("Stream #") && "Video:" in it } ?: return false
        val (w, h) = Regex(" (\\d{2,5})x(\\d{2,5})").find(video)?.destructured?.let { (a, b) -> a.toInt() to b.toInt() } ?: return false
        if (minOf(w, h) <= EASY && "h264" in video) return true
        val seconds = Regex("Duration: (\\d+):(\\d+):(\\d+(\\.\\d+)?)").find(info)?.destructured?.let { (a, b, c) -> a.toInt() * 3600 + b.toInt() * 60 + c.toDouble() } ?: return false
        dir.mkdirs()
        if (dir.usableSpace < 3L * 1024 * 1024 * 1024) return false
        // har aadhe second par poora frame: kahin se bhi turant chale. Do hi dhaage, taaki editor na ruke
        val made = FfmpegRun.run({ listOf("-i", f.path, "-map", "0:v:0", "-an", "-sn", "-dn", "-vf", "scale=w='if(gt(iw,ih),-2,540)':h='if(gt(iw,ih),540,-2)'", "-fps_mode", "passthrough",
            "-c:v", "libx264", "-preset", "ultrafast", "-crf", "25", "-pix_fmt", "yuv420p", "-force_key_frames", "expr:gte(t,n_forced*0.5)", "-threads", "2", "-f", "mp4", it.path) }, seconds, out, progress)
        prune()
        return made != null
    }

    fun clear() { dir.listFiles()?.forEach { it.delete() } }

    private fun prune() {
        var left = KEEP
        dir.listFiles().orEmpty().filter { it.extension == "mp4" }.sortedByDescending { it.lastModified() }.forEach { left -= it.length(); if (left < 0) it.delete() }
    }
}
