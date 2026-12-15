package org.droidhubworld.videomaker.cloud.mirror

import kotlinx.serialization.json.*
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration

/**
 * Models ka pakka (pinned) suchi-patra `<data>/models.json`: har model ka asli source (url) aur sha256.
 *  - Manifest me `upstream` ke roop me jata hai: app pehle asli source se utarta hai, nahi chale to hamare server se.
 *  - Server chalte hi `sync()` hamari backup copy ko dekhta hai; koi model gayab ya kharab ho to asli source se phir utar leta hai.
 * "Latest" ko aankh band karke nahi apnate: naya model version tabhi aata hai jab aap models.json me khud badlo.
 */
class Mirror(private val dataDir: File) {
    data class Item(val path: String, val url: String, val sha256: String)

    private val http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(20)).build()

    fun items(): List<Item> = runCatching {
        Json.parseToJsonElement(File(dataDir, "models.json").readText()).jsonObject["models"]!!.jsonArray.map {
            val o = it.jsonObject
            Item(o["path"]!!.jsonPrimitive.content, o["url"]!!.jsonPrimitive.content, o["sha256"]!!.jsonPrimitive.content)
        }
    }.getOrDefault(emptyList())

    private fun sha(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i -> val b = ByteArray(256 * 1024); while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun target(it: Item): File? {
        val base = dataDir.canonicalFile
        val f = File(base, it.path).canonicalFile
        return f.takeIf { x -> x.path.startsWith(File(base, "models").path + File.separator) }
    }

    /** Har model ke liye: sahi ho to chhodo, warna asli source se utaro. Haal ka byora lautata hai. */
    fun sync(log: (String) -> Unit = {}): Map<String, String> = items().associate { item ->
        val dest = target(item)
        item.path to when {
            dest == null -> "galat path"
            dest.isFile && sha(dest) == item.sha256 -> "theek"
            else -> try {
                dest.parentFile.mkdirs()
                val tmp = File(dest.parentFile, dest.name + ".part")
                log("utar raha hu: ${item.path}")
                val r = http.send(HttpRequest.newBuilder(URI(item.url)).GET().build(), HttpResponse.BodyHandlers.ofFile(tmp.toPath()))
                if (r.statusCode() != 200) { tmp.delete(); "fail (HTTP ${r.statusCode()})" }
                else if (sha(tmp) != item.sha256) { tmp.delete(); "fail (checksum nahi mila)" }
                else { java.nio.file.Files.move(tmp.toPath(), dest.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING); "utara" }
            } catch (e: Exception) { "fail (${e.message})" }
        }.also { log("${item.path}: $it") }
    }
}
