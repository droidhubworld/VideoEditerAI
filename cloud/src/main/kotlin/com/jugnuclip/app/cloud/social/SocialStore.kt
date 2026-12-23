package com.jugnuclip.app.cloud.social

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.sql.DataSource

/** Kis user ne kaun sa khata joda. `secret` hamesha band (encrypted) rakha jata hai: `Sealed` se. */
interface SocialStore {
    fun get(owner: String, provider: String): String?
    fun put(owner: String, provider: String, secret: String)
    fun delete(owner: String, provider: String)
    fun deleteOwner(owner: String)
}

class MemorySocialStore : SocialStore {
    private val all = ConcurrentHashMap<Pair<String, String>, String>()
    override fun get(owner: String, provider: String) = all[owner to provider]
    override fun put(owner: String, provider: String, secret: String) { all[owner to provider] = secret }
    override fun delete(owner: String, provider: String) { all.remove(owner to provider) }
    override fun deleteOwner(owner: String) { all.keys.removeIf { it.first == owner } }
}

class PgSocialStore(private val ds: DataSource) : SocialStore {
    private fun run(sql: String, vararg v: String) = ds.connection.use { c -> c.prepareStatement(sql).use { p -> v.forEachIndexed { i, s -> p.setString(i + 1, s) }; p.executeUpdate() } }
    override fun get(owner: String, provider: String): String? = ds.connection.use { c ->
        c.prepareStatement("SELECT secret FROM social_links WHERE owner = ? AND provider = ?").use { p ->
            p.setString(1, owner); p.setString(2, provider); p.executeQuery().use { r -> if (r.next()) r.getString(1) else null } } }
    override fun put(owner: String, provider: String, secret: String) {
        run("INSERT INTO social_links (owner, provider, secret) VALUES (?,?,?) ON CONFLICT (owner, provider) DO UPDATE SET secret = excluded.secret", owner, provider, secret)
    }
    override fun delete(owner: String, provider: String) { run("DELETE FROM social_links WHERE owner = ? AND provider = ?", owner, provider) }
    override fun deleteOwner(owner: String) { run("DELETE FROM social_links WHERE owner = ?", owner) }
}

/** AES-256-GCM, kunji CLOUD_SOCIAL_KEY se. `owner` saath me bandha hai: ek user ki pankti doosre ke naam par nahi khulti. */
class Sealed(password: String) {
    private val key = SecretKeySpec(MessageDigest.getInstance("SHA-256").digest(password.toByteArray()), "AES")
    private val random = SecureRandom()

    fun close(text: String, owner: String): String {
        val iv = ByteArray(12).also(random::nextBytes)
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv)); updateAAD(owner.toByteArray()) }
        return Base64.getEncoder().encodeToString(iv + c.doFinal(text.toByteArray()))
    }

    /** Kunji badal gayi ho to null (user dobara jodega). */
    fun open(sealed: String, owner: String): String? = runCatching {
        val b = Base64.getDecoder().decode(sealed)
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, b, 0, 12)); updateAAD(owner.toByteArray()) }
        String(c.doFinal(b, 12, b.size - 12))
    }.getOrNull()
}
