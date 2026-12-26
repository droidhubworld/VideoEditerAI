package com.droidhubworld.reelbox.post

import java.math.BigInteger
import java.net.URI

/** User ke diye text me se nikla Instagram ka link. */
sealed interface PostLink {
    val url: String

    /** Seedha post / reel. `id` = wahi `code` ginti ke roop me (page ke JSON me `pk`). */
    data class Post(val code: String) : PostLink {
        override val url get() = "https://www.instagram.com/p/$code/"
        val id: String get() = code.fold(BigInteger.ZERO) { sum, c -> sum * RADIX + LETTERS.indexOf(c).toBigInteger() }.toString()
    }

    /** Share button wala chhota link (/share/...): asli post redirect ke baad pata chalta hai. */
    data class Share(override val url: String) : PostLink

    companion object {
        private const val LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
        private val RADIX = 64.toBigInteger()
        private val WEB = Regex("""(?<![\w.-])(?:https?://)?(?:[\w-]+\.)*(?:instagram\.com|instagr\.am)/[^\s"'<>]*""", RegexOption.IGNORE_CASE)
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
                if (!isInstagram(uri.host)) continue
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

        fun isInstagram(host: String?): Boolean {
            val h = host?.lowercase() ?: return false
            return listOf("instagram.com", "instagr.am").any { h == it || h.endsWith(".$it") }
        }
    }
}

enum class PostProblem { BAD_LINK, STORY, OFFLINE, LOGIN, BUSY, GONE, NO_VIDEO, CHANGED }

class PostException(val problem: PostProblem, cause: Throwable? = null) : Exception(problem.name, cause)
