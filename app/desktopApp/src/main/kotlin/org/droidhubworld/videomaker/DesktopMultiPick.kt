package org.droidhubworld.videomaker

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.EventQueue
import java.awt.FileDialog
import java.awt.Frame

private val MEDIA = setOf("mp4", "mov", "m4v", "mkv", "avi", "webm", "jpg", "jpeg", "png", "webp", "heic")

/** Mac ka file panel, ek saath kai videos/photos. Naam ke kram me. */
suspend fun pickManyMedia(): List<String> = withContext(Dispatchers.IO) {
    var result = emptyList<String>()
    EventQueue.invokeAndWait {
        val d = FileDialog(null as Frame?, "VideoMaker", FileDialog.LOAD)
        d.isMultipleMode = true
        d.setFilenameFilter { _, name -> name.substringAfterLast('.', "").lowercase() in MEDIA }
        d.isVisible = true
        result = d.files.map { it.path }.sorted()
        d.dispose()
    }
    result
}
