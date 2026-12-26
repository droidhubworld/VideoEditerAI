package com.droidhubworld.reelbox.post

import kotlinx.serialization.json.*

/** Facebook ka public video page. Page me aur video bhi hote hain, isliye sirf maangi hui id wala object. */
object FacebookPage {
    fun read(html: String, link: PostLink.Facebook): FoundPost {
        var seen = false
        for (root in pageJson(html, link.id)) for (video in root.objects()) {
            if (video.text("id") != link.id && video.text("videoId") != link.id) continue
            seen = true
            val url = best(video) ?: continue
            val owner = listOf("owner", "video_owner").firstNotNullOfOrNull { key -> video.objects().firstNotNullOfOrNull { (it[key] as? JsonObject)?.text("name") } }
            val cover = video.objects().firstNotNullOfOrNull { o -> listOf("preferred_thumbnail", "thumbnailImage", "first_frame_thumbnail").firstNotNullOfOrNull { picture(o[it]) } }
            return FoundPost("fb${link.id}", owner.orEmpty(), "", listOf(PostItem(url, false, cover)))
        }
        // bina login Facebook aksar video ki jagah login wala page deta hai, bina kisi redirect ke
        throw PostException(if (seen) PostProblem.CHANGED else PostProblem.LOGIN)
    }

    /** HD pehle; aawaz saath wali poori MP4 hi (alag-alag aawaz / tasveer wali nahi). */
    private fun best(video: JsonObject): String? {
        val parts = video.objects().filter { o -> o === video || (o.text("id") ?: video.text("id")) == video.text("id") }.toList()
        val ready = parts.flatMap { o -> (o["progressive_urls"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>() }
            .sortedByDescending { (it["metadata"] as? JsonObject)?.text("quality").equals("HD", ignoreCase = true) }.mapNotNull { it.text("progressive_url") }
        val named = listOf("browser_native_hd_url", "playable_url_quality_hd", "browser_native_sd_url", "playable_url").flatMap { key -> parts.mapNotNull { it.text(key) } }
        return (named.take(1).filter { isMediaHost(it) } + ready + named).firstOrNull(::isMediaHost)
    }

    private fun picture(e: JsonElement?): String? {
        val o = e as? JsonObject ?: return null
        return (o.text("uri") ?: (o["image"] as? JsonObject)?.text("uri"))?.takeIf(::isMediaHost)
    }
}
