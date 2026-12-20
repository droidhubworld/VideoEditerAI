package com.jugnuclip.app.storage

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.os.Environment
import java.io.File

/** Sirf final video ko gallery (Movies/JugnuClip) me rakhta hai. Android 10+ (API 29+) par kisi permission ke bina. */
object GalleryExporter {
    fun save(c: Context, video: File, displayName: String = video.name): Uri? {
        if (!video.isFile) return null
        if (Build.VERSION.SDK_INT < 29) return saveOld(c, video, displayName)
        val v = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/JugnuClip")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val r = c.contentResolver
        val uri = r.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v) ?: return null
        return runCatching {
            r.openOutputStream(uri)!!.use { out -> video.inputStream().use { it.copyTo(out) } }
            r.update(uri, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
            uri
        }.getOrElse { r.delete(uri, null, null); null }
    }

    /** Android 9 aur neeche: public Movies folder me seedha likho (WRITE_EXTERNAL_STORAGE chahiye), phir gallery ko batao. */
    @Suppress("DEPRECATION")
    private fun saveOld(c: Context, video: File, displayName: String): Uri? = runCatching {
        val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "JugnuClip").apply { mkdirs() }
        var out = File(folder, displayName)
        var n = 1
        while (out.exists()) out = File(folder, "${displayName.substringBeforeLast('.')} (${n++}).mp4")
        video.copyTo(out)
        android.media.MediaScannerConnection.scanFile(c, arrayOf(out.path), arrayOf("video/mp4"), null)
        Uri.fromFile(out)
    }.getOrNull()
}
