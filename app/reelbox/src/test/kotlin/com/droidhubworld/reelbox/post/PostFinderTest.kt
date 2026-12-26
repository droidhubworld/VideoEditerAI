package com.droidhubworld.reelbox.post

import java.io.IOException
import kotlin.test.*

/** Asli network nahi: nakli page. Page ka dhaancha wahi jo Instagram bina login ke public post par bhejta hai. */
class PostFinderTest {
    private val code = "aye83DjauH"
    private val id = "482584233761418119"
    private fun v(name: String, w: Int, h: Int, host: String = "scontent.cdninstagram.com") = """{"url":"https:\/\/$host\/$name.mp4?a=1&b=2","width":$w,"height":$h}"""
    private fun media(body: String, pk: String = id) = """{"pk":"$pk","user":{"username":"naturelover"},$body}"""
    private fun page(media: String) = """<html><script>var a=1</script><script type="application/json" data-len="9" data-sjs>
        {"require":[["ScheduledServerJS","handle",null,[{"__bbox":{"require":[["RelayPrefetchedStreamCache","next",[],["k",{"__bbox":{"result":{"data":$media}}}]]]}}]]]}</script></html>"""
    private fun open(media: String) = page("""{"xig_polaris_media":{"if_not_gated_logged_out":$media}}""")

    private fun find(text: String, web: Web) = PostFinder(web).find(text)
    private fun problem(text: String = "https://www.instagram.com/reel/$code/", web: Web) = assertFailsWith<PostException> { find(text, web) }.problem

    @Test fun codeBecomesTheNumber() = assertEquals(id, PostLink.Post(code).id)

    @Test fun everyKindOfLink() {
        for (t in listOf("https://www.instagram.com/reel/$code/?igsh=abc==", "instagram.com/p/$code", "http://m.instagram.com/tv/$code/", "https://www.instagram.com/some.user/reel/$code/",
            "https://www.instagram.com/reels/$code", "देखो यह रील: https://instagr.am/p/$code/।", "x https://example.com/p/zzzzzz https://instagram.com/reel/$code"))
            assertEquals(PostLink.Post(code), PostLink.read(t), t)
        assertEquals(PostLink.Share("https://www.instagram.com/share/reel/BAx_1/"), PostLink.read("https://www.instagram.com/share/reel/BAx_1/?x=1"))
    }

    @Test fun wrongLinks() {
        for (t in listOf("", "hello", "https://www.instagram.com/", "https://www.instagram.com/some.user/", "https://www.instagram.com/reels/audio/12345678/", "https://notinstagram.com/p/$code", "https://instagram.com.evil.example/p/$code"))
            assertEquals(PostProblem.BAD_LINK, problem(t) { fail("network nahi chalna chahiye") }, t)
        assertEquals(PostProblem.STORY, problem("https://www.instagram.com/stories/me/123/") { fail("network") })
    }

    @Test fun biggestVideoWins() {
        val post = find("https://www.instagram.com/reel/$code/") { url -> assertEquals("https://www.instagram.com/p/$code/", url)
            WebPage(200, open(media(""""video_versions":[${v("small", 480, 854)},${v("big", 1080, 1920)},${v("mid", 720, 1280)}]"""))) }
        assertEquals(FoundPost(code, "naturelover", "", listOf(PostItem("https://scontent.cdninstagram.com/big.mp4?a=1&b=2", false, null))), post)
    }

    private fun p(name: String, w: Int) = v(name, w, w).replace(".mp4", ".jpg")

    @Test fun carouselGivesVideosPhotosCoversAndCaption() {
        val body = """"caption":{"text":" Diwali \n#lights "},"carousel_media":[
            {"video_versions":[${v("one", 1, 1)}],"image_versions2":{"candidates":[${p("c-big", 1080)},${p("c-mid", 320)},${p("c-tiny", 50)}]}},
            {"video_versions":null,"image_versions2":{"candidates":[${p("photo-small", 320)},${p("photo", 1080)}]}},
            {"video_versions":[],"image_versions2":{"candidates":[${p("lost-video", 1080)}]}},
            {"video_versions":[${v("two", 1, 1, "video.xx.fbcdn.net")}]}]"""
        val post = find("instagram.com/p/$code") { WebPage(200, open(media(body))) }
        assertEquals("Diwali \n#lights", post.caption)
        assertEquals(listOf(false, true, false), post.items.map { it.photo })
        assertContains(post.items[0].cover!!, "c-mid"); assertContains(post.items[1].url, "/photo.jpg"); assertNull(post.items[2].cover)
    }

    @Test fun manyLinksOnceEachInOrder() {
        val links = PostLink.readAll("https://instagram.com/reel/AAAAAAAA/ x https://www.instagram.com/stories/a/1 https://instagram.com/p/BBBBBBBB\nhttps://www.instagram.com/p/AAAAAAAA/?igsh=1")
        assertEquals(listOf(PostLink.Post("AAAAAAAA"), PostLink.Post("BBBBBBBB")), links)
        assertEquals(PostLink.MOST, PostLink.readAll((100..150).joinToString(" ") { "instagram.com/p/CODE$it" }).size)
    }

    @Test fun olderPageShape() {
        val other = media(""""video_versions":[${v("other", 9, 9)}]""", "77")
        val html = page("""{"items":[$other,{"code":"$code","video_versions":[${v("mine", 1, 1)}]}]}""")
        assertContains(find("instagram.com/p/$code") { WebPage(200, html) }.items.single().url, "mine")
    }

    @Test fun neverSomeoneElsesVideoOrHost() {
        assertEquals(PostProblem.CHANGED, problem { WebPage(200, open(media(""""video_versions":[${v("other", 9, 9)}]""", "77"))) })
        assertEquals(PostProblem.CHANGED, problem { WebPage(200, open(media(""""video_versions":[${v("x", 9, 9, "evil.example")}]"""))) })
    }

    @Test fun shareLinkFollowsTheRedirect() {
        val post = find("https://www.instagram.com/share/reel/BAx_1/") { url ->
            if ("/share/" in url) WebPage(302, "", "/reel/$code/?igsh=1") else WebPage(200, open(media(""""video_versions":[${v("a", 1, 1)}]"""))) }
        assertEquals(code, post.code)
    }

    @Test fun clearReasons() {
        assertEquals(PostProblem.LOGIN, problem { WebPage(302, "", "https://www.instagram.com/accounts/login/?next=x") })
        assertEquals(PostProblem.LOGIN, problem { WebPage(200, page("""{"xig_polaris_media":{"if_not_gated_logged_out":null}}""")) })
        assertEquals(PostProblem.NO_VIDEO, problem { WebPage(200, open(media(""""image_versions2":{}"""))) })
        assertEquals(PostProblem.GONE, problem { WebPage(404, "") })
        assertEquals(PostProblem.BUSY, problem { WebPage(429, "") })
        assertEquals(PostProblem.OFFLINE, problem { throw IOException("no net") })
        assertEquals(PostProblem.CHANGED, problem { WebPage(200, "<html>naya roop</html>") })
        assertEquals(PostProblem.CHANGED, problem { WebPage(302, "", "https://evil.example/") })
        assertEquals(PostProblem.CHANGED, problem { WebPage(302, "", "/p/$code/") })   // ghoomta redirect
    }
}
