package com.droidhubworld.reelbox

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.ParcelFileDescriptor
import com.droidhubworld.reelbox.post.FoundPost
import com.droidhubworld.reelbox.post.PhoneWeb

/** Ek download, system ki soochi se. */
data class Saved(val id: Long, val name: String, val state: State, val percent: Int?, val reason: Int, val bytes: Long, val type: String, val note: Note?) {
    enum class State { WAITING, NO_NET, RUNNING, DONE, FAILED }
    val photo get() = note?.photo ?: type.startsWith("image/")
    val title get() = note?.owner?.takeIf { it.isNotEmpty() }?.let { if (' ' in it) it else "@$it" } ?: name
}

/**
 * File utarna Android ke apne DownloadManager ka kaam: app band ho tab bhi chalta hai, net tootne par wahi se judta hai,
 * notification khud dikhata hai aur Download folder ke liye (Android 10+) ijazat nahi maangta. Soochi bhi wahi rakhta hai.
 */
class Saver(context: Context) {
    private val manager = context.getSystemService(DownloadManager::class.java)
    private val notes = Notes(context)

    /** Post ke chune hue item. Lautata: kitne naye shuru hue (0 = sab pehle se the). Download service band ho to IllegalArgumentException. */
    fun save(post: FoundPost, chosen: Collection<Int> = post.items.indices.toList()): Int {
        val here = list().filter { it.state != Saved.State.FAILED && (it.state != Saved.State.DONE || uri(it.id) != null) }
            .mapNotNull { s -> s.note?.let { it.code to it.part } }.toSet()
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        // naam me sirf surakshit akshar
        val owner = post.owner.filter { it.isLetterOrDigit() || it in "._" }.trim('.').take(40)
        var started = 0
        for (i in chosen) {
            val item = post.items[i]
            if (post.code to i in here) continue
            val url = Uri.parse(item.url)
            val end = url.path.orEmpty().substringAfterLast('.', "").lowercase()
            val (ending, type) = if (!item.photo) "mp4" to "video/mp4" else when (end) { "webp", "heic", "png" -> end to "image/$end"; else -> "jpg" to "image/jpeg" }
            val name = listOf("ReelBox", owner, post.code.take(20), stamp, if (post.items.size > 1) "${i + 1}" else "").filter { it.isNotEmpty() }.joinToString("_") + ".$ending"
            val id = manager.enqueue(DownloadManager.Request(url)
                .addRequestHeader("User-Agent", PhoneWeb.BROWSER)
                .setMimeType(type)
                .setTitle(name)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name))
            notes.put(id, Note(post.code, i, post.owner, post.caption, item.photo))
            started++
        }
        return started
    }

    /** Nayi pehle. */
    fun list(): List<Saved> {
        val known = notes.all()
        return manager.query(DownloadManager.Query())?.use { c ->
            fun col(name: String) = c.getColumnIndexOrThrow(name)
            val id = col(DownloadManager.COLUMN_ID); val title = col(DownloadManager.COLUMN_TITLE); val status = col(DownloadManager.COLUMN_STATUS)
            val done = col(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR); val total = col(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val reason = col(DownloadManager.COLUMN_REASON); val type = col(DownloadManager.COLUMN_MEDIA_TYPE)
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
                    add(Saved(c.getLong(id), c.getString(title).orEmpty(), state, if (size > 0) (c.getLong(done) * 100 / size).toInt().coerceIn(0, 100) else null,
                        c.getInt(reason), size.coerceAtLeast(0), c.getString(type).orEmpty(), known[c.getLong(id)]))
                }
            }.sortedByDescending { it.id }
        }.orEmpty()
    }

    /** Chalta kaam rukta hai; poori file phone se hatti hai. */
    fun remove(ids: Collection<Long>) {
        if (ids.isEmpty()) return
        manager.remove(*ids.toLongArray()); notes.drop(ids)
    }

    /** Utri hui file; user ne khud hata di ho to null. */
    fun file(id: Long): ParcelFileDescriptor? = runCatching { manager.openDownloadedFile(id) }.getOrNull()

    /** File ka pata doosre app ke liye; file na ho to null. */
    fun uri(id: Long): Uri? = file(id)?.use { manager.getUriForDownloadedFile(id) }
}
