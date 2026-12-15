package org.droidhubworld.videomaker

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.EventQueue
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

actual val hasNativePicker: Boolean = true

private val exts = mapOf(
    "video" to setOf("mp4", "mov", "m4v", "mkv", "avi", "webm"),
    "image" to setOf("jpg", "jpeg", "png", "webp", "heic", "bmp", "gif"),
    "audio" to setOf("mp3", "wav", "m4a", "aac", "flac", "ogg"),
)

/** AWT ka FileDialog: Mac par asli system panel (NSOpenPanel), ऐप ki window ke saath, aakhri kholi hui jagah yaad rakhta hai. */
actual suspend fun nativePick(folder: Boolean, kinds: Set<String>?, start: String?, title: String): String? = withContext(Dispatchers.IO) {
    var result: String? = null
    val key = "apple.awt.fileDialogForDirectories"; val before = System.getProperty(key)
    try {
        System.setProperty(key, folder.toString())
        EventQueue.invokeAndWait {
            val d = FileDialog(null as Frame?, title, FileDialog.LOAD)
            start?.let { File(it).let { f -> (if (f.isDirectory) f else f.parentFile)?.takeIf { p -> p.isDirectory }?.let { p -> d.directory = p.path } } }
            if (!folder && kinds != null) {
                val ok = kinds.flatMap { exts[it].orEmpty() }.toSet()
                if (ok.isNotEmpty()) d.setFilenameFilter { _, name -> name.substringAfterLast('.', "").lowercase() in ok }
            }
            d.isVisible = true                           // yahin rukta hai jab tak user chun na le / radd na kare
            val f = d.file
            if (f != null) result = File(d.directory, f).path
            d.dispose()
        }
    } finally { if (before == null) System.clearProperty(key) else System.setProperty(key, before) }
    result
}
