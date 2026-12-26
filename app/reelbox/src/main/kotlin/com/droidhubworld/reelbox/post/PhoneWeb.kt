package com.droidhubworld.reelbox.post

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Asli network. Computer wala page maangte hain: usi me post ka JSON hota hai. */
object PhoneWeb : Web {
    const val BROWSER = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36"
    private const val MAX_BYTES = 12_000_000

    override fun get(url: String): WebPage {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000
            c.readTimeout = 25_000
            c.setRequestProperty("User-Agent", BROWSER)
            c.setRequestProperty("Accept", "text/html,application/xhtml+xml")
            c.setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            val status = c.responseCode
            if (status != 200) return WebPage(status, "", c.getHeaderField("Location"))
            val out = ByteArrayOutputStream()
            c.inputStream.use { from ->
                val part = ByteArray(32_768)
                while (true) {
                    val n = from.read(part)
                    if (n < 0) break
                    out.write(part, 0, n)
                    if (out.size() > MAX_BYTES) throw IOException("page too big")
                }
            }
            return WebPage(200, out.toString("UTF-8"))
        } finally { c.disconnect() }
    }
}
