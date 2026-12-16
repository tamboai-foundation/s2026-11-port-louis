package ai.tambo.foundation.ngoma

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** PBKDF2-HMAC-SHA256 with a random salt per account. Passwords are never stored in clear. */
object PasswordHasher {
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16

    fun newSalt(): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun hash(password: String, saltB64: String): String {
        val spec = PBEKeySpec(password.toCharArray(), Base64.decode(saltB64, Base64.NO_WRAP), ITERATIONS, KEY_BITS)
        try {
            val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            return Base64.encodeToString(key, Base64.NO_WRAP)
        } finally {
            spec.clearPassword()
        }
    }

    /** Constant-time comparison of the derived key with the stored one. */
    fun matches(password: String, saltB64: String, expectedB64: String): Boolean =
        MessageDigest.isEqual(
            hash(password, saltB64).toByteArray(Charsets.UTF_8),
            expectedB64.toByteArray(Charsets.UTF_8),
        )
}