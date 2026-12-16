package org.droidhubworld.videomaker.storage

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

/** User ki chuni file (content://) ko ऐप ke private `inputs/` me copy karo; wahi path aage tools ko jaata hai. */
object ImportFile {
    fun safeName(raw: String): String = raw.substringAfterLast('/').replace(Regex("""[^\p{L}\p{N}._ -]"""), "_").trim().ifEmpty { "file" }.takeLast(80)

    /** Kai uri project ke `destDir` me copy karo (destDir ऐप ke andar ho). Kitne safal hue wahi lautata hai. */
    fun copyAll(c: Context, uris: List<Uri>, destDir: File, paths: AppPaths): Int {
        if (paths.safe(destDir.path) == null) return 0
        destDir.mkdirs()
        return uris.count { uri -> runCatching {
            val name = c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
            var dest = File(destDir, safeName(name ?: "video.mp4"))
            if (dest.exists()) dest = File(destDir, "${System.currentTimeMillis()}-${dest.name}")
            c.contentResolver.openInputStream(uri)!!.use { i -> dest.outputStream().use { o -> i.copyTo(o) } }
        }.isSuccess }
    }

    fun copyIn(c: Context, uri: Uri, paths: AppPaths): String? = runCatching {
        val name = c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
        val dest = File(paths.inputs, "${System.currentTimeMillis()}-${safeName(name ?: "file")}")
        c.contentResolver.openInputStream(uri)!!.use { i -> dest.outputStream().use { o -> i.copyTo(o) } }
        dest.path
    }.getOrNull()
}
