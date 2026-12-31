package com.jugnuclip.app.timeline

import org.droidhubworld.timeline.model.Casting

/** Ek baar dekhi hui video (chhote frame aur chehre), app khuli rahe tab tak: reel banate waqt aur Replace me dobara na dekhni pade. */
internal object Watched {
    private const val MOST = 24
    private val seen = LinkedHashMap<String, Casting.Media>()
    private fun name(path: String) = path.substringAfter("/files/", path)   // /data/user/0/... aur /data/data/... ek hi jagah hain
    fun of(path: String): Casting.Media? = seen[name(path)]
    fun keep(path: String, m: Casting.Media) { seen.remove(name(path)); seen[name(path)] = m; while (seen.size > MOST) seen.remove(seen.keys.first()) }
}
