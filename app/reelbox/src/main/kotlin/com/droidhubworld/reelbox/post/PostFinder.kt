package com.droidhubworld.reelbox.post

import java.io.IOException
import java.net.URI

/** Ek GET ka jawab. `location` = redirect kahan ka hai (khud follow nahi karte). */
class WebPage(val status: Int, val body: String, val location: String? = null)

fun interface Web { @Throws(IOException::class) fun get(url: String): WebPage }

/** Link -> video / photo ke pate. Login, cookie ya kisi server ke bina, sirf public page se. */
class PostFinder(private val web: Web) {
    fun find(text: String): FoundPost = find(PostLink.read(text))

    fun find(link: PostLink): FoundPost {
        var url = link.url
        repeat(MAX_HOPS) {
            val page = try { web.get(url) } catch (e: IOException) { throw PostException(PostProblem.OFFLINE, e) }
            when (page.status) {
                200 -> {
                    val post = link as? PostLink.Post ?: PostLink.read(url) as? PostLink.Post ?: throw PostException(PostProblem.CHANGED)
                    return PostPage.read(page.body, post)
                }
                in 300..399 -> url = next(url, page.location)
                401, 403 -> throw PostException(PostProblem.LOGIN)
                404, 410 -> throw PostException(PostProblem.GONE)
                429 -> throw PostException(PostProblem.BUSY)
                else -> throw PostException(if (page.status >= 500) PostProblem.BUSY else PostProblem.CHANGED)
            }
        }
        throw PostException(PostProblem.CHANGED)
    }

    /** Redirect sirf Instagram ke andar; login ya khaali home par bheja to post bina login nahi dikhti. */
    private fun next(from: String, location: String?): String {
        val to = runCatching { URI(from).resolve(location!!) }.getOrNull() ?: throw PostException(PostProblem.CHANGED)
        if (to.scheme != "https" || !PostLink.isInstagram(to.host)) throw PostException(PostProblem.CHANGED)
        if (to.path.isNullOrEmpty() || to.path == "/" || to.path.startsWith("/accounts/") || to.path.startsWith("/challenge")) throw PostException(PostProblem.LOGIN)
        return to.toString()
    }

    private companion object { const val MAX_HOPS = 6 }
}
