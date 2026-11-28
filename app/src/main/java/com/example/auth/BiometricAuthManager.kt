package com.example.auth

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class BiometricAvailability {
    AVAILABLE,
    NONE_ENROLLED,
    NO_HARDWARE,
    UNAVAILABLE
}

sealed interface BiometricPromptOutcome {
    data object Success : BiometricPromptOutcome
    data object Cancelled : BiometricPromptOutcome
    data class Error(val code: Int, val message: String) : BiometricPromptOutcome
}

/**
 * Prevents the background biometric auto-lock from firing when the app itself launches
 * an external system UI (Document Picker, Photo Picker, PDF share sheet, Drive preview, etc.).
 */
object AutoLockGuard {
    @Volatile
    private var awaitingExternalReturn: Boolean = false

    @Volatile
    private var suppressUntilElapsedMs: Long = 0L

    fun beginExternalActivity(maxWindowMs: Long = 300_000L) {
        awaitingExternalReturn = true
        suppressUntilElapsedMs = SystemClock.elapsedRealtime() + maxWindowMs
    }

    fun isSuppressed(): Boolean {
        if (!awaitingExternalReturn) return false
        if (SystemClock.elapsedRealtime() > suppressUntilElapsedMs) {
            awaitingExternalReturn = false
            return false
        }
        return true
    }

    fun consumeSuppressionIfActive(): Boolean {
        if (!awaitingExternalReturn) return false
        awaitingExternalReturn = false
        return SystemClock.elapsedRealtime() <= suppressUntilElapsedMs
    }

    fun clear() {
        awaitingExternalReturn = false
        suppressUntilElapsedMs = 0L
    }
}

class BiometricAuthManager(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isBiometricLockEnabled(uid: String): Boolean {
        if (uid.isBlank()) return false
        return prefs.getBoolean(keyEnabled(uid), false)
    }

    fun setBiometricLockEnabled(uid: String, enabled: Boolean) {
        if (uid.isBlank()) return
        prefs.edit().putBoolean(keyEnabled(uid), enabled).apply()
    }

    fun isAutoLockOnBackgroundEnabled(uid: String): Boolean {
        if (uid.isBlank()) return true
        return prefs.getBoolean(keyAutoLock(uid), true)
    }

    fun setAutoLockOnBackgroundEnabled(uid: String, enabled: Boolean) {
        if (uid.isBlank()) return
        prefs.edit().putBoolean(keyAutoLock(uid), enabled).apply()
    }

    fun checkBiometricAvailability(): BiometricAvailability {
        val manager = BiometricManager.from(appContext)
        return when (manager.canAuthenticate(BIOMETRIC_ONLY_AUTHENTICATORS)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
            BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED -> BiometricAvailability.NO_HARDWARE
            else -> BiometricAvailability.UNAVAILABLE
        }
    }

    fun canAuthenticateWithDeviceCredential(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val manager = BiometricManager.from(appContext)
        return manager.canAuthenticate(Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun createEnrollBiometricIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(
                    Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                    BIOMETRIC_ONLY_AUTHENTICATORS
                )
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        description: String = "",
        negativeButtonText: String = "Batal",
        allowDeviceCredential: Boolean = false,
        onOutcome: (BiometricPromptOutcome) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onOutcome(BiometricPromptOutcome.Cancelled)
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onOutcome(BiometricPromptOutcome.Success)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_CANCELED -> {
                        onOutcome(BiometricPromptOutcome.Cancelled)
                    }
                    BiometricPrompt.ERROR_LOCKOUT,
                    BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> {
                        onOutcome(
                            BiometricPromptOutcome.Error(
                                code = errorCode,
                                message = "Sensor biometrik terkunci sementara karena terlalu banyak percobaan. Gunakan PIN/Pola perangkat atau coba lagi nanti."
                            )
                        )
                    }
                    BiometricPrompt.ERROR_NO_BIOMETRICS -> {
                        onOutcome(
                            BiometricPromptOutcome.Error(
                                code = errorCode,
                                message = "Belum ada sidik jari atau wajah terdaftar di perangkat ini."
                            )
                        )
                    }
                    else -> {
                        val msg = errString.toString().ifBlank { "Autentikasi biometrik gagal." }
                        onOutcome(BiometricPromptOutcome.Error(code = errorCode, message = msg))
                    }
                }
            }

            override fun onAuthenticationFailed() {
                // System prompt remains visible and informs the user to retry.
            }
        }

        val promptBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setConfirmationRequired(false)

        if (description.isNotBlank()) {
            promptBuilder.setDescription(description)
        }

        val useDeviceCred = allowDeviceCredential && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        if (useDeviceCred) {
            promptBuilder.setAllowedAuthenticators(
                BIOMETRIC_ONLY_AUTHENTICATORS or Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            promptBuilder
                .setAllowedAuthenticators(BIOMETRIC_ONLY_AUTHENTICATORS)
                .setNegativeButtonText(negativeButtonText)
        }

        runCatching {
            val promptInfo = promptBuilder.build()
            BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
        }.onFailure { err ->
            onOutcome(
                BiometricPromptOutcome.Error(
                    code = -1,
                    message = err.localizedMessage ?: "Tidak dapat menampilkan dialog biometrik."
                )
            )
        }
    }

    companion object {
        private const val PREFS_NAME = "siasn_biometric_prefs"
        private const val BIOMETRIC_ONLY_AUTHENTICATORS =
            Authenticators.BIOMETRIC_STRONG or Authenticators.BIOMETRIC_WEAK

        private fun keyEnabled(uid: String) = "biometric_enabled_$uid"
        private fun keyAutoLock(uid: String) = "biometric_autolock_$uid"
    }
}
