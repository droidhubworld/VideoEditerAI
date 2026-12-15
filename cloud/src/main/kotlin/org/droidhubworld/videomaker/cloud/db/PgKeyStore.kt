package org.droidhubworld.videomaker.cloud.db

import org.droidhubworld.videomaker.cloud.keys.KeyMaterial
import org.droidhubworld.videomaker.cloud.keys.KeyStore
import java.sql.ResultSet
import java.util.UUID
import javax.sql.DataSource

class PgKeyStore(private val ds: DataSource) : KeyStore {
    private fun row(r: ResultSet) = KeyStore.Entry(r.getString("id"), r.getString("label"), r.getString("hash"),
        r.getLong("created_at"), r.getBoolean("revoked"), r.getString("user_id"))

    override fun any(): Boolean = ds.connection.use { c -> c.createStatement().use { st ->
        st.executeQuery("SELECT EXISTS (SELECT 1 FROM api_keys)").use { r -> r.next(); r.getBoolean(1) }
    } }

    override fun lookup(key: String?): KeyStore.Entry? {
        if (key.isNullOrBlank()) return null
        return ds.connection.use { c -> c.prepareStatement("SELECT * FROM api_keys WHERE hash = ?").use {
            it.setString(1, KeyMaterial.hash(key)); it.executeQuery().use { r -> if (r.next()) row(r) else null }
        } }
    }

    override fun create(label: String, userId: String?, now: Long): Pair<String, String> {
        val key = KeyMaterial.newKey(); val id = UUID.randomUUID().toString().take(8)
        ds.connection.use { c -> c.prepareStatement("INSERT INTO api_keys (id, label, hash, created_at, revoked, user_id) VALUES (?,?,?,?,false,?)").use {
            it.setString(1, id); it.setString(2, label.take(80)); it.setString(3, KeyMaterial.hash(key)); it.setLong(4, now); it.setString(5, userId)
            it.executeUpdate()
        } }
        return id to key
    }

    override fun addDevice(userId: String, label: String, max: Int, now: Long): Pair<String, String> {
        val r = create(label, userId, now)
        // Chalu chaabiyan max se zyada: sabse purani hatao
        ds.connection.use { c -> c.prepareStatement(
            "DELETE FROM api_keys WHERE user_id = ? AND NOT revoked AND id NOT IN (SELECT id FROM api_keys WHERE user_id = ? AND NOT revoked ORDER BY created_at DESC, id DESC LIMIT ?)").use {
            it.setString(1, userId); it.setString(2, userId); it.setInt(3, max.coerceAtLeast(1)); it.executeUpdate()
        } }
        return r
    }

    override fun delete(id: String): Boolean = ds.connection.use { c -> c.prepareStatement("DELETE FROM api_keys WHERE id = ?").use { it.setString(1, id); it.executeUpdate() > 0 } }

    override fun deleteActiveForUser(userId: String): Int = ds.connection.use { c ->
        c.prepareStatement("DELETE FROM api_keys WHERE user_id = ? AND NOT revoked").use { it.setString(1, userId); it.executeUpdate() }
    }

    override fun deleteRevokedForUser(userId: String): Int = ds.connection.use { c ->
        c.prepareStatement("DELETE FROM api_keys WHERE user_id = ? AND revoked").use { it.setString(1, userId); it.executeUpdate() }
    }

    override fun revoke(id: String): Boolean = ds.connection.use { c -> c.prepareStatement("UPDATE api_keys SET revoked = true WHERE id = ?").use {
        it.setString(1, id); it.executeUpdate() > 0
    } }

    override fun listForUser(userId: String): List<KeyStore.Entry> = ds.connection.use { c -> c.prepareStatement("SELECT * FROM api_keys WHERE user_id = ? ORDER BY created_at, id").use {
        it.setString(1, userId); it.executeQuery().use { r -> buildList { while (r.next()) add(row(r)) } }
    } }

    override fun list(): List<KeyStore.Entry> = ds.connection.use { c -> c.createStatement().use { st ->
        st.executeQuery("SELECT * FROM api_keys ORDER BY created_at").use { r -> buildList { while (r.next()) add(row(r)) } }
    } }
}
