package com.pluto.app.util

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class BiometricAvailability {
  AVAILABLE,
  NONE_ENROLLED,
  NO_HARDWARE,
  TEMPORARILY_UNAVAILABLE,
  SECURITY_UPDATE_REQUIRED
}

sealed interface BiometricAuthUiState {
  data object Idle : BiometricAuthUiState
  data object Authenticating : BiometricAuthUiState
  data object Success : BiometricAuthUiState
  data class Cancelled(val message: String) : BiometricAuthUiState
  data class Error(val message: String) : BiometricAuthUiState
  data class Unavailable(val message: String, val canEnroll: Boolean) : BiometricAuthUiState
}

/**
 * Handles hardware biometric authentication, system device credential fallback (PIN/Pattern/Password),
 * and session background lock timeout policies for Pluto.
 */
object BiometricSecurityManager {

  private const val ALLOWED_AUTHENTICATORS =
    BiometricManager.Authenticators.BIOMETRIC_STRONG or
      BiometricManager.Authenticators.DEVICE_CREDENTIAL

  private val _isAppLocked = MutableStateFlow(false)
  val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

  private val _authUiState = MutableStateFlow<BiometricAuthUiState>(BiometricAuthUiState.Idle)
  val authUiState: StateFlow<BiometricAuthUiState> = _authUiState.asStateFlow()

  private var lastBackgroundTimeMillis: Long = 0L

  fun checkAvailability(context: Context): BiometricAvailability {
    return when (BiometricManager.from(context).canAuthenticate(ALLOWED_AUTHENTICATORS)) {
      BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
      BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
      BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricAvailability.NO_HARDWARE
      BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> BiometricAvailability.SECURITY_UPDATE_REQUIRED
      else -> BiometricAvailability.TEMPORARILY_UNAVAILABLE
    }
  }

  /**
   * Checks whether the user's Android device supports biometric hardware or screen lock security.
   */
  fun canAuthenticate(context: Context): Boolean {
    return checkAvailability(context) == BiometricAvailability.AVAILABLE
  }

  fun refreshAvailability(context: Context) {
    if (_authUiState.value is BiometricAuthUiState.Authenticating) return
    val availability = checkAvailability(context)
    if (availability != BiometricAvailability.AVAILABLE) {
      _authUiState.value = unavailableStateFor(availability)
    } else if (_authUiState.value is BiometricAuthUiState.Unavailable) {
      _authUiState.value = BiometricAuthUiState.Idle
    }
  }

  /**
   * Called when the app moves to background to record the timestamp for auto-lock timeout.
   */
  fun onAppBackgrounded() {
    lastBackgroundTimeMillis = System.currentTimeMillis()
  }

  /**
   * Called when the app is brought to foreground to evaluate if the lock screen must be engaged.
   */
  fun onAppForegrounded(isBiometricEnabled: Boolean, timeoutMinutes: Int) {
    if (!isBiometricEnabled) {
      _isAppLocked.value = false
      _authUiState.value = BiometricAuthUiState.Idle
      return
    }

    // If already locked, keep locked
    if (_isAppLocked.value) return

    val elapsed = System.currentTimeMillis() - lastBackgroundTimeMillis
    val timeoutMillis = timeoutMinutes.coerceAtLeast(0) * 60 * 1000L

    if (lastBackgroundTimeMillis == 0L || elapsed >= timeoutMillis) {
      _isAppLocked.value = true
      _authUiState.value = BiometricAuthUiState.Idle
    }
  }

  /**
   * Forces the lock state immediately (e.g. on manual lock or initial cold launch).
   */
  fun lockApp() {
    _isAppLocked.value = true
    _authUiState.value = BiometricAuthUiState.Idle
  }

  /**
   * Unlocks the app following successful authentication.
   */
  fun unlockApp() {
    _isAppLocked.value = false
    _authUiState.value = BiometricAuthUiState.Idle
    lastBackgroundTimeMillis = System.currentTimeMillis()
  }

  fun resetAuthFeedback() {
    if (_authUiState.value !is BiometricAuthUiState.Authenticating) {
      _authUiState.value = BiometricAuthUiState.Idle
    }
  }

  /**
   * Launches Android BiometricPrompt with biometric or device PIN/pattern/password fallback.
   * Ignores duplicate requests while an authentication prompt is already active.
   */
  fun authenticate(
    activity: FragmentActivity,
    title: String = "Unlock Pluto",
    subtitle: String = "Use biometrics or your device PIN, pattern, or password",
    onSuccess: () -> Unit,
    onError: (String) -> Unit
  ) {
    if (_authUiState.value is BiometricAuthUiState.Authenticating) {
      return
    }

    val availability = checkAvailability(activity)
    if (availability != BiometricAvailability.AVAILABLE) {
      val unavailable = unavailableStateFor(availability)
      _authUiState.value = unavailable
      onError(unavailable.message)
      return
    }

    _authUiState.value = BiometricAuthUiState.Authenticating
    val executor = ContextCompat.getMainExecutor(activity)

    val callback = object : BiometricPrompt.AuthenticationCallback() {
      override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
        super.onAuthenticationSucceeded(result)
        _authUiState.value = BiometricAuthUiState.Success
        unlockApp()
        onSuccess()
      }

      override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
        super.onAuthenticationError(errorCode, errString)
        when (errorCode) {
          BiometricPrompt.ERROR_USER_CANCELED,
          BiometricPrompt.ERROR_NEGATIVE_BUTTON,
          BiometricPrompt.ERROR_CANCELED -> {
            _authUiState.value = BiometricAuthUiState.Cancelled(
              "Verification was cancelled. Tap Try Again to unlock with biometrics or your device screen lock."
            )
          }

          BiometricPrompt.ERROR_LOCKOUT,
          BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> {
            val msg = "Too many failed attempts. Wait briefly or unlock using your device PIN, pattern, or password."
            _authUiState.value = BiometricAuthUiState.Error(msg)
            onError(msg)
          }

          BiometricPrompt.ERROR_NO_BIOMETRICS,
          BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL -> {
            val unavailable = unavailableStateFor(BiometricAvailability.NONE_ENROLLED)
            _authUiState.value = unavailable
            onError(unavailable.message)
          }

          BiometricPrompt.ERROR_HW_NOT_PRESENT,
          BiometricPrompt.ERROR_HW_UNAVAILABLE -> {
            val unavailable = unavailableStateFor(BiometricAvailability.TEMPORARILY_UNAVAILABLE)
            _authUiState.value = unavailable
            onError(unavailable.message)
          }

          else -> {
            val sanitized = "Unable to verify identity right now. Please try again."
            _authUiState.value = BiometricAuthUiState.Error(sanitized)
            onError(sanitized)
          }
        }
      }

      override fun onAuthenticationFailed() {
        super.onAuthenticationFailed()
        // Prompt remains open so user can retry or switch to device credential.
      }
    }

    try {
      val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
        .build()

      val biometricPrompt = BiometricPrompt(activity, executor, callback)
      biometricPrompt.authenticate(promptInfo)
    } catch (_: Exception) {
      val msg = "Unable to start device verification. Please try again."
      _authUiState.value = BiometricAuthUiState.Error(msg)
      onError(msg)
    }
  }

  private fun unavailableStateFor(availability: BiometricAvailability): BiometricAuthUiState.Unavailable {
    return when (availability) {
      BiometricAvailability.NONE_ENROLLED -> BiometricAuthUiState.Unavailable(
        message = "No biometric or device screen lock is configured on this device. Set up a PIN, pattern, password, or biometric in Android Settings to unlock Pluto.",
        canEnroll = true
      )

      BiometricAvailability.NO_HARDWARE -> BiometricAuthUiState.Unavailable(
        message = "Biometric hardware is unavailable and no device screen lock is set. Configure a device PIN, pattern, or password in Android Settings.",
        canEnroll = true
      )

      BiometricAvailability.SECURITY_UPDATE_REQUIRED -> BiometricAuthUiState.Unavailable(
        message = "A device security update is required before biometric verification can run. Try unlocking with your device PIN or check system updates.",
        canEnroll = false
      )

      BiometricAvailability.TEMPORARILY_UNAVAILABLE,
      BiometricAvailability.AVAILABLE -> BiometricAuthUiState.Unavailable(
        message = "Biometric verification is temporarily unavailable. Check your device security settings or try again.",
        canEnroll = false
      )
    }
  }
}
