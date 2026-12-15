package org.droidhubworld.videomaker.cloud.accounts

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap

/** Login ke baad ka session. Cookie me sirf random token jata hai; yahan uska sha256 rakha jata hai. */
class FileSessionStore(private val ttlMs: Long = 7L * 24 * 3600 * 1000) : SessionStore {

    private val map = ConcurrentHashMap<String, SessionStore.Session>()
    private val rnd = SecureRandom()
    private fun token(): String = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also { rnd.nextBytes(it) })
    private fun key(t: String) = MessageDigest.getInstance("SHA-256").digest(t.toByteArray()).joinToString("") { "%02x".format(it) }

    /** (cookie token, session) */
    override fun create(userId: String, now: Long): Pair<String, SessionStore.Session> {
        val t = token(); val s = SessionStore.Session(userId, token(), now + ttlMs)
        map[key(t)] = s; return t to s
    }

    override fun get(token: String?, now: Long): SessionStore.Session? {
        if (token.isNullOrBlank()) return null
        val s = map[key(token)] ?: return null
        if (s.expires < now) { map.remove(key(token)); return null }
        return s
    }

    override fun destroy(token: String?) { if (!token.isNullOrBlank()) map.remove(key(token)) }
    override fun destroyAll(userId: String) { map.entries.removeIf { it.value.userId == userId } }
}
