package com.poulastaa.kyoku.identity.service

import com.nimbusds.jose.JOSEObjectType
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.ECDSASigner
import com.nimbusds.jose.jwk.Curve
import com.nimbusds.jose.jwk.ECKey
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.KeyUse
import com.nimbusds.jose.jwk.gen.ECKeyGenerator
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.poulastaa.kyoku.identity.config.IdentityProperties
import com.poulastaa.kyoku.identity.utils.DebugUtils
import com.poulastaa.kyoku.identity.utils.UserId
import org.springframework.stereotype.Service
import java.math.BigInteger
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.spec.ECFieldFp
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import java.security.spec.EllipticCurve
import java.security.spec.PKCS8EncodedKeySpec
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Base64
import java.util.Date
import java.util.UUID

@Service
class JWTService(
    private val properties: IdentityProperties,
) {
    private val secureRandom = SecureRandom()

    private val signingKey: ECKey = loadOrGenerateSigningKey()
    private val signer: ECDSASigner = ECDSASigner(signingKey)
    private val publicJwkSet: Map<String, Any> = JWKSet(signingKey.toPublicJWK()).toJSONObject()

    fun generateAccessToken(userId: UserId): String {
        val now = Instant.now()
        val expiry = now.plus(properties.jwt.accessTokenTtlMinutes, ChronoUnit.MINUTES)

        val header = JWSHeader.Builder(JWSAlgorithm.ES256)
            .type(JOSEObjectType.JWT)
            .keyID(signingKey.keyID)
            .build()

        val claims = JWTClaimsSet.Builder()
            .subject(userId.toString())
            .issuer(properties.jwt.issuer)
            .audience(properties.jwt.audience)
            .jwtID(UUID.randomUUID().toString())
            .issueTime(Date.from(now))
            .expirationTime(Date.from(expiry))
            .build()

        return SignedJWT(header, claims).apply { sign(signer) }.serialize()
    }

    fun generateOpaqueToken(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun sha256Hex(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun refreshTokenExpiry(): Instant = Instant.now().plus(
        properties.jwt.refreshTokenTtlDays,
        ChronoUnit.DAYS
    )

    fun getJwks(): Map<String, Any> = publicJwkSet

    private fun loadOrGenerateSigningKey(): ECKey {
        val pem = properties.jwt.privateKeyPem.trim()
        if (pem.isBlank()) {
            DebugUtils.w("identity.jwt.private-key-pem is not set; generating an ephemeral ES256 keypair for local dev only.")
            return ECKeyGenerator(Curve.P_256)
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.ES256)
                .keyID(properties.jwt.keyId)
                .generate()
        }

        val cleaned = pem
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("\\s".toRegex(), "")

        val decoded = Base64.getDecoder().decode(cleaned)
        val keyFactory = KeyFactory.getInstance("EC")
        val privateKey = keyFactory.generatePrivate(PKCS8EncodedKeySpec(decoded)) as ECPrivateKey

        // Derive public key from private key using EC point multiplication via Nimbus/JDK
        val params = privateKey.params
        val ecPoint = multiplyPoint(params.generator, privateKey.s, params.curve)
        val publicKey = keyFactory.generatePublic(ECPublicKeySpec(ecPoint, params)) as ECPublicKey

        return ECKey.Builder(Curve.P_256, publicKey)
            .privateKey(privateKey)
            .keyUse(KeyUse.SIGNATURE)
            .algorithm(JWSAlgorithm.ES256)
            .keyID(properties.jwt.keyId)
            .build()
    }

    private fun multiplyPoint(
        g: ECPoint,
        k: BigInteger,
        curve: EllipticCurve,
    ): ECPoint {
        val field = curve.field as ECFieldFp
        val p = field.p
        val a = curve.a

        var result: ECPoint = ECPoint.POINT_INFINITY
        var addend = g
        var scalar = k

        while (scalar > BigInteger.ZERO) {
            if (scalar.testBit(0)) {
                result = addPoints(result, addend, p, a)
            }
            addend = doublePoint(addend, p, a)
            scalar = scalar.shiftRight(1)
        }
        return result
    }

    private fun addPoints(
        p1: ECPoint,
        p2: ECPoint,
        p: BigInteger,
        a: BigInteger,
    ): ECPoint {
        if (p1 == ECPoint.POINT_INFINITY) return p2
        if (p2 == ECPoint.POINT_INFINITY) return p1
        if (p1.affineX == p2.affineX) {
            return if (p1.affineY == p2.affineY) doublePoint(p1, p, a)
            else ECPoint.POINT_INFINITY
        }
        val slope = p2.affineY.subtract(p1.affineY)
            .multiply(p2.affineX.subtract(p1.affineX).modInverse(p))
            .mod(p)
        val x3 = slope.multiply(slope).subtract(p1.affineX).subtract(p2.affineX).mod(p)
        val y3 = slope.multiply(p1.affineX.subtract(x3)).subtract(p1.affineY).mod(p)
        return ECPoint(x3, y3)
    }

    private fun doublePoint(
        pt: ECPoint,
        p: BigInteger,
        a: BigInteger,
    ): ECPoint {
        if (pt == ECPoint.POINT_INFINITY) return pt
        val three = BigInteger.valueOf(3)
        val two = BigInteger.valueOf(2)
        val slope = three.multiply(pt.affineX).multiply(pt.affineX).add(a)
            .multiply(two.multiply(pt.affineY).modInverse(p))
            .mod(p)
        val x3 = slope.multiply(slope).subtract(two.multiply(pt.affineX)).mod(p)
        val y3 = slope.multiply(pt.affineX.subtract(x3)).subtract(pt.affineY).mod(p)
        return ECPoint(x3, y3)
    }
}
