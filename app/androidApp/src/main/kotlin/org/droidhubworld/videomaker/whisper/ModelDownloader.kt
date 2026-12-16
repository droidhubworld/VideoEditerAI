package org.droidhubworld.videomaker.whisper

import org.droidhubworld.videomaker.i18n.tr
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.CancellationException

class DownloadException(message: String) : IOException(message)

/**
 * Bada model utarna: adhura ho to wahin se aage (Range), poora hone par sha256 milao, galat ho to agle source se.
 * Chaabi (`keyFor`) sirf hamare apne server ko jaati hai, kisi dusre source (jaise Hugging Face) ko kabhi nahi.
 */
class ModelDownloader(private val keyFor: (url: String) -> String? = { null }) {
    fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i -> val b = ByteArray(256 * 1024); while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** Safal hone par `dest` banti hai. `onProgress(done, total)`. Roka gaya to CancellationException (adhuri `.part` rehti hai). */
    fun download(spec: ModelSpec, dest: File, isStopped: () -> Boolean, onProgress: (Long, Long) -> Unit) {
        dest.parentFile?.mkdirs()
        val free = dest.parentFile?.usableSpace ?: Long.MAX_VALUE
        val part = File(dest.path + ".part")
        if (free + part.length() < spec.sizeBytes + 50_000_000) throw DownloadException(tr("not enough space on the phone: ${spec.sizeBytes / 1_000_000} MB needed", "फ़ोन में जगह कम है: ${spec.sizeBytes / 1_000_000} MB चाहिए", "phone में space कम है: ${spec.sizeBytes / 1_000_000} MB चाहिए"))
        var last: Exception? = null
        for (url in spec.urls) {
            try { fetch(url, part, spec, isStopped, onProgress) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { last = e; continue }
            if (part.length() == spec.sizeBytes && sha256(part) == spec.sha256) {
                if (!part.renameTo(dest)) { dest.delete(); part.renameTo(dest) }
                WhisperModels.markReady(dest); return
            }
            part.delete(); last = DownloadException(tr("file checksum did not match ($url)", "फ़ाइल की जाँच मेल नहीं खाई ($url)", "file का checksum match नहीं हुआ ($url)"))     // kharab: agle source se naye sire se
        }
        throw DownloadException(last?.message ?: tr("download failed", "डाउनलोड नहीं हो पाया", "download नहीं हो पाया"))
    }

    private fun fetch(url: String, part: File, spec: ModelSpec, isStopped: () -> Boolean, onProgress: (Long, Long) -> Unit) {
        if (part.length() > spec.sizeBytes) part.delete()
        var have = part.length()
        if (have == spec.sizeBytes) return                      // pehle poora utar chuka, bas jaanch baaki
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 20_000; c.readTimeout = 30_000; c.instanceFollowRedirects = true
            keyFor(url)?.let { c.setRequestProperty("X-Api-Key", it) }
            if (have > 0) c.setRequestProperty("Range", "bytes=$have-")
            val code = c.responseCode
            if (code == 200 && have > 0) { have = 0; part.delete() }          // server ne Range nahi mana: shuru se
            else if (code != 200 && code != 206) throw DownloadException("server ne $code diya")
            java.io.FileOutputStream(part, have > 0).use { out ->
                c.inputStream.use { ins ->
                    val buf = ByteArray(128 * 1024); var done = have
                    while (true) {
                        if (isStopped()) throw CancellationException(tr("stopped", "रोका गया", "Stop किया गया"))
                        val n = ins.read(buf); if (n < 0) break
                        out.write(buf, 0, n); done += n; onProgress(done, spec.sizeBytes)
                    }
                }
            }
        } finally { c.disconnect() }
    }
}
