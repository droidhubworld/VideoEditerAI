package org.droidhubworld.videomaker.cloud.db

import org.droidhubworld.videomaker.cloud.accounts.ResetStore
import org.droidhubworld.videomaker.cloud.accounts.newResetToken
import org.droidhubworld.videomaker.cloud.keys.KeyMaterial
import javax.sql.DataSource

class PgResetStore(private val ds: DataSource) : ResetStore {
    override fun create(userId: String, now: Long, ttlMs: Long): String {
        val t = newResetToken()
        ds.connection.use { c ->
            c.prepareStatement("DELETE FROM password_resets WHERE user_id = ? OR expires < ?").use { it.setString(1, userId); it.setLong(2, now); it.executeUpdate() }
            c.prepareStatement("INSERT INTO password_resets (token_hash, user_id, expires) VALUES (?,?,?)").use {
                it.setString(1, KeyMaterial.hash(t)); it.setString(2, userId); it.setLong(3, now + ttlMs); it.executeUpdate()
            }
        }
        return t
    }

    /** DELETE ... RETURNING: do request ek saath aayein to bhi token ek hi ko milta hai. */
    override fun consume(token: String?, now: Long): String? {
        if (token.isNullOrBlank()) return null
        return ds.connection.use { c -> c.prepareStatement("DELETE FROM password_resets WHERE token_hash = ? RETURNING user_id, expires").use {
            it.setString(1, KeyMaterial.hash(token))
            it.executeQuery().use { r -> if (r.next() && r.getLong(2) >= now) r.getString(1) else null }
        } }
    }
}
