package org.droidhubworld.videomaker

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Android par file chunna: system ka chooser (gallery / files). MainActivity `launcher` jodti hai aur chuni hui file ko
 * ऐप ke private folder me copy karke uska path `deliver` se lautati hai (ऐप original file kabhi nahi badalta).
 * Folder chunna Android par zaroori nahi (sab ऐप ke andar rehta hai): null lautata hai.
 */
object PickerHost {
    @Volatile var launcher: ((mime: String) -> Unit)? = null
    @Volatile private var pending: CompletableDeferred<String?>? = null

    internal fun begin(): CompletableDeferred<String?> = CompletableDeferred<String?>().also { pending?.complete(null); pending = it }
    fun deliver(path: String?) { pending?.complete(path); pending = null }

    fun mimeFor(kinds: Set<String>?): String = when (kinds?.singleOrNull()) { "video" -> "video/*"; "image" -> "image/*"; "audio" -> "audio/*"; else -> "*/*" }
}

actual val hasNativePicker: Boolean = true

actual suspend fun nativePick(folder: Boolean, kinds: Set<String>?, start: String?, title: String): String? {
    if (folder) return null
    val launch = PickerHost.launcher ?: return null
    val d = PickerHost.begin()
    withContext(Dispatchers.Main) { launch(PickerHost.mimeFor(kinds)) }
    return d.await()
}
