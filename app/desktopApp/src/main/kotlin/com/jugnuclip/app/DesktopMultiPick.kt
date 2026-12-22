package com.jugnuclip.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.EventQueue
import java.awt.FileDialog
import java.awt.Frame

private val MEDIA = setOf("mp4", "mov", "m4v", "mkv", "avi", "webm", "jpg", "jpeg", "png", "webp", "heic")

/** System ka file panel, ek saath kai files (videos / photos, ya `types` extension ki). Naam ke kram me. */
suspend fun pickManyMedia(types: Set<String> = MEDIA): List<String> = withContext(Dispatchers.IO) {
    var result = emptyList<String>()
    EventQueue.invokeAndWait {
        val d = FileDialog(null as Frame?, "JugnuClip", FileDialog.LOAD)
        d.isMultipleMode = true
        d.setFilenameFilter { _, name -> name.substringAfterLast('.', "").lowercase() in types }
        d.isVisible = true
        result = d.files.map { it.path }.sorted()
        d.dispose()
    }
    result
}
