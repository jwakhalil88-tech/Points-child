package com.example.core

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

enum class BiometricAvailability {
    READY,
    NONE_ENROLLED,
    NO_HARDWARE,
    TEMPORARILY_UNAVAILABLE
}

/**
 * Hardware-backed BiometricPrompt (BIOMETRIC_STRONG + AndroidKeyStore CryptoObject)
 * and API-24-compatible PBKDF2-HMAC-SHA256 password verification.
 *
 * No plaintext password is stored anywhere in the app.
 */
object ParentSecurityHelper {
    private const val TAG = "ParentSecurity"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "jawa_emma_parent_biometric_key"
    private const val HMAC_ALGORITHM = "HmacSHA256"
    private const val HASH_LEN_BYTES = 32

    // Pre-computed salted PBKDF2-HMAC-SHA256 verifier for initial parent setup
    const val BOOTSTRAP_SALT_HEX = "7cbb8315efddcaa95865f536bda7d63a"
    const val BOOTSTRAP_HASH_HEX = "15743be8708d6adb4d722731c3dc0fe3dc8c6a2a59d352690d4a2d098b45e891"
    const val DEFAULT_ITERATIONS = 120_000

    fun checkBiometricAvailability(context: Context): BiometricAvailability {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.READY
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricAvailability.NO_HARDWARE
            else -> BiometricAvailability.TEMPORARILY_UNAVAILABLE
        }
    }

    /**
     * Generates or loads a hardware-backed AES key that strictly requires an enrolled
     * device biometric for EVERY use and automatically invalidates if a new finger is enrolled.
     */
    private fun getOrCreateCryptoObject(recreateIfInvalidated: Boolean = false): BiometricPrompt.CryptoObject? {
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (recreateIfInvalidated && keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }
            if (!keyStore.containsAlias(KEY_ALIAS)) {
                generateBiometricKey()
            }
            val key = keyStore.getKey(KEY_ALIAS, null) as? SecretKey ?: return null
            val cipher = Cipher.getInstance(
                "${KeyProperties.KEY_ALGORITHM_AES}/${KeyProperties.BLOCK_MODE_CBC}/${KeyProperties.ENCRYPTION_PADDING_PKCS7}"
            )
            cipher.init(Cipher.ENCRYPT_MODE, key)
            BiometricPrompt.CryptoObject(cipher)
        } catch (e: KeyPermanentlyInvalidatedException) {
            Log.w(TAG, "Biometric enrollment changed; key permanently invalidated", e)
            null
        } catch (e: Exception) {
            Log.e(TAG, "Unable to initialize biometric keystore cipher", e)
            null
        }
    }

    private fun generateBiometricKey() {
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val builder = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_CBC)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_PKCS7)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        }
        keyGenerator.init(builder.build())
        keyGenerator.generateKey()
    }

    /**
     * Re-binds the hardware biometric key ONLY after the parent proves identity via password.
     */
    fun resetBiometricKeyAfterPasswordVerification() {
        try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }
            generateBiometricKey()
        } catch (e: Exception) {
            Log.w(TAG, "Biometric key reset skipped: ${e.message}")
        }
    }

    fun launchRealBiometricPrompt(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onKeyInvalidated: () -> Unit,
        onFailedAttempt: () -> Unit,
        onError: (String) -> Unit
    ) {
        val availability = checkBiometricAvailability(activity)
        if (availability != BiometricAvailability.READY) {
            onError(
                when (availability) {
                    BiometricAvailability.NONE_ENROLLED ->
                        "لا توجد بصمة مسجلة في إعدادات هذا الهاتف. يرجى الدخول بكلمة المرور أو إضافة بصمتك في إعدادات الجهاز."
                    BiometricAvailability.NO_HARDWARE ->
                        "هذا الجهاز لا يدعم قارئ البصمة القوي. يرجى الدخول بكلمة المرور."
                    else ->
                        "مستشعر البصمة غير متاح حالياً. يرجى المحاولة لاحقاً أو استخدام كلمة المرور."
                }
            )
            return
        }

        val cryptoObject = getOrCreateCryptoObject(recreateIfInvalidated = false)
        if (cryptoObject == null) {
            onKeyInvalidated()
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                // Confirm the hardware-bound CryptoObject cipher actually unlocked
                if (result.cryptoObject?.cipher != null) {
                    try {
                        // Execute a tiny encryption probe so the TEE strictly enforces authentication
                        result.cryptoObject?.cipher?.doFinal(byteArrayOf(0x4A, 0x45))
                        onSuccess()
                    } catch (e: Exception) {
                        Log.e(TAG, "TEE cipher probe failed", e)
                        onError("فشل التحقق الآمن من البصمة. يرجى الدخول بكلمة المرور.")
                    }
                } else {
                    onError("لم يتم تأكيد البصمة عبر مستشعر الأمان الحقيقي.")
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onFailedAttempt()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                    errorCode != BiometricPrompt.ERROR_USER_CANCELED
                ) {
                    onError(errString.toString())
                }
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("دخول حساب الأب")
            .setSubtitle("ضع إصبعك المسجّل في إعدادات الهاتف")
            .setDescription("مرتبط ببصمتك الحقيقية فقط لحماية لوحة التحكم")
            .setNegativeButtonText("استخدام كلمة المرور")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        BiometricPrompt(activity, executor, callback).authenticate(promptInfo, cryptoObject)
    }

    /**
     * Generates a fresh random salt + PBKDF2-HMAC-SHA256 hash for password updates.
     */
    fun createSaltedHash(password: String, iterations: Int = DEFAULT_ITERATIONS): Pair<String, String> {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val hash = pbkdf2HmacSha256(password.toByteArray(Charsets.UTF_8), salt, iterations, HASH_LEN_BYTES)
        return salt.toHex() to hash.toHex()
    }

    fun verifyPassword(
        input: String,
        saltHex: String,
        expectedHashHex: String,
        iterations: Int
    ): Boolean {
        return try {
            val salt = hexToBytes(saltHex)
            val expected = hexToBytes(expectedHashHex)
            val actual = pbkdf2HmacSha256(
                input.toByteArray(Charsets.UTF_8),
                salt,
                iterations,
                expected.size
            )
            MessageDigest.isEqual(actual, expected)
        } catch (e: Exception) {
            Log.e(TAG, "Password verification error", e)
            false
        }
    }

    /**
     * RFC 2898 PBKDF2-HMAC-SHA256 compatible with API 24+.
     */
    private fun pbkdf2HmacSha256(
        password: ByteArray,
        salt: ByteArray,
        iterations: Int,
        dkLen: Int
    ): ByteArray {
        val mac = Mac.getInstance(HMAC_ALGORITHM)
        mac.init(SecretKeySpec(password, HMAC_ALGORITHM))
        val hLen = mac.macLength
        val blocks = (dkLen + hLen - 1) / hLen
        val out = ByteArray(dkLen)

        for (i in 1..blocks) {
            val blockIndex = byteArrayOf(
                ((i shr 24) and 0xFF).toByte(),
                ((i shr 16) and 0xFF).toByte(),
                ((i shr 8) and 0xFF).toByte(),
                (i and 0xFF).toByte()
            )
            mac.reset()
            mac.update(salt)
            var u = mac.doFinal(blockIndex)
            val t = u.copyOf()
            for (j in 1 until iterations) {
                mac.reset()
                u = mac.doFinal(u)
                for (k in t.indices) {
                    t[k] = (t[k].toInt() xor u[k].toInt()).toByte()
                }
            }
            val copyLen = minOf(hLen, dkLen - (i - 1) * hLen)
            System.arraycopy(t, 0, out, (i - 1) * hLen, copyLen)
        }
        return out
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun hexToBytes(hex: String): ByteArray {
        require(hex.length % 2 == 0) { "Invalid hex string" }
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
