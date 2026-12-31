package com.jugnuclip.app.sounds

import com.jugnuclip.app.config.Config
import java.io.File

/**
 * App ke apne sound effects (`scripts/make_sounds.py`). Jar ke andar aate hain; timeline aur export ko asli file chahiye,
 * isliye app ke private folder me ek baar khol kar rakhe jate hain.
 */
object SoundPack {
    private val KINDS = setOf("whoosh", "click", "transition", "pop", "impact")
    class Sound(val file: File, val kind: String, val seconds: Double)

    private val folder get() = File(Config.appHome, "sounds")
    private fun open(name: String) = SoundPack::class.java.getResourceAsStream("/sounds/$name")

    @Synchronized
    fun list(): List<Sound> = open("index.txt")?.use { it.bufferedReader().readLines() }.orEmpty().mapNotNull { row ->
        val (name, kind, seconds) = row.split('|').takeIf { it.size == 3 } ?: return@mapNotNull null
        if (kind !in KINDS) return@mapNotNull null   // naye samooh sirf phone par
        val file = File(folder, name)
        val bytes = open(name)?.use { it.readBytes() } ?: return@mapNotNull null
        if (file.length() != bytes.size.toLong()) { folder.mkdirs(); file.writeBytes(bytes) }
        Sound(file, kind, seconds.toDoubleOrNull() ?: 0.0)
    }

    /** Private folder ka yahi hissa bajaya / padha ja sakta hai (canonical path do). */
    fun owns(f: File) = f.parentFile == folder.canonicalFile
}
