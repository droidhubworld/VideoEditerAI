package org.droidhubworld.videomaker

/** Is platform par system ka apna file/folder chooser hai? (Desktop: haan. Baaki: nahi, wahan ऐप ka apna dialog chalta hai.) */
expect val hasNativePicker: Boolean

/**
 * Sistem ka asli chooser kholo (Mac me wahi Finder jaisa). Chuna hua path, ya radd karne par null.
 * `kinds`: "video", "image", "audio" (null = sab). `start`: kholne ki jagah (na ho to system ki yaad rakhi hui).
 */
expect suspend fun nativePick(folder: Boolean, kinds: Set<String>?, start: String?, title: String): String?
