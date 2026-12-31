package my.id.arifzyn.matinee.backup.data

import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class EncryptedData(val salt: ByteArray, val iv: ByteArray, val iterations: Int, val bytes: ByteArray)

/** AES-256-GCM with a key made from a password. GCM also notices every change to the file. */
object BackupCipher {

    /** Slows down guessing. Saved in each file, so it can grow later. */
    private const val ITERATIONS = 600_000

    /** A crafted file must not keep the phone busy for minutes. */
    private const val MAX_ITERATIONS = 5_000_000

    fun encrypt(plain: ByteArray, password: String): EncryptedData {
        val random = SecureRandom()
        val salt = ByteArray(16).also(random::nextBytes)
        val iv = ByteArray(12).also(random::nextBytes)
        val cipher = cipher(Cipher.ENCRYPT_MODE, password, salt, iv, ITERATIONS)
        return EncryptedData(salt, iv, ITERATIONS, cipher.doFinal(plain))
    }

    /** Null when the password is wrong or the data was changed. The two cannot be told apart. */
    fun decrypt(data: EncryptedData, password: String): ByteArray? {
        if (data.iterations !in 1..MAX_ITERATIONS) return null
        return try {
            cipher(Cipher.DECRYPT_MODE, password, data.salt, data.iv, data.iterations).doFinal(data.bytes)
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            // An empty salt or IV.
            null
        }
    }

    private fun cipher(mode: Int, password: String, salt: ByteArray, iv: ByteArray, iterations: Int): Cipher {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        val key = try {
            SecretKeyFactory.getInstance("PBKDF2withHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        }
    }
}
