package com.kelomart.app.data

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.kelomart.app.BuildConfig

sealed interface GoogleSignInResult {
    data class Success(val idToken: String) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data object NotConfigured : GoogleSignInResult
    data class Error(val message: String) : GoogleSignInResult
}

object GoogleAuth {
    suspend fun signIn(activityContext: Context): GoogleSignInResult {
        val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (clientId.isEmpty()) return GoogleSignInResult.NotConfigured

        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        return try {
            val manager = CredentialManager.create(activityContext)
            val result = try {
                manager.getCredential(activityContext, request)
            } catch (_: NoCredentialException) {
                val fallbackOption = GetSignInWithGoogleOption.Builder(clientId).build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                manager.getCredential(activityContext, fallbackRequest)
            }
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                GoogleSignInResult.Success(googleCred.idToken)
            } else {
                GoogleSignInResult.Error("Kredensial Google tidak dikenali")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInResult.Error("Tidak ada akun Google tersedia di perangkat ini")
        } catch (e: Exception) {
            GoogleSignInResult.Error(e.localizedMessage ?: "Gagal masuk dengan Google")
        }
    }
}
