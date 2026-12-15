package org.droidhubworld.videomaker.cloudclient

import org.droidhubworld.videomaker.config.LocalEnv

import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * Cloud ke hastakshar ki jaanch. Bharose ki saarvajanik kunji ऐप ke saath aati hai (resources/trusted_pubkey.txt).
 * Dev me VIDEOMAKER_TRUSTED_PUBKEY se badli ja sakti hai.
 */
object Verifier {
    /** Sirf tests ke liye. */
    @Volatile internal var override: String? = null

    private fun key(): PublicKey? {
        val b64 = override ?: LocalEnv.get("VIDEOMAKER_TRUSTED_PUBKEY")
            ?: Verifier::class.java.getResourceAsStream("/trusted_pubkey.txt")?.readBytes()?.toString(Charsets.UTF_8)
        if (b64.isNullOrBlank()) return null
        return KeyFactory.getInstance("Ed25519").generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(b64.trim())))
    }

    fun verify(bytes: ByteArray, signatureB64: String?, what: String) {
        val pub = key() ?: throw CloudException("ऐप me bharose ki kunji nahi hai")
        if (signatureB64.isNullOrBlank()) throw CloudException("$what par hastakshar nahi hai: server par bharosa nahi kiya")
        val ok = runCatching {
            Signature.getInstance("Ed25519").apply { initVerify(pub); update(bytes) }.verify(Base64.getDecoder().decode(signatureB64))
        }.getOrDefault(false)
        if (!ok) throw CloudException("$what ka hastakshar galat hai: ho sakta hai koi beech me badal raha hai")
    }
}
