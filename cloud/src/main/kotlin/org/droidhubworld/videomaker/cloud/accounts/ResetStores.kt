package org.droidhubworld.videomaker.cloud.accounts

import org.droidhubworld.videomaker.cloud.keys.KeyMaterial
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap

internal fun newResetToken(): String = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also { SecureRandom().nextBytes(it) })

/** Sirf dev (data folder wale) roop ke liye: memory me; server dobara chale to purane token chale jate hain. */
class MemoryResetStore : ResetStore {
    private data class Item(val userId: String, val expires: Long)
    private val map = ConcurrentHashMap<String, Item>()

    override fun create(userId: String, now: Long, ttlMs: Long): String {
        map.entries.removeIf { it.value.userId == userId || it.value.expires < now }
        val t = newResetToken(); map[KeyMaterial.hash(t)] = Item(userId, now + ttlMs); return t
    }

    override fun consume(token: String?, now: Long): String? {
        if (token.isNullOrBlank()) return null
        val it = map.remove(KeyMaterial.hash(token)) ?: return null
        return it.userId.takeIf { _ -> it.expires >= now }
    }
}
