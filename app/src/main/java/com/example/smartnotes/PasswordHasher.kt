package com.example.smartnotes

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Password hashing utility using PBKDF2.
 * Have tro use this instead of bcrypt as it is in the base sdk
 * Stores salt + hash together in Base64 format.
 */
object PasswordHasher {
    private const val ITERATIONS = 10000
    private const val KEY_LENGTH = 256
    private const val SALT_LENGTH = 16
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"

    fun hashPassword(password: String): String {
        // salt
        val salt = ByteArray(SALT_LENGTH)
        SecureRandom().nextBytes(salt)

        // speccc
        val spec = PBEKeySpec(
            password.toCharArray(),
            salt,
            ITERATIONS,
            KEY_LENGTH
        )

        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        val hash = factory.generateSecret(spec).encoded

        // salt + hash storage
        val combined = ByteArray(salt.size + hash.size)
        System.arraycopy(salt, 0, combined, 0, salt.size)
        System.arraycopy(hash, 0, combined, salt.size, hash.size)

        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun verifyPassword(password: String, storedHash: String): Boolean {
        try {
            val combined = Base64.decode(storedHash, Base64.NO_WRAP)

            val salt = ByteArray(SALT_LENGTH)
            System.arraycopy(combined, 0, salt, 0, SALT_LENGTH)

            val spec = PBEKeySpec(
                password.toCharArray(),
                salt,
                ITERATIONS,
                KEY_LENGTH
            )

            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val hash = factory.generateSecret(spec).encoded

            val storedHashBytes = ByteArray(combined.size - SALT_LENGTH)
            System.arraycopy(combined, SALT_LENGTH, storedHashBytes, 0, storedHashBytes.size)

            // in prod we should use some sort of constant time comparison but it doesnt matter for this
            return hash.contentEquals(storedHashBytes)
        } catch (e: Exception) {
            return false
        }
    }
}

