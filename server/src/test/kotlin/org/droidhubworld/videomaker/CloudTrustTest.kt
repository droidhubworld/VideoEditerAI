package org.droidhubworld.videomaker

import org.droidhubworld.videomaker.cloudclient.CloudClient
import org.droidhubworld.videomaker.cloudclient.CloudException
import org.droidhubworld.videomaker.cloudclient.Verifier
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import kotlin.test.*

class CloudTrustTest {
    private val kp = KeyPairGenerator.getInstance("Ed25519").generateKeyPair()
    private fun sign(b: ByteArray) = Base64.getEncoder().encodeToString(Signature.getInstance("Ed25519").run { initSign(kp.private); update(b); sign() })

    @Test fun verifierAcceptsOnlyValidSignatures() {
        Verifier.override = Base64.getEncoder().encodeToString(kp.public.encoded)
        try {
            val body = "{\"files\":[]}".toByteArray()
            Verifier.verify(body, sign(body), "manifest") // theek
            assertFailsWith<CloudException> { Verifier.verify("{\"files\":[1]}".toByteArray(), sign(body), "manifest") } // badla hua
            assertFailsWith<CloudException> { Verifier.verify(body, null, "manifest") }                            // hastakshar nahi
            assertFailsWith<CloudException> { Verifier.verify(body, "!!!", "manifest") }                           // kharab
            val other = KeyPairGenerator.getInstance("Ed25519").generateKeyPair()                                  // kisi aur ki kunji
            val forged = Base64.getEncoder().encodeToString(Signature.getInstance("Ed25519").run { initSign(other.private); update(body); sign() })
            assertFailsWith<CloudException> { Verifier.verify(body, forged, "manifest") }
        } finally { Verifier.override = null }
    }

    @Test fun onlyHttpsOrLocalhostAllowed() {
        CloudClient.requireSecure("https://cloud.example.com")
        CloudClient.requireSecure("http://localhost:8090")
        CloudClient.requireSecure("http://127.0.0.1:8090")
        assertFailsWith<CloudException> { CloudClient.requireSecure("http://cloud.example.com") }
        assertFailsWith<CloudException> { CloudClient.requireSecure("ftp://x.example") }
        assertFailsWith<CloudException> { CloudClient.requireSecure("javascript:alert(1)") }
    }

    @Test fun bundledPublicKeyIsValid() {
        val b64 = CloudTrustTest::class.java.getResourceAsStream("/trusted_pubkey.txt")!!.readBytes().toString(Charsets.UTF_8).trim()
        assertTrue(Base64.getDecoder().decode(b64).size in 40..60) // Ed25519 X.509 = 44 bytes
    }
}
