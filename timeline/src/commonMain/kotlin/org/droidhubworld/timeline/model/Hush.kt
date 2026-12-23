package org.droidhubworld.timeline.model

/** Aawaz band (`quiet`) ya wapas pehle jitni: (volume, preMute). Jo pehle se chup thi uski purani aawaz yaad rahe. */
private fun hush(volume: Double, before: Double, quiet: Boolean) = when {
    quiet && volume > 0.0 -> 0.0 to volume
    !quiet && volume <= 0.0 -> (before.takeIf { it > 0.0 } ?: 1.0) to 0.0
    else -> volume to before
}
fun Clip.hush(quiet: Boolean) = hush(volume, preMute, quiet).let { copy(volume = it.first, preMute = it.second) }
fun Overlay.hush(quiet: Boolean) = hush(volume, preMute, quiet).let { copy(volume = it.first, preMute = it.second) }
