package com.droidhubworld.reelbox.post

import kotlin.test.*

/** Nakli page; naam wahi jo Facebook ke public video page me aate hain. */
class FacebookTest {
    private val id = "1234567890123"
    private fun page(json: String) = """<script type="application/json" data-sjs>{"require":[$json]}</script>"""
    private fun u(n: String) = "https:\\/\\/video.xx.fbcdn.net\\/$n.mp4?x=1"
    private fun video(body: String, of: String = id) = """{"__typename":"Video","id":"$of",$body}"""
    private fun find(html: String, text: String = "https://www.facebook.com/reel/$id") = PostFinder { WebPage(200, html) }.find(text)

    @Test fun links() {
        for (t in listOf("https://www.facebook.com/watch/?v=$id", "https://m.facebook.com/watch?app=x&v=$id&ref=1", "https://www.facebook.com/some.page/videos/$id/", "https://www.facebook.com/page/videos/ek-naam/$id/?a=b", "facebook.com/video.php?v=$id"))
            assertEquals(PostLink.Facebook(id, false), PostLink.read(t), t)
        assertEquals(PostLink.Facebook(id, true), PostLink.read("https://www.facebook.com/reel/$id/?mibextid=x"))
        assertEquals(PostLink.Share("https://fb.watch/aBc_1/"), PostLink.read("https://fb.watch/aBc_1/?x=1"))
        assertEquals(PostLink.Share("https://www.facebook.com/share/r/aBc1/"), PostLink.read("https://www.facebook.com/share/r/aBc1/"))
        for (t in listOf("https://www.facebook.com/some.page", "https://www.facebook.com/watch/", "https://notfacebook.com/reel/$id", "https://facebook.com.evil.example/reel/$id"))
            assertFailsWith<PostException>(t) { PostLink.read(t) }
    }

    @Test fun hdFromBothShapes() {
        val old = find(page(video(""""owner":{"name":"Meri Dukaan"},"preferred_thumbnail":{"image":{"uri":"https://scontent.xx.fbcdn.net/c.jpg"}},"videoDeliveryLegacyFields":{"browser_native_sd_url":"${u("sd")}","browser_native_hd_url":"${u("hd")}"}""")))
        assertEquals(FoundPost("fb$id", "Meri Dukaan", "", listOf(PostItem("https://video.xx.fbcdn.net/hd.mp4?x=1", false, "https://scontent.xx.fbcdn.net/c.jpg"))), old)
        val new = find(page(video(""""videoDeliveryResponseFragment":{"videoDeliveryResponseResult":{"progressive_urls":[{"progressive_url":"${u("a")}","metadata":{"quality":"SD"}},{"progressive_url":null},{"progressive_url":"${u("b")}","metadata":{"quality":"HD"}}]}}""")))
        assertContains(new.items.single().url, "/b.mp4")
    }

    @Test fun onlyTheAskedVideo() {
        val other = video(""""playable_url":"${u("other")}"""", "999999999")
        assertEquals(PostProblem.LOGIN, assertFailsWith<PostException> { find(page(other)) }.problem)
        // maangi hui video ke andar rakha sujhav bhi nahi
        assertEquals(PostProblem.CHANGED, assertFailsWith<PostException> { find(page(video(""""next":$other"""))) }.problem)
        assertContains(find(page("$other,${video(""""playable_url":"${u("mine")}"""")}")).items.single().url, "mine")
    }

    @Test fun shortLinkAndLogin() {
        val web = Web { url -> if ("fb.watch" in url) WebPage(302, "", "https://www.facebook.com/watch/?v=$id&ref=x") else WebPage(200, page(video(""""playable_url":"${u("v")}""""))) }
        assertEquals("fb$id", PostFinder(web).find("https://fb.watch/aBc_1/").code)
        assertEquals(PostProblem.LOGIN, assertFailsWith<PostException> { PostFinder { WebPage(302, "", "https://www.facebook.com/login/?next=x") }.find("facebook.com/reel/$id") }.problem)
    }
}
