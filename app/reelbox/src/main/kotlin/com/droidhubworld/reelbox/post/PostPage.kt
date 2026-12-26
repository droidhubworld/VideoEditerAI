package com.droidhubworld.reelbox.post

import kotlinx.serialization.json.*
import java.net.URI

/** Post me mile video (ek reel = ek, carousel = kai). `owner` khaali ho sakta hai. */
data class FoundPost(val code: String, val owner: String, val videos: List<String>)

/**
 * Public post ka page apne saath JSON laata hai (`<script ... data-sjs>`), usi me MP4 ke pate hote hain.
 * Page me doosri reels (sujhav) bhi ho sakti hain, isliye sirf wahi post lete hain jiska code / pk maanga gaya.
 * Instagram page badle to yahi file badalni hogi.
 */
object PostPage {
    private const val MEDIA = "xig_polaris_media"
    private const val OPEN = "if_not_gated_logged_out"

    fun read(html: String, link: PostLink.Post): FoundPost {
        var gated = false
        var photo = false
        for (json in blocks(html)) {
            if (MEDIA !in json && "video_versions" !in json && "image_versions2" !in json) continue
            val root = runCatching { Json.parseToJsonElement(json) }.getOrNull() ?: continue
            for (media in find(root, link)) {
                if (MEDIA_GATE in media) { gated = true; continue }
                val videos = videos(media)
                if (videos.isEmpty()) { photo = photo || "image_versions2" in media || "carousel_media" in media; continue }
                return FoundPost(link.code, (media["user"] as? JsonObject)?.text("username").orEmpty(), videos)
            }
        }
        throw PostException(if (photo) PostProblem.NO_VIDEO else if (gated) PostProblem.LOGIN else PostProblem.CHANGED)
    }

    private fun blocks(html: String) = sequence {
        var at = 0
        while (true) {
            val tag = html.indexOf("<script", at).takeIf { it >= 0 } ?: break
            val open = html.indexOf('>', tag).takeIf { it >= 0 } ?: break
            val end = html.indexOf("</script>", open).takeIf { it >= 0 } ?: break
            if ("data-sjs" in html.substring(tag, open)) yield(html.substring(open + 1, end))
            at = end
        }
    }

    /** Sirf nishaan: post mili par login ke bina band hai. */
    private const val MEDIA_GATE = "reelbox:gated"
    private val gate = JsonObject(mapOf(MEDIA_GATE to JsonNull))

    private fun find(e: JsonElement, link: PostLink.Post): Sequence<JsonObject> = sequence {
        when (e) {
            is JsonArray -> for (x in e) yieldAll(find(x, link))
            is JsonObject -> {
                val media = e[MEDIA] as? JsonObject
                if (media != null) {
                    val open = media[OPEN] as? JsonObject
                    if (open == null) yield(gate) else if (mine(open, link) ?: mine(media, link) ?: true) yield(open)
                }
                if (("video_versions" in e || "image_versions2" in e || "carousel_media" in e) && mine(e, link) == true) yield(e)
                for (x in e.values) yieldAll(find(x, link))
            }
            else -> {}
        }
    }

    /** null = is object me apni pehchaan likhi hi nahi. */
    private fun mine(o: JsonObject, link: PostLink.Post): Boolean? {
        val code = o.text("code")
        val pk = (o.text("pk") ?: o.text("id"))?.substringBefore('_')
        if (code == null && pk == null) return null
        return code == link.code || pk == link.id
    }

    private fun videos(media: JsonObject): List<String> {
        val parts = (media["carousel_media"] as? JsonArray)?.filterIsInstance<JsonObject>()?.takeIf { it.isNotEmpty() } ?: listOf(media)
        return parts.mapNotNull(::best).distinct()
    }

    /** Sabse bade naap wali MP4 (inme aawaz saath hoti hai). */
    private fun best(part: JsonObject): String? = (part["video_versions"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
        .filter { isVideoHost(it.text("url")) }
        .maxByOrNull { (it.text("width")?.toLongOrNull() ?: 0) * (it.text("height")?.toLongOrNull() ?: 0) }?.text("url")

    /** File sirf Instagram / Facebook ke apne CDN se utaro. */
    private fun isVideoHost(url: String?): Boolean {
        val u = runCatching { URI(url ?: return false) }.getOrNull() ?: return false
        val h = u.host?.lowercase() ?: return false
        return u.scheme == "https" && (h.endsWith(".cdninstagram.com") || h.endsWith(".fbcdn.net"))
    }

    private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
}
