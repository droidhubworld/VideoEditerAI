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
                    // chhota link: asli post ab pate me hai
                    return when (val post = if (link is PostLink.Share) PostLink.read(url) else link) {
                        is PostLink.Post -> PostPage.read(page.body, post)
                        is PostLink.Facebook -> FacebookPage.read(page.body, post)
                        is PostLink.Share -> throw PostException(PostProblem.CHANGED)
                    }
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

    /** Redirect sirf Instagram / Facebook ke andar; login ya khaali home par bheja to post bina login nahi dikhti. */
    private fun next(from: String, location: String?): String {
        val to = runCatching { URI(from).resolve(location!!) }.getOrNull() ?: throw PostException(PostProblem.CHANGED)
        if (to.scheme != "https" || !PostLink.isOurs(to.host)) throw PostException(PostProblem.CHANGED)
        if (to.path.isNullOrEmpty() || to.path == "/" || to.path.startsWith("/accounts/") || to.path.startsWith("/challenge") || to.path.startsWith("/login") || to.path.startsWith("/checkpoint")) throw PostException(PostProblem.LOGIN)
        return to.toString()
    }

    private companion object { const val MAX_HOPS = 6 }
}
