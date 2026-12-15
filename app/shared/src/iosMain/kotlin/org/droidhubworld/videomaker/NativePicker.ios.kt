package org.droidhubworld.videomaker

actual val hasNativePicker: Boolean = false

/** Yahan abhi system chooser nahi jura: ऐप ka apna dialog chalta hai. */
actual suspend fun nativePick(folder: Boolean, kinds: Set<String>?, start: String?, title: String): String? = null
