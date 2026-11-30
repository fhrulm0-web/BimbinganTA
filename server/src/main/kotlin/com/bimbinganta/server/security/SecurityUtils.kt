package com.bimbinganta.server.security

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.bimbinganta.server.config.ServerConfig
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Date
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityUtils {
    private val secureRandom = SecureRandom()
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PASSWORD_ITERATIONS = 120_000
    private const val PIN_ITERATIONS = 60_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun hashPassword(password: String): String = hashSecret(password, PASSWORD_ITERATIONS)

    fun verifyPassword(password: String, storedHash: String): Boolean = verifySecret(password, storedHash)

    fun hashPin(pin: String): String = hashSecret(pin, PIN_ITERATIONS)

    fun verifyPin(pin: String, storedHash: String): Boolean = verifySecret(pin, storedHash)

    private fun hashSecret(secret: String, iterations: Int): String {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val hash = pbkdf2(secret.toCharArray(), salt, iterations)
        val saltB64 = Base64.getEncoder().encodeToString(salt)
        val hashB64 = Base64.getEncoder().encodeToString(hash)
        return "pbkdf2_sha256$$iterations$$saltB64$$hashB64"
    }

    private fun verifySecret(secret: String, storedHash: String): Boolean {
        val parts = storedHash.split("$")
        if (parts.size != 4 || parts[0] != "pbkdf2_sha256") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = runCatching { Base64.getDecoder().decode(parts[2]) }.getOrNull() ?: return false
        val expected = runCatching { Base64.getDecoder().decode(parts[3]) }.getOrNull() ?: return false
        val actual = pbkdf2(secret.toCharArray(), salt, iterations)
        return MessageDigest.isEqual(expected, actual)
    }

    private fun pbkdf2(chars: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    /**
     * Generates a cryptographically strong 256-bit (32-byte) URL-safe token.
     */
    fun generateMagicToken(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    /**
     * Computes lowercase SHA-256 hex digest for storing token_hash in the database.
     */
    fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

class JwtService(private val config: ServerConfig) {
    private val algorithm: Algorithm = Algorithm.HMAC256(config.jwtSecret)
    private val validityMs: Long = 30L * 24L * 60L * 60L * 1000L // 30 days

    val verifier: JWTVerifier = JWT.require(algorithm)
        .withIssuer(config.jwtIssuer)
        .withAudience(config.jwtAudience)
        .build()

    fun generateToken(studentId: String, email: String): String {
        val now = System.currentTimeMillis()
        return JWT.create()
            .withIssuer(config.jwtIssuer)
            .withAudience(config.jwtAudience)
            .withSubject(studentId)
            .withClaim("studentId", studentId)
            .withClaim("email", email)
            .withIssuedAt(Date(now))
            .withExpiresAt(Date(now + validityMs))
            .sign(algorithm)
    }
}
