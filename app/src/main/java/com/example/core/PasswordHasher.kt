package com.example.core

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private val random = SecureRandom()

    fun hashSecret(secret: CharArray): String {
        val salt = ByteArray(SALT_BYTES)
        random.nextBytes(salt)
        val derived = pbkdf2(secret, salt, ITERATIONS, KEY_LENGTH_BITS)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "pbkdf2_sha256$$ITERATIONS$$saltB64$$hashB64"
    }

    fun verifySecret(secret: CharArray, storedHash: String): Boolean {
        val parts = storedHash.split("$")
        if (parts.size != 4 || parts[0] != "pbkdf2_sha256") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = Base64.decode(parts[2], Base64.NO_WRAP)
        val expected = Base64.decode(parts[3], Base64.NO_WRAP)
        val actual = pbkdf2(secret, salt, iterations, expected.size * 8)
        return MessageDigest.isEqual(actual, expected)
    }

    fun generateRecoveryCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val groups = (0 until 4).map {
            (0 until 4).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        }
        return "IND-${groups.joinToString("-")}"
    }

    fun generateUniqueIndriventId(firstName: String): String {
        val cleanPrefix = firstName.lowercase()
            .filter { it in 'a'..'z' || it in '0'..'9' }
            .take(8)
            .ifBlank { "user" }
        val suffix = (1000..9999).random()
        return "${cleanPrefix}_$suffix"
    }

    fun evaluatePasswordStrength(password: String): Int {
        var score = 0
        if (password.length >= 8) score++
        if (password.length >= 12) score++
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
        if (password.any { it.isDigit() } && password.any { !it.isLetterOrDigit() }) score++
        return score.coerceIn(0, 4)
    }

    private fun pbkdf2(
        secret: CharArray,
        salt: ByteArray,
        iterations: Int,
        keyBits: Int
    ): ByteArray {
        val spec = PBEKeySpec(secret, salt, iterations, keyBits)
        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        return factory.generateSecret(spec).encoded
    }
}
