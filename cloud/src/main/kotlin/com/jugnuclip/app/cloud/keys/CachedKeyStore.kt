package com.jugnuclip.app.cloud.keys

import java.util.concurrent.ConcurrentHashMap

/** Har request par database na khule: kunji ka jawab thodi der yaad rakhta hai. Radd karte hi apne server par turant saaf. */
class CachedKeyStore(private val inner: KeyStore, private val ttlMs: Long = 20_000) : KeyStore by inner {
    private data class Hit(val entry: KeyStore.Entry?, val until: Long)
    private val cache = ConcurrentHashMap<String, Hit>()
    private var anyUntil = 0L; private var anyVal = false

    override fun lookup(key: String?): KeyStore.Entry? {
        if (key.isNullOrBlank()) return null
        val now = System.currentTimeMillis(); val h = KeyMaterial.hash(key)
        cache[h]?.let { if (it.until > now) return it.entry }
        if (cache.size > 5000) cache.clear()
        return inner.lookup(key).also { cache[h] = Hit(it, now + ttlMs) }
    }

    override fun isValid(key: String?) = lookup(key)?.revoked == false

    override fun any(): Boolean {
        val now = System.currentTimeMillis()
        if (anyVal) return true // "kunji bani hai" is process me badal kar kabhi "nahi" nahi hota (sab chaabi hat jayein to bhi server khulta nahi)
        return inner.any().also { anyVal = it; anyUntil = now + ttlMs }
    }

    override fun revoke(id: String): Boolean = inner.revoke(id).also { cache.clear() }
    override fun deleteRevokedForUser(userId: String) = inner.deleteRevokedForUser(userId).also { cache.clear() }
    override fun delete(id: String): Boolean = inner.delete(id).also { cache.clear() }
    override fun deleteActiveForUser(userId: String) = inner.deleteActiveForUser(userId).also { cache.clear() }
    override fun deleteAllForUser(userId: String) = inner.deleteAllForUser(userId).also { cache.clear() }
    override fun addDevice(userId: String, label: String, max: Int, now: Long) = inner.addDevice(userId, label, max, now).also { cache.clear(); anyVal = true }
    override fun create(label: String, userId: String?, now: Long) = inner.create(label, userId, now).also { cache.clear(); anyVal = true }
}
