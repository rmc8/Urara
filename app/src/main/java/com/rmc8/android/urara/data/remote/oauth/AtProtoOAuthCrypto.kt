package com.rmc8.android.urara.data.remote.oauth

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.math.BigInteger
import java.net.URI
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Signature
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64
import java.util.UUID

@Serializable
data class OAuthEcKey(
    val privateKeyPkcs8Base64: String,
    val x: String,
    val y: String,
) {
    fun publicJwk(): JsonObject =
        buildJsonObject {
            put("kty", JsonPrimitive("EC"))
            put("crv", JsonPrimitive("P-256"))
            put("x", JsonPrimitive(x))
            put("y", JsonPrimitive(y))
        }
}

object AtProtoOAuthCrypto {
    private val secureRandom = SecureRandom()
    private val base64UrlEncoder = Base64.getUrlEncoder().withoutPadding()
    private val base64UrlDecoder = Base64.getUrlDecoder()
    private val compactJson = Json { encodeDefaults = true }

    fun generateCodeVerifier(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return base64UrlEncoder.encodeToString(bytes)
    }

    fun computeCodeChallengeS256(verifier: String): String {
        val digest =
            MessageDigest
                .getInstance("SHA-256")
                .digest(verifier.toByteArray(Charsets.US_ASCII))
        return base64UrlEncoder.encodeToString(digest)
    }

    fun generateState(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return base64UrlEncoder.encodeToString(bytes)
    }

    fun generateEcP256Key(): OAuthEcKey {
        val generator = KeyPairGenerator.getInstance("EC")
        generator.initialize(ECGenParameterSpec("secp256r1"), secureRandom)
        val keyPair = generator.generateKeyPair()
        val publicKey = keyPair.public as ECPublicKey
        val privateKey = keyPair.private as ECPrivateKey
        return OAuthEcKey(
            privateKeyPkcs8Base64 = base64UrlEncoder.encodeToString(privateKey.encoded),
            x = base64UrlEncoder.encodeToString(toFixed32Bytes(publicKey.w.affineX)),
            y = base64UrlEncoder.encodeToString(toFixed32Bytes(publicKey.w.affineY)),
        )
    }

    fun computeAccessTokenHash(accessToken: String): String {
        val digest =
            MessageDigest
                .getInstance("SHA-256")
                .digest(accessToken.toByteArray(Charsets.US_ASCII))
        return base64UrlEncoder.encodeToString(digest)
    }

    /**
     * Normalizes an HTTP URL for the DPoP `htu` claim (RFC 9449 §4.2):
     * strips query and fragment, and removes default ports (:80 / :443).
     */
    fun normalizeHtu(rawUrl: String): String {
        val uri = URI(rawUrl)
        val scheme = uri.scheme?.lowercase() ?: "https"
        val host = uri.host?.lowercase().orEmpty()
        val port =
            when {
                uri.port == -1 -> -1
                scheme == "https" && uri.port == 443 -> -1
                scheme == "http" && uri.port == 80 -> -1
                else -> uri.port
            }
        val path = uri.rawPath?.ifEmpty { "/" } ?: "/"
        val authority = if (port == -1) host else "$host:$port"
        return "$scheme://$authority$path"
    }

    fun createDPoPProof(
        key: OAuthEcKey,
        httpMethod: String,
        url: String,
        nonce: String? = null,
        accessToken: String? = null,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
    ): String {
        val header =
            buildJsonObject {
                put("typ", JsonPrimitive("dpop+jwt"))
                put("alg", JsonPrimitive("ES256"))
                put("jwk", key.publicJwk())
            }
        val payload =
            buildJsonObject {
                put("jti", JsonPrimitive(UUID.randomUUID().toString()))
                put("htm", JsonPrimitive(httpMethod.uppercase()))
                put("htu", JsonPrimitive(normalizeHtu(url)))
                put("iat", JsonPrimitive(nowEpochSeconds))
                if (!nonce.isNullOrBlank()) {
                    put("nonce", JsonPrimitive(nonce))
                }
                if (!accessToken.isNullOrBlank()) {
                    put("ath", JsonPrimitive(computeAccessTokenHash(accessToken)))
                }
            }
        val encodedHeader =
            base64UrlEncoder.encodeToString(
                compactJson.encodeToString(header).toByteArray(Charsets.UTF_8),
            )
        val encodedPayload =
            base64UrlEncoder.encodeToString(
                compactJson.encodeToString(payload).toByteArray(Charsets.UTF_8),
            )
        val signingInput = "$encodedHeader.$encodedPayload"
        val privateKey = decodePrivateKey(key.privateKeyPkcs8Base64)
        val signature =
            Signature
                .getInstance("SHA256withECDSA")
                .apply {
                    initSign(privateKey, secureRandom)
                    update(signingInput.toByteArray(Charsets.US_ASCII))
                }.sign()
        val joseSignature = derToJose64(signature)
        val encodedSig = base64UrlEncoder.encodeToString(joseSignature)
        return "$signingInput.$encodedSig"
    }

    private fun decodePrivateKey(pkcs8Base64: String): PrivateKey {
        val bytes = base64UrlDecoder.decode(pkcs8Base64)
        return KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(bytes))
    }

    private fun toFixed32Bytes(value: BigInteger): ByteArray {
        val raw = value.toByteArray()
        return when {
            raw.size == 32 -> raw
            raw.size > 32 -> raw.copyOfRange(raw.size - 32, raw.size)
            else -> ByteArray(32 - raw.size) + raw
        }
    }

    /**
     * Converts an ASN.1 DER-encoded ECDSA signature into the 64-byte (R || S) format required by JWS ES256.
     */
    internal fun derToJose64(der: ByteArray): ByteArray {
        if (der.size < 8 || der[0] != 0x30.toByte()) {
            throw IllegalArgumentException("Invalid DER ECDSA signature")
        }
        var offset = 2
        if ((der[1].toInt() and 0x80) != 0) {
            val lengthBytes = der[1].toInt() and 0x7F
            offset = 2 + lengthBytes
        }
        if (der[offset] != 0x02.toByte()) throw IllegalArgumentException("Invalid DER integer tag for R")
        val rLen = der[offset + 1].toInt() and 0xFF
        val rBytes = der.copyOfRange(offset + 2, offset + 2 + rLen)
        offset += 2 + rLen
        if (der[offset] != 0x02.toByte()) throw IllegalArgumentException("Invalid DER integer tag for S")
        val sLen = der[offset + 1].toInt() and 0xFF
        val sBytes = der.copyOfRange(offset + 2, offset + 2 + sLen)

        val result = ByteArray(64)
        copyUnsignedFixed32(rBytes, result, 0)
        copyUnsignedFixed32(sBytes, result, 32)
        return result
    }

    private fun copyUnsignedFixed32(
        src: ByteArray,
        dest: ByteArray,
        destOffset: Int,
    ) {
        val trimmed = if (src.size > 32) src.copyOfRange(src.size - 32, src.size) else src
        val startOffset = destOffset + (32 - trimmed.size)
        System.arraycopy(trimmed, 0, dest, startOffset, trimmed.size)
    }
}
