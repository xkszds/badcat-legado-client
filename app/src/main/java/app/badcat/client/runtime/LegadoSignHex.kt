package app.badcat.client.runtime

import java.security.KeyFactory
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * Bounded JCA implementation of Legado Sign.signHex for standard encoded keys.
 *
 * The pinned API accepts the signature algorithm and DER-encoded key material.
 * PEM and Base64-wrapped DER are accepted here because both preserve the same
 * PKCS#8/X.509 key structures. Unsupported providers/algorithms fail closed.
 */
internal object LegadoSignHex {
    private val supportedAlgorithms = setOf(
        "SHA1withRSA", "SHA224withRSA", "SHA256withRSA", "SHA384withRSA", "SHA512withRSA",
        "SHA1withECDSA", "SHA224withECDSA", "SHA256withECDSA", "SHA384withECDSA", "SHA512withECDSA",
        "SHA1withDSA", "SHA224withDSA", "SHA256withDSA", "SHA384withDSA", "SHA512withDSA",
        "Ed25519", "Ed448",
    )

    fun signHex(algorithm: String, publicKey: String, privateKey: String, data: String): String {
        require(algorithm in supportedAlgorithms) { "Unsupported signature algorithm" }
        require(publicKey.length <= MAX_KEY_TEXT_CHARS && privateKey.length <= MAX_KEY_TEXT_CHARS) {
            "Signing key exceeds the size limit"
        }
        require(data.length <= MAX_DATA_CHARS) { "Signing data exceeds the size limit" }

        val keyAlgorithm = when {
            algorithm.endsWith("withRSA") -> "RSA"
            algorithm.endsWith("withECDSA") -> "EC"
            algorithm.endsWith("withDSA") -> "DSA"
            algorithm == "Ed25519" -> "Ed25519"
            algorithm == "Ed448" -> "Ed448"
            else -> error("Unsupported signature algorithm")
        }
        val factory = KeyFactory.getInstance(keyAlgorithm)
        val privateBytes = decodeKey(privateKey)
        val publicBytes = decodeKey(publicKey)
        val signer = Signature.getInstance(algorithm)
        signer.initSign(factory.generatePrivate(PKCS8EncodedKeySpec(privateBytes)))
        signer.update(data.toByteArray(Charsets.UTF_8))
        // Parse the public key too, matching the upstream two-key configuration
        // contract and rejecting mismatched/invalid public key material early.
        factory.generatePublic(X509EncodedKeySpec(publicBytes))
        return signer.sign().joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
    }

    private fun decodeKey(value: String): ByteArray {
        val normalized = value.trim()
            .replace(Regex("-----BEGIN [^-]+-----"), "")
            .replace(Regex("-----END [^-]+-----"), "")
            .replace(Regex("\\s+"), "")
        require(normalized.isNotEmpty()) { "Signing key is empty" }
        return Base64.getDecoder().decode(normalized)
    }

    private const val MAX_KEY_TEXT_CHARS = 32 * 1024
    private const val MAX_DATA_CHARS = 1024 * 1024
}
