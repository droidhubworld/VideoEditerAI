package com.jugnuclip.app.share

import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.storage.AppPaths
import com.jugnuclip.app.tools.clip.ClipModels
import com.jugnuclip.app.whisper.WhisperModels
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.io.File
import java.io.InputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom

/** Models ki ek file: `rel` models folder ke andar ka raasta (jaise whisper/x.bin). `.ok` nishaan alag file nahi, `ok` flag hai. */
internal class ShareFile(val rel: String, val size: Long, val sha: String, val ok: Boolean)

private fun sha256(f: File): String {
    val md = MessageDigest.getInstance("SHA-256")
    f.inputStream().use { i -> val b = ByteArray(256 * 1024); while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) } }
    return md.digest().joinToString("") { "%02x".format(it) }
}

/** Models folder ki poori, jaanchi hui files (adhuri `.part` aur bina nishaan wali nahi). */
internal fun shareableModels(paths: AppPaths, hash: Boolean): List<ShareFile> {
    val root = paths.models.canonicalFile
    return root.walkTopDown().filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".ok") && File(it.path + ".ok").isFile }
        .map { ShareFile(it.relativeTo(root).path.replace(File.separatorChar, '/'), it.length(), if (hash) sha256(it) else "", true) }.toList()
}

/** Sender: Wi-Fi par chhota server. Sirf manifest me likhi files, sahi code ke saath, 5 galat code ke baad band. */
internal class ShareServer(private val paths: AppPaths, private val files: List<ShareFile>, private val code: String) {
    private val server = ServerSocket(0)
    @Volatile private var closed = false
    @Volatile private var failures = 0
    val port get() = server.localPort

    fun start() {
        Thread({
            while (!closed) {
                val c = try { server.accept() } catch (_: Exception) { break }
                Thread({ runCatching { handle(c) }; runCatching { c.close() } }, "share-conn").start()
            }
        }, "share-accept").start()
    }

    fun stop() { closed = true; runCatching { server.close() } }

    private fun reply(out: java.io.OutputStream, status: String, type: String, len: Long) {
        out.write("HTTP/1.1 $status\r\nContent-Type: $type\r\nContent-Length: $len\r\nConnection: close\r\n\r\n".toByteArray())
    }

    private fun handle(c: Socket) {
        c.soTimeout = 30_000
        val ins = c.getInputStream().buffered(); val out = c.getOutputStream()
        val first = readLine(ins) ?: return
        val headers = HashMap<String, String>()
        while (true) { val l = readLine(ins) ?: return; if (l.isEmpty()) break; val i = l.indexOf(':'); if (i > 0) headers[l.substring(0, i).trim().lowercase()] = l.substring(i + 1).trim() }
        val given = headers["x-share-code"].orEmpty()
        if (failures >= 5 || !MessageDigest.isEqual(given.toByteArray(), code.toByteArray())) { failures++; reply(out, "403 Forbidden", "text/plain", 0); return }
        val parts = first.split(' ')
        if (parts.size < 2 || parts[0] != "GET") { reply(out, "400 Bad Request", "text/plain", 0); return }
        val path = parts[1]
        if (path == "/manifest") {
            val body = buildJsonObject {
                put("app", "jugnuclip")
                put("files", JsonArray(files.map { f -> buildJsonObject { put("p", f.rel); put("size", f.size); put("sha", f.sha) } }))
            }.toString().toByteArray()
            reply(out, "200 OK", "application/json", body.size.toLong()); out.write(body); out.flush(); return
        }
        if (path.startsWith("/file?p=")) {
            val rel = URLDecoder.decode(path.removePrefix("/file?p="), "UTF-8")
            val f = files.firstOrNull { it.rel == rel } ?: run { reply(out, "404 Not Found", "text/plain", 0); return }
            val file = File(paths.models, f.rel)
            reply(out, "200 OK", "application/octet-stream", file.length())
            file.inputStream().use { it.copyTo(out, 128 * 1024) }
            out.flush(); return
        }
        reply(out, "404 Not Found", "text/plain", 0)
    }

    private fun readLine(i: InputStream): String? {
        val sb = StringBuilder()
        while (sb.length < 4096) { val b = i.read(); if (b < 0) return null; if (b == '\n'.code) return sb.toString().trimEnd('\r'); sb.append(b.toChar()) }
        return null
    }
}

/** Receiver: raw socket (seedha LAN IP, cleartext HTTP rok se bachne ke liye). */
internal class ShareClient(private val paths: AppPaths) {
    private class Resp(val status: Int, val length: Long, val body: InputStream, val sock: Socket)

    private fun get(host: String, port: Int, path: String, code: String): Resp {
        val s = Socket(); s.connect(java.net.InetSocketAddress(host, port), 8_000); s.soTimeout = 30_000
        s.getOutputStream().write("GET $path HTTP/1.1\r\nHost: $host\r\nX-Share-Code: $code\r\nConnection: close\r\n\r\n".toByteArray())
        val ins = s.getInputStream().buffered()
        fun line(): String { val sb = StringBuilder(); while (true) { val b = ins.read(); if (b < 0 || b == '\n'.code) break; sb.append(b.toChar()) }; return sb.toString().trimEnd('\r') }
        val status = line().split(' ').getOrNull(1)?.toIntOrNull() ?: 0
        var len = -1L
        while (true) { val l = line(); if (l.isEmpty()) break; if (l.lowercase().startsWith("content-length:")) len = l.substringAfter(':').trim().toLongOrNull() ?: -1 }
        return Resp(status, len, ins, s)
    }

    /** Hamari jaani hui files ka sha256 (naam se): sender jhootha ho to bhi galat model nahi aata. */
    private fun known(): Map<String, String> =
        (listOf(WhisperModels.small("")) + ClipModels.specs("")).associate { it.name to it.sha256 }

    suspend fun receive(address: String, code: String, onProgress: (Long, Long, String) -> Unit): ReceiveResult = withContext(Dispatchers.IO) {
        val host = address.substringBeforeLast(':', "")
        val port = address.substringAfterLast(':', "").toIntOrNull()
        if (host.isBlank() || port == null) return@withContext ReceiveResult.Failed(tr("Type the address like 192.168.1.5:40123", "पता ऐसे लिखो: 192.168.1.5:40123", "Address ऐसे लिखो: 192.168.1.5:40123"))
        val list = try {
            val r = get(host, port, "/manifest", code)
            r.sock.use {
                if (r.status == 403) return@withContext ReceiveResult.Failed(tr("Wrong code.", "कोड ग़लत है।", "Code ग़लत है।"))
                if (r.status != 200) return@withContext ReceiveResult.Failed(tr("The other phone did not accept (${r.status}).", "दूसरे फ़ोन ने नहीं माना (${r.status})।", "दूसरे phone ने नहीं माना (${r.status})।"))
                val txt = r.body.readNBytes(r.length.toInt()).toString(Charsets.UTF_8)
                val o = Json.parseToJsonElement(txt).jsonObject
                if (o["app"]?.jsonPrimitive?.contentOrNull != "jugnuclip") return@withContext ReceiveResult.Failed(tr("That is not a JugnuClip phone.", "यह JugnuClip वाला फ़ोन नहीं है।", "यह JugnuClip वाला phone नहीं है।"))
                o["files"]!!.jsonArray.map { val f = it.jsonObject; ShareFile(f["p"]!!.jsonPrimitive.content, f["size"]!!.jsonPrimitive.long, f["sha"]!!.jsonPrimitive.content, true) }
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { return@withContext ReceiveResult.Failed(tr("Could not reach the other phone. Same Wi-Fi? Is its Send screen open?", "दूसरे फ़ोन तक नहीं पहुँचा। एक ही Wi-Fi? उसकी Send स्क्रीन खुली है?", "दूसरे phone तक नहीं पहुँचा। एक ही Wi-Fi? उसकी Send screen खुली है?")) }

        val root = paths.models.canonicalFile
        val pinned = known()
        // naam/raasta/hash ki jaanch: bahar nikalna nahi, hamari files ka hash wahi jo hamare paas pakka hai
        for (f in list) {
            val dest = File(root, f.rel).canonicalFile
            if (!dest.path.startsWith(root.path + File.separator) || f.rel.endsWith(".ok") || f.rel.endsWith(".part"))
                return@withContext ReceiveResult.Failed(tr("The other phone sent a bad file list.", "दूसरे फ़ोन ने ग़लत फ़ाइल सूची भेजी।", "दूसरे phone ने ग़लत file list भेजी।"))
            pinned[dest.name]?.let { if (it != f.sha) return@withContext ReceiveResult.Failed(tr("A file does not match the expected one (${dest.name}).", "एक फ़ाइल अपेक्षित से मेल नहीं खाती (${dest.name})।", "एक file अपेक्षित से match नहीं करती (${dest.name})।")) }
        }
        val need = list.filter { f -> File(root, f.rel).let { !(it.isFile && it.length() == f.size && File(it.path + ".ok").isFile) } }
        val total = need.sumOf { it.size }
        if (root.usableSpace < total + 50_000_000) return@withContext ReceiveResult.Failed(tr("Not enough space on this phone: ${total / 1_000_000} MB needed.", "इस फ़ोन में जगह कम है: ${total / 1_000_000} MB चाहिए।", "इस phone में जगह कम है: ${total / 1_000_000} MB चाहिए।"))
        var done = 0L
        try {
            for (f in need) {
                val dest = File(root, f.rel); dest.parentFile?.mkdirs()
                val part = File(dest.path + ".part"); part.delete()
                val r = get(host, port, "/file?p=" + URLEncoder.encode(f.rel, "UTF-8"), code)
                r.sock.use {
                    if (r.status != 200 || r.length != f.size) return@withContext ReceiveResult.Failed(tr("The other phone could not send ${f.rel}.", "दूसरा फ़ोन ${f.rel} नहीं भेज पाया।", "दूसरा phone ${f.rel} नहीं भेज पाया।"))
                    part.outputStream().use { out ->
                        val buf = ByteArray(128 * 1024); var left = f.size
                        while (left > 0) {
                            val n = r.body.read(buf, 0, minOf(buf.size.toLong(), left).toInt()); if (n < 0) break
                            out.write(buf, 0, n); left -= n; done += n; onProgress(done, total, f.rel.substringAfterLast('/'))
                        }
                    }
                }
                if (part.length() != f.size || sha256(part) != f.sha) { part.delete(); return@withContext ReceiveResult.Failed(tr("A file got damaged on the way (${f.rel}). Try again.", "एक फ़ाइल रास्ते में बिगड़ गई (${f.rel})। फिर कोशिश करो।", "एक file रास्ते में बिगड़ गई (${f.rel})। फिर कोशिश करो।")) }
                dest.delete(); part.renameTo(dest); File(dest.path + ".ok").writeText("ok")
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { return@withContext ReceiveResult.Failed(tr("The connection broke. Try again.", "कनेक्शन टूट गया। फिर कोशिश करो।", "Connection टूट गया। फिर कोशिश करो।")) }
        ReceiveResult.Done(list.size)
    }
}

internal fun wifiAddress(): String? = runCatching {
    NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback }
        .flatMap { it.inetAddresses.toList() }.filterIsInstance<Inet4Address>().firstOrNull { it.isSiteLocalAddress }?.hostAddress
}.getOrNull()

internal fun newCode(): String = "%06d".format(SecureRandom().nextInt(1_000_000))
