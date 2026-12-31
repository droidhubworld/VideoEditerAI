package com.jugnuclip.app.storage

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.os.Environment
import java.io.File

/** Final video ko gallery (Movies/JugnuClip; GIF ko Pictures/JugnuClip) aur nikali aawaz ko Music/JugnuClip me rakhta hai. Android 10+ (API 29+) par kisi permission ke bina. */
object GalleryExporter {
    private fun gif(f: File) = f.extension.lowercase() in setOf("gif", "jpg", "jpeg", "png")   // tasveerein (cover bhi)
    private val SOUNDS = mapOf("m4a" to "audio/mp4", "mp3" to "audio/mpeg", "wav" to "audio/x-wav")
    private fun sound(f: File) = f.extension.lowercase() in SOUNDS
    fun folder(f: File) = if (gif(f)) "Pictures" else if (sound(f)) "Music" else "Movies"
    private fun mime(f: File) = when (f.extension.lowercase()) { "gif" -> "image/gif"; "jpg", "jpeg" -> "image/jpeg"; "png" -> "image/png"; "mov" -> "video/quicktime"; else -> SOUNDS[f.extension.lowercase()] ?: "video/mp4" }

    fun save(c: Context, video: File, displayName: String = video.name): Uri? {
        if (!video.isFile) return null
        if (Build.VERSION.SDK_INT < 29) return saveOld(c, video, displayName)
        val v = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, mime(video))
            put(MediaStore.Video.Media.RELATIVE_PATH, folder(video) + "/JugnuClip")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val r = c.contentResolver
        val uri = r.insert(if (gif(video)) MediaStore.Images.Media.EXTERNAL_CONTENT_URI else if (sound(video)) MediaStore.Audio.Media.EXTERNAL_CONTENT_URI else MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v) ?: return null
        return runCatching {
            r.openOutputStream(uri)!!.use { out -> video.inputStream().use { it.copyTo(out) } }
            r.update(uri, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
            uri
        }.getOrElse { r.delete(uri, null, null); null }
    }

    /** Android 9 aur neeche: public Movies folder me seedha likho (WRITE_EXTERNAL_STORAGE chahiye), phir gallery ko batao. */
    @Suppress("DEPRECATION")
    private fun saveOld(c: Context, video: File, displayName: String): Uri? = runCatching {
        val folder = File(Environment.getExternalStoragePublicDirectory(folder(video)), "JugnuClip").apply { mkdirs() }
        var out = File(folder, displayName)
        var n = 1
        while (out.exists()) out = File(folder, "${displayName.substringBeforeLast('.')} (${n++}).${video.extension}")
        video.copyTo(out)
        android.media.MediaScannerConnection.scanFile(c, arrayOf(out.path), arrayOf(mime(video)), null)
        Uri.fromFile(out)
    }.getOrNull()
}
