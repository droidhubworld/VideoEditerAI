package com.droidhubworld.reelbox.post

import java.math.BigInteger
import java.net.URI

/** User ke diye text me se nikla Instagram ya Facebook ka link. */
sealed interface PostLink {
    val url: String

    /** Seedha post / reel. `id` = wahi `code` ginti ke roop me (page ke JSON me `pk`). */
    data class Post(val code: String) : PostLink {
        override val url get() = "https://www.instagram.com/p/$code/"
        val id: String get() = code.fold(BigInteger.ZERO) { sum, c -> sum * RADIX + LETTERS.indexOf(c).toBigInteger() }.toString()
    }

    /** Facebook ki public video ya reel. */
    data class Facebook(val id: String, val reel: Boolean) : PostLink {
        override val url get() = if (reel) "https://www.facebook.com/reel/$id/" else "https://www.facebook.com/watch/?v=$id"
    }

    /** Share button wala chhota link (/share/..., fb.watch/...): asli post redirect ke baad pata chalta hai. */
    data class Share(override val url: String) : PostLink

    companion object {
        private const val LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
        private val RADIX = 64.toBigInteger()
        private val WEB = Regex("""(?<![\w.-])(?:https?://)?(?:[\w-]+\.)*(?:instagram\.com|instagr\.am|facebook\.com|fb\.watch)/[^\s"'<>]*""", RegexOption.IGNORE_CASE)
        private val CODE = Regex("[A-Za-z0-9_-]{5,64}")
        private val KINDS = setOf("p", "reel", "reels", "tv")

        const val MOST = 20

        /** Text me kahin bhi likha pehla kaam ka link. Na mile to PostProblem. */
        fun read(text: String): PostLink = readAll(text).first()

        /** Saare alag-alag link, usi kram me (zyada se zyada MOST). Ek bhi na mile to PostProblem. */
        fun readAll(text: String): List<PostLink> {
            var problem = PostProblem.BAD_LINK
            val found = LinkedHashSet<PostLink>()
            for (m in WEB.findAll(text)) {
                val raw = m.value.trimEnd('.', ',', ')', '!', '।')
                val uri = runCatching { URI(if ("://" in raw) raw else "https://$raw") }.getOrNull() ?: continue
                if (!isOurs(uri.host)) continue
                if (!isInstagram(uri.host)) { facebook(uri)?.let(found::add); continue }
                val parts = uri.path.orEmpty().split('/').filter { it.isNotEmpty() }
                if (parts.firstOrNull() == "stories") { problem = PostProblem.STORY; continue }
                if (parts.firstOrNull() == "share" && parts.size >= 2) { found += Share("https://www.instagram.com/" + parts.joinToString("/") + "/"); continue }
                // /reel/CODE ya /username/reel/CODE
                val at = parts.take(2).indexOfFirst { it in KINDS }
                val code = parts.getOrNull(at + 1).takeIf { at >= 0 } ?: continue
                if (code != "audio" && CODE.matches(code)) found += Post(code)
            }
            if (found.isEmpty()) throw PostException(problem)
            return found.take(MOST)
        }

        private val ID = Regex("[0-9]{5,25}")

        private fun facebook(uri: URI): PostLink? {
            val parts = uri.path.orEmpty().split('/').filter { it.isNotEmpty() }
            val first = parts.firstOrNull() ?: return null
            if (isIn(uri.host, "fb.watch")) return Share("https://fb.watch/$first/")
            if (first == "share" && parts.size >= 2) return Share("https://www.facebook.com/" + parts.joinToString("/") + "/")
            if (first == "reel" || first == "reels") return parts.getOrNull(1)?.takeIf(ID::matches)?.let { Facebook(it, true) }
            // /watch/?v=ID, /video.php?v=ID, /username/videos/naam/ID
            val id = if (first == "watch" || first == "video.php") uri.query.orEmpty().split('&').firstOrNull { it.startsWith("v=") }?.drop(2)
                else if (parts.getOrNull(1) == "videos") parts.last() else null
            return id?.takeIf(ID::matches)?.let { Facebook(it, false) }
        }

        private fun isIn(host: String?, vararg sites: String): Boolean {
            val h = host?.lowercase() ?: return false
            return sites.any { h == it || h.endsWith(".$it") }
        }
        private fun isInstagram(host: String?) = isIn(host, "instagram.com", "instagr.am")
        fun isOurs(host: String?) = isInstagram(host) || isIn(host, "facebook.com", "fb.watch")
    }
}

enum class PostProblem { BAD_LINK, STORY, OFFLINE, LOGIN, BUSY, GONE, NO_VIDEO, CHANGED }

class PostException(val problem: PostProblem, cause: Throwable? = null) : Exception(problem.name, cause)
