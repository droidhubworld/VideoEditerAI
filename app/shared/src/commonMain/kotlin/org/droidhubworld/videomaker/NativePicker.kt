package org.droidhubworld.videomaker

/**
 * Phone par kai videos ek saath chunna: chune hue sab videos project ke `destDir` me copy hote hain, kitne aaye wahi lautata hai.
 * Handler Android ki MainActivity jodti hai; baaki platform par null (wahan folder chuna jata hai).
 */
object ManyPicker { var handler: (suspend (destDir: String) -> Int)? = null }

/** Is platform par system ka apna file/folder chooser hai? (Desktop: haan. Baaki: nahi, wahan ऐप ka apna dialog chalta hai.) */
expect val hasNativePicker: Boolean

/**
 * Sistem ka asli chooser kholo (Mac me wahi Finder jaisa). Chuna hua path, ya radd karne par null.
 * `kinds`: "video", "image", "audio" (null = sab). `start`: kholne ki jagah (na ho to system ki yaad rakhi hui).
 */
expect suspend fun nativePick(folder: Boolean, kinds: Set<String>?, start: String?, title: String): String?
