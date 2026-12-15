package org.droidhubworld.videomaker.cloud.keys

import kotlinx.serialization.json.*
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID

/**
 * Users ki API chaabiyan. Asli chaabi sirf banate waqt ek baar dikhti hai; file me uska sha256 rehta hai,
 * isliye file leak ho to bhi chaabiyan nahi milti. Chaabi radd (revoke) karte hi wo user band ho jata hai.
 */
class FileKeyStore(private val file: File) : KeyStore {

    private val lock = Any()
    private var entries: List<KeyStore.Entry> = load()

    private fun hash(key: String) = MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun load(): List<KeyStore.Entry> = runCatching {
        Json.parseToJsonElement(file.readText()).jsonArray.map {
            val o = it.jsonObject
            KeyStore.Entry(o["id"]!!.jsonPrimitive.content, o["label"]!!.jsonPrimitive.content, o["hash"]!!.jsonPrimitive.content,
                o["createdAt"]!!.jsonPrimitive.long, o["revoked"]?.jsonPrimitive?.boolean ?: false,
                o["userId"]?.jsonPrimitive?.contentOrNull)
        }
    }.getOrDefault(emptyList())

    private fun save() {
        file.parentFile?.mkdirs()
        file.writeText(JsonArray(entries.map {
            buildJsonObject { put("id", it.id); put("label", it.label); put("hash", it.hash); put("createdAt", it.createdAt); put("revoked", it.revoked); put("userId", it.userId) }
        }).toString())
    }

    /** Koi bhi chaabi bani hai? (tab server band ho jata hai: bina chaabi ke kuch nahi milta.) */
    override fun any(): Boolean = synchronized(lock) { entries.isNotEmpty() }

    override fun lookup(key: String?): KeyStore.Entry? {
        if (key.isNullOrBlank()) return null
        val h = hash(key)
        return synchronized(lock) { entries.firstOrNull { it.hash == h } }
    }

    /** (id, asli chaabi). Asli chaabi dobara kabhi nahi milti. */
    override fun create(label: String, userId: String?, now: Long): Pair<String, String> {
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val key = "vm_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        val id = UUID.randomUUID().toString().take(8)
        synchronized(lock) { entries = entries + KeyStore.Entry(id, label.take(80), hash(key), now, false, userId); save() }
        return id to key
    }

    override fun addDevice(userId: String, label: String, max: Int, now: Long): Pair<String, String> = synchronized(lock) {
        val r = create(label, userId, now)
        val active = entries.filter { it.userId == userId && !it.revoked }
        val drop = active.dropLast(max.coerceAtLeast(1)).map { it.id }.toSet()
        if (drop.isNotEmpty()) { entries = entries.filter { it.id !in drop }; save() }
        r
    }

    override fun delete(id: String): Boolean = synchronized(lock) {
        val n = entries.size; entries = entries.filter { it.id != id }; if (entries.size != n) save(); entries.size != n
    }

    override fun deleteActiveForUser(userId: String): Int = synchronized(lock) {
        val n = entries.size; entries = entries.filter { it.userId != userId || it.revoked }; save(); n - entries.size
    }

    override fun deleteRevokedForUser(userId: String): Int = synchronized(lock) {
        val n = entries.size; entries = entries.filter { it.userId != userId || !it.revoked }; save(); n - entries.size
    }

    override fun revoke(id: String): Boolean = synchronized(lock) {
        if (entries.none { it.id == id }) return false
        entries = entries.map { if (it.id == id) it.copy(revoked = true) else it }; save(); true
    }

    override fun listForUser(userId: String): List<KeyStore.Entry> = synchronized(lock) { entries.filter { it.userId == userId } }

    override fun list(): List<KeyStore.Entry> = synchronized(lock) { entries }
}
