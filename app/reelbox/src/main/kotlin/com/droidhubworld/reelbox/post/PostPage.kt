package com.droidhubworld.reelbox.post

import kotlinx.serialization.json.*
import java.net.URI

/** Post ki ek video ya photo. `cover` = chhoti tasveer (preview ke liye). */
data class PostItem(val url: String, val photo: Boolean, val cover: String?)

/** Ek reel = ek item, carousel = kai. `owner` aur `caption` khaali ho sakte hain. */
data class FoundPost(val code: String, val owner: String, val caption: String, val items: List<PostItem>)

/**
 * Public post ka page apne saath JSON laata hai (`<script ... data-sjs>`), usi me MP4 aur photo ke pate hote hain.
 * Page me doosri reels (sujhav) bhi ho sakti hain, isliye sirf wahi post lete hain jiska code / pk maanga gaya.
 * Instagram page badle to yahi file badalni hogi.
 */
object PostPage {
    private const val MEDIA = "xig_polaris_media"
    private const val OPEN = "if_not_gated_logged_out"

    fun read(html: String, link: PostLink.Post): FoundPost {
        var gated = false
        var empty = false
        for (json in blocks(html)) {
            if (MEDIA !in json && "video_versions" !in json && "image_versions2" !in json) continue
            val root = runCatching { Json.parseToJsonElement(json) }.getOrNull() ?: continue
            for (media in find(root, link)) {
                if (MEDIA_GATE in media) { gated = true; continue }
                val items = items(media)
                if (items.isEmpty()) {
                    // likha tha par kaam ka pata nahi nikla = page badla hai; kuchh likha hi nahi = post me media nahi
                    if ((media["video_versions"] as? JsonArray).isNullOrEmpty() && "carousel_media" !in media) empty = true
                    continue
                }
                return FoundPost(link.code, (media["user"] as? JsonObject)?.text("username").orEmpty(), (media["caption"] as? JsonObject)?.text("text").orEmpty().trim(), items)
            }
        }
        throw PostException(if (empty) PostProblem.NO_VIDEO else if (gated) PostProblem.LOGIN else PostProblem.CHANGED)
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

    private fun items(media: JsonObject): List<PostItem> {
        val parts = (media["carousel_media"] as? JsonArray)?.filterIsInstance<JsonObject>()?.takeIf { it.isNotEmpty() } ?: listOf(media)
        return parts.mapNotNull(::item).distinctBy { it.url }
    }

    private fun item(part: JsonObject): PostItem? {
        val pictures = files((part["image_versions2"] as? JsonObject)?.get("candidates"))
        val cover = (pictures.lastOrNull { it.second >= 200L * 200 } ?: pictures.firstOrNull())?.first
        // video ka pata na mile par uski jhalak ho to photo mat samjho: warna video ki jagah tasveer utregi
        val video = "video_versions" in part && part["video_versions"] !is JsonNull
        return if (video) files(part["video_versions"]).firstOrNull()?.let { PostItem(it.first, false, cover) }
        else pictures.firstOrNull()?.let { PostItem(it.first, true, cover) }
    }

    /** Pata aur naap (chaudai x oonchai), sabse bada pehle. Video ki in file me aawaz saath hoti hai. */
    private fun files(list: JsonElement?): List<Pair<String, Long>> = (list as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
        .mapNotNull { f -> f.text("url")?.takeIf(::isMediaHost)?.let { it to (f.text("width")?.toLongOrNull() ?: 0) * (f.text("height")?.toLongOrNull() ?: 0) } }
        .sortedByDescending { it.second }

    /** File sirf Instagram / Facebook ke apne CDN se utaro. */
    private fun isMediaHost(url: String): Boolean {
        val u = runCatching { URI(url) }.getOrNull() ?: return false
        val h = u.host?.lowercase() ?: return false
        return u.scheme == "https" && (h.endsWith(".cdninstagram.com") || h.endsWith(".fbcdn.net"))
    }

    private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
}
