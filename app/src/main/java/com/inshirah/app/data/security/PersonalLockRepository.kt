package com.inshirah.app.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.inshirah.app.domain.personal.PersonalPinRules
import androidx.datastore.preferences.preferencesDataStore
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val Context.personalLockDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "inshirah_personal_lock"
)

data class PersonalLockSettings(
    val enabled: Boolean = false,
    val failedAttempts: Int = 0,
    val lockedUntilEpochMillis: Long = 0L,
    val isLoading: Boolean = true,
    val hasStorageError: Boolean = false
)

sealed interface PinVerificationResult {
    data object Unlocked : PinVerificationResult
    data object NotConfigured : PinVerificationResult
    data object Unavailable : PinVerificationResult
    data class Invalid(val remainingLockMillis: Long = 0L) : PinVerificationResult
    data class Locked(val remainingLockMillis: Long) : PinVerificationResult
}

/**
 * Local app-access gate for the personal area. The PIN verifier is a keyed HMAC; the HMAC key is
 * non-exportable in Android Keystore. Sensitive records remain independently AES-GCM encrypted.
 * This gate is not a replacement for Android's device screen lock or protection against a rooted OS.
 */
class PersonalLockRepository(context: Context) {
    private val dataStore = context.applicationContext.personalLockDataStore

    val settings: Flow<PersonalLockSettings> = dataStore.data
        .map { preferences ->
            val enabledFlag = preferences[ENABLED] == true
            val hasSalt = !preferences[SALT].isNullOrBlank()
            val hasVerifier = !preferences[VERIFIER].isNullOrBlank()
            val inconsistent = enabledFlag && (!hasSalt || !hasVerifier) ||
                (!enabledFlag && (hasSalt || hasVerifier))
            PersonalLockSettings(
                enabled = enabledFlag,
                failedAttempts = (preferences[FAILED_ATTEMPTS] ?: 0).coerceIn(0, PersonalPinRules.MAX_TRACKED_FAILURES),
                lockedUntilEpochMillis = (preferences[LOCKED_UNTIL] ?: 0L).coerceAtLeast(0L),
                isLoading = false,
                hasStorageError = inconsistent
            )
        }
        .catch { emit(PersonalLockSettings(isLoading = false, hasStorageError = true)) }

    suspend fun setupPin(pin: String) = mutex.withLock {
        val preferences = dataStore.data.first()
        check(preferences[ENABLED] != true && preferences[SALT].isNullOrBlank() &&
            preferences[VERIFIER].isNullOrBlank()) {
            "A PIN is already configured or its stored state is inconsistent. Verify the current PIN before changing it."
        }
        storePin(PersonalPinRules.normalize(pin))
    }

    suspend fun verifyPin(pin: String): PinVerificationResult = mutex.withLock {
        verifyPinLocked(pin)
    }

    suspend fun changePin(currentPin: String, newPin: String): Boolean = mutex.withLock {
        if (verifyPinLocked(currentPin) !is PinVerificationResult.Unlocked) return@withLock false
        storePin(PersonalPinRules.normalize(newPin))
        true
    }

    suspend fun disablePin(currentPin: String): Boolean = mutex.withLock {
        if (verifyPinLocked(currentPin) !is PinVerificationResult.Unlocked) return@withLock false
        dataStore.edit { preferences ->
            preferences.remove(ENABLED)
            preferences.remove(SALT)
            preferences.remove(VERIFIER)
            preferences.remove(FAILED_ATTEMPTS)
            preferences.remove(LOCKED_UNTIL)
        }
        true
    }

    private suspend fun storePin(normalizedPin: String) {
        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        val verifier = calculateVerifier(normalizedPin, salt, createKey = true)
        dataStore.edit { preferences ->
            preferences[ENABLED] = true
            preferences[SALT] = Base64.encodeToString(salt, Base64.NO_WRAP)
            preferences[VERIFIER] = Base64.encodeToString(verifier, Base64.NO_WRAP)
            preferences[FAILED_ATTEMPTS] = 0
            preferences[LOCKED_UNTIL] = 0L
        }
    }

    /** Must be called while [mutex] is held so verification and PIN mutations remain atomic. */
    private suspend fun verifyPinLocked(pin: String): PinVerificationResult {
        val preferences = dataStore.data.first()
        if (preferences[ENABLED] != true) return PinVerificationResult.NotConfigured

        val now = System.currentTimeMillis()
        val lockedUntil = (preferences[LOCKED_UNTIL] ?: 0L).coerceAtLeast(0L)
        if (lockedUntil > now) {
            return PinVerificationResult.Locked(lockedUntil - now)
        }

        val salt = runCatching { Base64.decode(preferences[SALT], Base64.DEFAULT) }.getOrNull()
        val expected = runCatching { Base64.decode(preferences[VERIFIER], Base64.DEFAULT) }.getOrNull()
        if (salt?.size != SALT_BYTES || expected?.size != HMAC_BYTES) {
            return PinVerificationResult.Unavailable
        }
        val normalized = runCatching { PersonalPinRules.normalize(pin) }.getOrNull()
        val actual = normalized?.let {
            runCatching { calculateVerifier(it, salt, createKey = false) }
                .getOrElse { return PinVerificationResult.Unavailable }
        }
        val matches = actual != null && MessageDigest.isEqual(expected, actual)

        return if (matches) {
            dataStore.edit { values ->
                values[FAILED_ATTEMPTS] = 0
                values[LOCKED_UNTIL] = 0L
            }
            PinVerificationResult.Unlocked
        } else {
            val failures = PersonalPinRules.nextFailureCount(preferences[FAILED_ATTEMPTS] ?: 0)
            val delay = PersonalPinRules.lockoutDelayMillis(failures)
            val until = if (delay == 0L) 0L else now + delay
            dataStore.edit { values ->
                values[FAILED_ATTEMPTS] = failures
                values[LOCKED_UNTIL] = until
            }
            PinVerificationResult.Invalid(delay)
        }
    }

    private fun calculateVerifier(pin: String, salt: ByteArray, createKey: Boolean): ByteArray {
        val mac = Mac.getInstance(HMAC_ALGORITHM)
        mac.init(if (createKey) getOrCreateHmacKey() else getExistingHmacKey())
        mac.update(PIN_CONTEXT)
        mac.update(salt)
        return mac.doFinal(pin.toByteArray(Charsets.UTF_8))
    }

    private fun getExistingHmacKey(): SecretKey = synchronized(KEY_LOCK) {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)
            ?: throw IllegalStateException("The personal PIN key is unavailable in Android Keystore.")
    }

    private fun getOrCreateHmacKey(): SecretKey = synchronized(KEY_LOCK) {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return@synchronized it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY)
                .setDigests(KeyProperties.DIGEST_SHA256)
                .build()
        )
        generator.generateKey()
    }

    private companion object {
        val mutex = Mutex()
        val KEY_LOCK = Any()
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "com.inshirah.personal.pin.v1"
        const val HMAC_ALGORITHM = "HmacSHA256"
        const val SALT_BYTES = 16
        const val HMAC_BYTES = 32
        val PIN_CONTEXT = "com.inshirah.personal.pin.v1".toByteArray(Charsets.UTF_8)

        val ENABLED = booleanPreferencesKey("personal_lock_enabled")
        val SALT = stringPreferencesKey("personal_lock_salt")
        val VERIFIER = stringPreferencesKey("personal_lock_verifier")
        val FAILED_ATTEMPTS = intPreferencesKey("personal_lock_failed_attempts")
        val LOCKED_UNTIL = longPreferencesKey("personal_lock_locked_until")
    }
}
