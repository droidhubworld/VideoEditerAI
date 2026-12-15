package org.droidhubworld.videomaker.cloud.signing

import java.security.KeyFactory
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64

/**
 * Manifest aur keywords par Ed25519 hastakshar. Nijee kunji (base64 PKCS8) CLOUD_SIGNING_KEY me.
 * ऐप ke paas sirf saarvajanik kunji hoti hai, isliye server me sendh lage bina koi nakli Tools nahi de sakta.
 */
class Signer(private val key: PrivateKey) {
    fun sign(bytes: ByteArray): String =
        Base64.getEncoder().encodeToString(Signature.getInstance("Ed25519").apply { initSign(key); update(bytes) }.sign())

    companion object {
        fun fromBase64(b64: String?): Signer? {
            if (b64.isNullOrBlank()) return null
            return Signer(KeyFactory.getInstance("Ed25519").generatePrivate(PKCS8EncodedKeySpec(Base64.getDecoder().decode(b64.trim()))))
        }
    }
}
