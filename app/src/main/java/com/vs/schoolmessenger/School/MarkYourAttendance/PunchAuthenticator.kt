package com.vs.schoolmessenger.School.MarkYourAttendance

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/**
 * Asks for the fingerprint, face or screen lock before a punch. A phone without any of them goes straight to
 * [onConfirmed]. Create it while the activity is being created.
 */
class PunchAuthenticator(private val activity: AppCompatActivity, private val onConfirmed: () -> Unit) {

    private val screenLock = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) onConfirmed()
    }

    fun start() {
        // fingerprint and screen lock in one prompt only work from Android 10
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) askWithPrompt() else askWithScreenLock()
    }

    private fun askWithPrompt() {
        val allowed = Authenticators.BIOMETRIC_STRONG or Authenticators.DEVICE_CREDENTIAL
        if (!canAuthenticate(allowed)) return onConfirmed()
        val prompt = BiometricPrompt.PromptInfo.Builder()
            .setTitle(activity.getString(R.string.authenticate))
            .setSubtitle(activity.getString(R.string.use_fingerprint_face_pin_or_pattern))
            .setAllowedAuthenticators(allowed)
            .build()
        BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), PromptAnswer()).authenticate(prompt)
    }

    @Suppress("DEPRECATION") // the way to ask for the screen lock before Android 10
    private fun askWithScreenLock() {
        val keyguard = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val question = keyguard?.takeIf { it.isKeyguardSecure && canAuthenticate(Authenticators.BIOMETRIC_WEAK) }
            ?.createConfirmDeviceCredentialIntent(
                activity.getString(R.string.authentication_required),
                activity.getString(R.string.please_confirm_your_screen_lock_pin_or_pattern)
            )
        if (question == null) onConfirmed() else screenLock.launch(question)
    }

    private fun canAuthenticate(allowed: Int) =
        BiometricManager.from(activity).canAuthenticate(allowed) == BiometricManager.BIOMETRIC_SUCCESS

    private inner class PromptAnswer : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onConfirmed()

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            if (errorCode in NOT_AVAILABLE) onConfirmed()
        }
    }

    private companion object {
        val NOT_AVAILABLE = listOf(
            BiometricPrompt.ERROR_NO_BIOMETRICS, BiometricPrompt.ERROR_HW_UNAVAILABLE, BiometricPrompt.ERROR_HW_NOT_PRESENT
        )
    }
}
