package app.badcat.client.runtime

import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LegadoSignHexTest {
    @Test
    fun signsUtf8DataWithPkcs8AndX509RsaKeys() {
        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val publicKey = Base64.getEncoder().encodeToString(pair.public.encoded)
        val privateKey = Base64.getEncoder().encodeToString(pair.private.encoded)
        val data = "Legado WebView sign test"

        val signatureHex = LegadoSignHex.signHex("SHA256withRSA", publicKey, privateKey, data)
        val signatureBytes = signatureHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val verifier = Signature.getInstance("SHA256withRSA")
        verifier.initVerify(pair.public)
        verifier.update(data.toByteArray(Charsets.UTF_8))

        assertTrue(signatureHex.matches(Regex("[0-9a-f]+")))
        assertTrue(verifier.verify(signatureBytes))
    }

    @Test
    fun acceptsPemWrappedDerKeys() {
        val pair = KeyPairGenerator.getInstance("RSA").generateKeyPair()
        fun pem(label: String, bytes: ByteArray) =
            "-----BEGIN $label-----\n" + Base64.getMimeEncoder(64, "\n".toByteArray()).encodeToString(bytes) +
                "\n-----END $label-----"

        val signature = LegadoSignHex.signHex(
            "SHA256withRSA",
            pem("PUBLIC KEY", pair.public.encoded),
            pem("PRIVATE KEY", pair.private.encoded),
            "pem",
        )
        assertTrue(signature.isNotEmpty())
    }

    @Test
    fun rejectsUnsupportedAlgorithmsAndMalformedKeys() {
        assertFailsWith<IllegalArgumentException> {
            LegadoSignHex.signHex("MD5withRSA", "a", "b", "data")
        }
        assertFailsWith<IllegalArgumentException> {
            LegadoSignHex.signHex("SHA256withRSA", "not-base64", "not-base64", "data")
        }
    }
}
