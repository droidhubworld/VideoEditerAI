package org.droidhubworld.videomaker.cloud.admin

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Platform ke maalik ka login. Alag khata: .env me CLOUD_ADMIN_EMAIL aur CLOUD_ADMIN_PASSWORD.
 * (Normal signup se koi admin nahi ban sakta: email ki pushti nahi hoti, isliye email-list se admin banana khatarnak hota.)
 * Session cookie bina database ke: `expiry.nonce.HMAC`; HMAC ki kunji CLOUD_SESSION_SECRET (na ho to har baar naya, restart par logout).
 */
class AdminAuth(private val email: String?, private val password: String?, secret: String?, private val ttlMs: Long = 8L * 3600 * 1000) {
    private val key = SecretKeySpec((secret?.takeIf { it.length >= 16 }?.toByteArray() ?: ByteArray(32).also { SecureRandom().nextBytes(it) }), "HmacSHA256")
    private val b64 = Base64.getUrlEncoder().withoutPadding()

    val enabled get() = !email.isNullOrBlank() && !password.isNullOrBlank() && password.length >= 12

    private fun mac(s: String) = b64.encodeToString(Mac.getInstance("HmacSHA256").run { init(key); doFinal(s.toByteArray()) })
    private fun eq(a: String, b: String) = MessageDigest.isEqual(a.toByteArray(), b.toByteArray())

    /** Constant-time: email aur password dono hamesha jaanche jaate hain. */
    fun credentialsOk(e: String, p: String): Boolean {
        if (!enabled) return false
        val a = eq(e.trim().lowercase(), email!!.trim().lowercase()); val b = eq(p, password!!)
        return a && b
    }

    fun issue(now: Long = System.currentTimeMillis()): String {
        val body = "${now + ttlMs}." + b64.encodeToString(ByteArray(16).also { SecureRandom().nextBytes(it) })
        return body + "." + mac(body)
    }

    fun valid(cookie: String?, now: Long = System.currentTimeMillis()): Boolean {
        val p = cookie?.split(".") ?: return false
        if (p.size != 3) return false
        val exp = p[0].toLongOrNull() ?: return false
        return exp >= now && eq(mac(p[0] + "." + p[1]), p[2])
    }

    /** Is session ka CSRF token (cookie se bandha, alag se rakhna nahi padta). */
    fun csrf(cookie: String) = mac("csrf:$cookie")
    fun csrfOk(cookie: String?, given: String?) = cookie != null && given != null && eq(csrf(cookie), given)
}

/** Admin token ki seedhi tulna samay se bandhi nahi (timing attack se bachne ke liye). */
fun tokenEquals(a: String?, b: String?) = a != null && b != null && MessageDigest.isEqual(a.toByteArray(), b.toByteArray())
