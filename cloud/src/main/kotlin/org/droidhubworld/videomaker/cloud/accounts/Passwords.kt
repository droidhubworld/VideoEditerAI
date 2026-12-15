package org.droidhubworld.videomaker.cloud.accounts

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Password kabhi seedha nahi rakhte: PBKDF2-HMAC-SHA256 + har user ka alag random salt. */
object Passwords {
    const val ITERATIONS = 210_000
    private val rnd = SecureRandom()
    private val b64 = Base64.getEncoder()
    private val dec = Base64.getDecoder()

    fun newSalt(): String = b64.encodeToString(ByteArray(16).also { rnd.nextBytes(it) })

    fun hash(password: String, salt: String, iterations: Int = ITERATIONS): String {
        val spec = PBEKeySpec(password.toCharArray(), dec.decode(salt), iterations, 256)
        return b64.encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded)
    }

    fun verify(password: String, salt: String, expected: String, iterations: Int): Boolean =
        MessageDigest.isEqual(hash(password, salt, iterations).toByteArray(), expected.toByteArray())
}
