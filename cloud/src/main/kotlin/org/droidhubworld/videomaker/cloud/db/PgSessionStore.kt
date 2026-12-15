package org.droidhubworld.videomaker.cloud.db

import org.droidhubworld.videomaker.cloud.accounts.SessionStore
import org.droidhubworld.videomaker.cloud.keys.KeyMaterial
import java.security.SecureRandom
import java.util.Base64
import javax.sql.DataSource

/** Session database me: server dobara chale to bhi login bana rehta hai, aur kai server ek saath chal sakte hain. */
class PgSessionStore(private val ds: DataSource, private val ttlMs: Long = 7L * 24 * 3600 * 1000) : SessionStore {
    private val rnd = SecureRandom()
    private fun token() = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also { rnd.nextBytes(it) })

    override fun create(userId: String, now: Long): Pair<String, SessionStore.Session> {
        val t = token(); val s = SessionStore.Session(userId, token(), now + ttlMs)
        ds.connection.use { c ->
            c.prepareStatement("DELETE FROM sessions WHERE expires < ?").use { it.setLong(1, now); it.executeUpdate() } // purane saaf
            c.prepareStatement("INSERT INTO sessions (token_hash, user_id, csrf, expires) VALUES (?,?,?,?)").use {
                it.setString(1, KeyMaterial.hash(t)); it.setString(2, userId); it.setString(3, s.csrf); it.setLong(4, s.expires); it.executeUpdate()
            }
        }
        return t to s
    }

    override fun get(token: String?, now: Long): SessionStore.Session? {
        if (token.isNullOrBlank()) return null
        return ds.connection.use { c -> c.prepareStatement("SELECT user_id, csrf, expires FROM sessions WHERE token_hash = ? AND expires >= ?").use {
            it.setString(1, KeyMaterial.hash(token)); it.setLong(2, now)
            it.executeQuery().use { r -> if (r.next()) SessionStore.Session(r.getString(1), r.getString(2), r.getLong(3)) else null }
        } }
    }

    override fun destroyAll(userId: String) {
        ds.connection.use { c -> c.prepareStatement("DELETE FROM sessions WHERE user_id = ?").use { it.setString(1, userId); it.executeUpdate() } }
    }

    override fun destroy(token: String?) {
        if (token.isNullOrBlank()) return
        ds.connection.use { c -> c.prepareStatement("DELETE FROM sessions WHERE token_hash = ?").use { it.setString(1, KeyMaterial.hash(token)); it.executeUpdate() } }
    }
}
