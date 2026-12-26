package com.droidhubworld.reelbox

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import com.droidhubworld.reelbox.post.FoundPost
import com.droidhubworld.reelbox.post.PhoneWeb

/** Ek download, system ki soochi se. */
data class Saved(val id: Long, val name: String, val state: State, val percent: Int?, val reason: Int) {
    enum class State { WAITING, NO_NET, RUNNING, DONE, FAILED }
}

/**
 * File utarna Android ke apne DownloadManager ka kaam: app band ho tab bhi chalta hai, net tootne par wahi se judta hai,
 * notification khud dikhata hai aur Download folder ke liye (Android 10+) ijazat nahi maangta. Soochi bhi wahi rakhta hai.
 */
class Saver(context: Context) {
    private val manager = context.getSystemService(DownloadManager::class.java)

    /** Download service band ho to IllegalArgumentException. */
    fun save(post: FoundPost) {
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        // naam me sirf surakshit akshar; samay se ek hi reel do baar bhi alag file banti hai
        val owner = post.owner.filter { it.isLetterOrDigit() || it in "._" }.trim('.').take(40)
        post.videos.forEachIndexed { i, url ->
            val name = listOf("ReelBox", owner, post.code.take(12), stamp, if (post.videos.size > 1) "${i + 1}" else "").filter { it.isNotEmpty() }.joinToString("_") + ".mp4"
            manager.enqueue(DownloadManager.Request(Uri.parse(url))
                .addRequestHeader("User-Agent", PhoneWeb.BROWSER)
                .setMimeType(MIME)
                .setTitle(name)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name))
        }
    }

    /** Nayi pehle. */
    fun list(): List<Saved> = manager.query(DownloadManager.Query())?.use { c ->
        fun col(name: String) = c.getColumnIndexOrThrow(name)
        val id = col(DownloadManager.COLUMN_ID); val title = col(DownloadManager.COLUMN_TITLE); val status = col(DownloadManager.COLUMN_STATUS)
        val done = col(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR); val total = col(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
        val reason = col(DownloadManager.COLUMN_REASON)
        buildList {
            while (c.moveToNext()) {
                val state = when (c.getInt(status)) {
                    DownloadManager.STATUS_SUCCESSFUL -> Saved.State.DONE
                    DownloadManager.STATUS_FAILED -> Saved.State.FAILED
                    DownloadManager.STATUS_RUNNING -> Saved.State.RUNNING
                    DownloadManager.STATUS_PAUSED -> if (c.getInt(reason) == DownloadManager.PAUSED_WAITING_FOR_NETWORK) Saved.State.NO_NET else Saved.State.WAITING
                    else -> Saved.State.WAITING
                }
                val size = c.getLong(total)
                add(Saved(c.getLong(id), c.getString(title).orEmpty(), state, if (size > 0) (c.getLong(done) * 100 / size).toInt().coerceIn(0, 100) else null, c.getInt(reason)))
            }
        }.sortedByDescending { it.id }
    }.orEmpty()

    /** Chalta kaam rukta hai; poori file phone se hatti hai. */
    fun remove(id: Long) { manager.remove(id) }

    /** Video ka pata doosre app ke liye; file user ne khud hata di ho to null. */
    fun uri(id: Long): Uri? = runCatching {
        manager.openDownloadedFile(id).close()
        manager.getUriForDownloadedFile(id)
    }.getOrNull()

    companion object { const val MIME = "video/mp4" }
}
