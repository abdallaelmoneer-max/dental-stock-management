package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** Unwrap Compose ContextWrapper layers to retrieve the hosting Activity. */
fun Context?.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

object AuthHelper {
    private const val TAG = "A2AuthHelper"

    private fun resolveWebClientId(context: Context): String {
        val id = context.getString(R.string.default_web_client_id).trim()
        require(id.isNotEmpty() && !id.startsWith("REPLACE_")) {
            "Web Client ID is not configured in google-services.json"
        }
        return id
    }

    /**
     * Silent startup sign-in using GetGoogleIdOption (authorized accounts only).
     * Never throws; returns null if the user has not previously signed in.
     */
    suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
        val activity = context.findActivity() ?: return null
        return try {
            val webClientId = resolveWebClientId(activity)
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(
                request = request,
                context = activity
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                    .await()
                authResult.user
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            Log.d(TAG, "No previously authorized Google account available")
            null
        } catch (e: GetCredentialCancellationException) {
            null
        } catch (e: Exception) {
            Log.w(TAG, "Auto sign-in skipped: ${e.message}")
            null
        }
    }

    /**
     * Explicit interactive Google Sign-In flow via GetSignInWithGoogleOption.
     */
    suspend fun signInWithGoogle(context: Context): Result<FirebaseUser> {
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("تعذر فتح نافذة تسجيل الدخول — حاول مجدداً"))

        return try {
            val webClientId = resolveWebClientId(activity)
            val credentialManager = CredentialManager.create(activity)
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()

            val result = credentialManager.getCredential(
                request = request,
                context = activity
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                    ?: return Result.failure(IllegalStateException("تعذر إكمال تسجيل الدخول بحساب Google"))
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("نوع بيانات الدخول غير مدعوم"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Result.failure(e)
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(TAG, "Invalid Google ID token", e)
            Result.failure(IllegalStateException("بيانات حساب Google غير صالحة — حاول مجدداً", e))
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager error", e)
            Result.failure(IllegalStateException("تعذر تسجيل الدخول بحساب Google: ${e.errorMessage ?: e.message}", e))
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Google sign-in failed", e)
            Result.failure(e)
        }
    }

    /** Signs out of Firebase Auth AND clears Credential Manager state atomically. */
    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                Firebase.auth.signOut()
            } catch (e: Exception) {
                Log.w(TAG, "Firebase signOut warning: ${e.message}")
            }
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "CredentialManager clear warning: ${e.message}")
            }
        }
    }
}
