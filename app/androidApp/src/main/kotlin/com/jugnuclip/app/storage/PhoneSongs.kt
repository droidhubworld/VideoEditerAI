package com.jugnuclip.app.storage

import android.Manifest
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import org.droidhubworld.timeline.host.PhoneSong
import java.io.File

/** Phone me rakhe gaane (Sound popup ka "Your music"). Sirf soochi padhte hain; jo gaana chuno wahi project me copy hota hai. */
object PhoneSongs {
    val PERMISSION = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

    fun list(c: Context): List<PhoneSong> {
        val out = ArrayList<PhoneSong>()
        val m = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        // ghanti, alarm aur notification ki chhoti aawaazein nahi
        val only = "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND ${MediaStore.Audio.Media.IS_ALARM} = 0 AND ${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND ${MediaStore.Audio.Media.DURATION} >= 1000"
        runCatching {
            c.contentResolver.query(m, arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DISPLAY_NAME, MediaStore.Audio.Media.DURATION), only, null, "${MediaStore.Audio.Media.DATE_ADDED} DESC")?.use {
                while (it.moveToNext()) out += PhoneSong(Uri.withAppendedPath(m, it.getLong(0).toString()).toString(), it.getString(1) ?: "", it.getLong(2) / 1000.0)
            }
        }.onFailure { android.util.Log.w("PhoneSongs", "soochi", it) }
        return out
    }

    /** `folder` me copy; wahi gaana pehle se ho to wahi file. */
    fun copy(c: Context, song: PhoneSong, folder: File): String? = runCatching {
        folder.mkdirs()
        val name = song.name.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trimStart('.').ifBlank { "song.mp3" }
        val long = c.contentResolver.openFileDescriptor(Uri.parse(song.id), "r")!!.use { it.statSize }
        // isi naam ka doosra gaana pehle se ho to naam ke peechhe ank
        val stem = name.substringBeforeLast('.'); val end = name.substringAfterLast('.', "mp3")
        val dest = generateSequence(1) { it + 1 }.map { File(folder, if (it == 1) "$stem.$end" else "$stem ($it).$end") }.first { !it.exists() || it.length() == long }
        if (dest.exists()) return dest.path
        val part = File(folder, dest.name + ".part")   // beech me ruka to adhoori file gaana na mani jaye
        c.contentResolver.openInputStream(Uri.parse(song.id))!!.use { i -> part.outputStream().use { o -> i.copyTo(o) } }
        check(part.renameTo(dest)); dest.path
    }.onFailure { android.util.Log.w("PhoneSongs", "copy", it) }.getOrNull()
}
