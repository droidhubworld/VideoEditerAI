package org.droidhubworld.videomaker.storage

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.io.File

/** Sirf final video ko gallery (Movies/VideoMaker) me rakhta hai. Android 10+ (API 29+) par kisi permission ke bina. */
object GalleryExporter {
    fun save(c: Context, video: File, displayName: String = video.name): Uri? {
        if (Build.VERSION.SDK_INT < 29 || !video.isFile) return null   // purane Android par abhi nahi (alag permission chahiye)
        val v = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/VideoMaker")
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
}
