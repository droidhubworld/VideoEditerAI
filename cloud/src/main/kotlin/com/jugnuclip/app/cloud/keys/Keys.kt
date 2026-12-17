package com.jugnuclip.app.cloud.keys

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * API chaabiyan. Do roop: FileKeyStore (dev) aur PgKeyStore (asli). Asli chaabi sirf banate waqt ek baar milti hai;
 * store me sirf sha256. Har user ke har device ki apni alag chaabi hoti hai (`label` = device ka naam).
 * Admin ne jis chaabi ko radd (revoked) kiya wo pankti rehti hai: usi se pata chalta hai ki user band hai.
 * User ne khud hataya to pankti mit jati hai.
 */
interface KeyStore {
    data class Entry(val id: String, val label: String, val hash: String, val createdAt: Long, val revoked: Boolean, val userId: String? = null)

    /** Koi bhi chaabi bani hai? (tab server band ho jata hai: bina chaabi ke kuch nahi milta.) */
    fun any(): Boolean
    fun isValid(key: String?): Boolean = lookup(key)?.revoked == false
    /** Kunji se uski entry (radd ho chuki bhi). */
    fun lookup(key: String?): Entry?
    /** (id, asli chaabi) */
    fun create(label: String, userId: String? = null, now: Long = System.currentTimeMillis()): Pair<String, String>
    /** User ke naye device ki chaabi. Chalu chaabiyan `max` se zyada ho jayein to sabse purani hat jati hain. */
    fun addDevice(userId: String, label: String, max: Int, now: Long = System.currentTimeMillis()): Pair<String, String>
    fun revoke(id: String): Boolean
    /** Pankti hamesha ke liye hatao (user ka apna device hatana / logout). */
    fun delete(id: String): Boolean
    /** User ki sabhi *chalu* chaabiyan hatao (radd hui rehti hain, taaki band user khulta nahi). */
    fun deleteActiveForUser(userId: String): Int
    /** Admin ki radd ki hui pankti hatao: user dobara khul jata hai (admin ka unblock). */
    fun deleteRevokedForUser(userId: String): Int
    /** Khata mitne par: user ki har pankti (radd hui bhi). */
    fun deleteAllForUser(userId: String): Int = deleteActiveForUser(userId) + deleteRevokedForUser(userId)
    /** User ki sabhi chaabiyan (radd hui bhi), purani pehle. */
    fun listForUser(userId: String): List<Entry>
    fun list(): List<Entry>
}

object KeyMaterial {
    private val rnd = SecureRandom()
    fun hash(key: String) = MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
    fun newKey(): String = "vm_" + Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also { rnd.nextBytes(it) })
}
