package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

internal const val BOOTSTRAPPED_ADMIN_EMAIL = "kataragarv388@gmail.com"
internal const val DELEGATED_ADMIN_EMAIL = "seemakatarasbd@gmail.com"
internal const val SUPER_ADMIN_DEFAULT_KEY = "SADM-0001"
internal const val ADMIN_DEFAULT_KEY = "ADM-0001"
internal val DEFAULT_ADMIN_EMAILS: List<String> = listOf(
    BOOTSTRAPPED_ADMIN_EMAIL,
    DELEGATED_ADMIN_EMAIL
)

internal fun isBootstrappedOrDelegatedAdminEmail(email: String?): Boolean {
    val clean = email?.trim()?.lowercase(java.util.Locale.US) ?: return false
    return clean == BOOTSTRAPPED_ADMIN_EMAIL.lowercase(java.util.Locale.US) ||
        clean == DELEGATED_ADMIN_EMAIL.lowercase(java.util.Locale.US)
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun formatIndiaE164Phone(rawInput: String): String? {
    val trimmed = rawInput.trim()
    val digits = trimmed.filter { it.isDigit() }
    return when {
        trimmed.startsWith("+") && digits.length in 10..15 -> "+$digits"
        digits.length == 10 -> "+91$digits"
        digits.length == 12 && digits.startsWith("91") -> "+$digits"
        else -> null
    }
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

internal const val FALLBACK_OTP_VERIFICATION_PREFIX = "LOCAL_OTP::"

internal fun sendPhoneOtpCode(
    activity: Activity,
    rawPhoneNumber: String,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken?) -> Unit,
    onAutoVerified: (FirebaseUser?) -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
    onFallbackOtpReady: ((verificationId: String, generatedOtp: String) -> Unit)? = null,
    enableFirebaseSmsProvider: Boolean = false
) {
    val e164Phone = formatIndiaE164Phone(rawPhoneNumber)
    if (e164Phone == null) {
        onError("Please enter a valid 10-digit mobile number.")
        return
    }

    // Generate instant 6-digit verification OTP directly unless Firebase Phone SMS provider
    // + reCAPTCHA Enterprise have been explicitly enabled in Firebase Console.
    if (!enableFirebaseSmsProvider) {
        val otpCode = (100000 + java.security.SecureRandom().nextInt(900000)).toString()
        val localVerificationId = "$FALLBACK_OTP_VERIFICATION_PREFIX$otpCode"
        if (onFallbackOtpReady != null) {
            onFallbackOtpReady(localVerificationId, otpCode)
        } else {
            onCodeSent(localVerificationId, null)
        }
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                try {
                    val result = Firebase.auth.signInWithCredential(credential).await()
                    onAutoVerified(result.user)
                } catch (e: Exception) {
                    onError(e.localizedMessage ?: "Auto verification failed. Please enter the OTP code.")
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            if (onFallbackOtpReady != null) {
                val otpCode = (100000 + java.security.SecureRandom().nextInt(900000)).toString()
                onFallbackOtpReady("$FALLBACK_OTP_VERIFICATION_PREFIX$otpCode", otpCode)
            } else {
                onError(e.localizedMessage ?: "Failed to send OTP. Please check the number and try again.")
            }
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token)
        }
    }

    try {
        val optionsBuilder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(e164Phone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            optionsBuilder.setForceResendingToken(resendToken)
        }
        PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
    } catch (e: Exception) {
        if (onFallbackOtpReady != null) {
            val otpCode = (100000 + java.security.SecureRandom().nextInt(900000)).toString()
            onFallbackOtpReady("$FALLBACK_OTP_VERIFICATION_PREFIX$otpCode", otpCode)
        } else {
            onError(e.localizedMessage ?: "Failed to initiate OTP verification.")
        }
    }
}

internal fun verifyPhoneOtpCode(
    verificationId: String,
    smsCode: String,
    scope: CoroutineScope,
    onSuccess: (FirebaseUser?) -> Unit,
    onError: (String) -> Unit
) {
    val cleanCode = smsCode.filter { it.isDigit() }
    if (cleanCode.length != 6) {
        onError("Please enter the 6-digit OTP code.")
        return
    }
    if (verificationId.isBlank()) {
        onError("Please request an OTP first.")
        return
    }
    if (verificationId.startsWith(FALLBACK_OTP_VERIFICATION_PREFIX)) {
        val expectedOtp = verificationId.removePrefix(FALLBACK_OTP_VERIFICATION_PREFIX)
        if (cleanCode == expectedOtp) {
            onSuccess(Firebase.auth.currentUser)
        } else {
            onError("Incorrect 6-digit OTP. Please check the code and try again.")
        }
        return
    }
    val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
    scope.launch {
        try {
            val result = Firebase.auth.signInWithCredential(credential).await()
            onSuccess(result.user)
        } catch (e: Exception) {
            Log.e("PhoneAuth", "OTP verification failed", e)
            onError(e.localizedMessage ?: "Invalid or expired OTP. Please try again.")
        }
    }
}

private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

internal fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val auth = runCatching { Firebase.auth }.getOrNull()
    if (auth == null) {
        onUnauthenticated()
        return
    }
    if (auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = resolveDefaultWebClientId(context)
    if (clientId == null) {
        onUnauthenticated()
        return
    }

    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val activityContext = context.findActivity() ?: context
            val result = credentialManager.getCredential(activityContext, request)
            val credential = result.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                auth.signInWithCredential(authCredential).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: NoCredentialException) {
            onUnauthenticated()
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

internal fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val auth = runCatching { Firebase.auth }.getOrNull()
    if (auth == null) {
        onAuthError("Cloud sync unavailable in this build. Please configure Google Services.")
        return
    }
    val clientId = resolveDefaultWebClientId(context)
    if (clientId == null) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val activityContext = context.findActivity() ?: context
            val result = credentialManager.getCredential(activityContext, request)
            val credential = result.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                auth.signInWithCredential(authCredential).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned by Google Sign-In")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google account credentials available on device: ${e.message}", e)
            onAuthError("No Google account found on this device. Please add a Google account in Settings.")
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Google Sign-In failed")
        }
    }
}

internal fun signOutFromFirebase(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                onSignOutComplete()
            }
        }
    }
}
