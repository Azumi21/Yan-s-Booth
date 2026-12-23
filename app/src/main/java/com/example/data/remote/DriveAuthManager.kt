package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed class DriveAuthOutcome {
    data class Authorized(val accessToken: String, val accountHint: String?) : DriveAuthOutcome()
    data class NeedsResolution(val intentSender: IntentSender) : DriveAuthOutcome()
    data class Failed(val message: String) : DriveAuthOutcome()
}

/**
 * Handles Google OAuth 2.0 Authorization using Google Play Services AuthorizationClient
 * with least-privilege scope: https://www.googleapis.com/auth/drive.file
 */
class DriveAuthManager(private val context: Context) {

    @Volatile
    private var cachedAccessToken: String? = null

    fun getCachedAccessToken(): String? = cachedAccessToken

    fun clearSession() {
        cachedAccessToken = null
    }

    suspend fun authorizeDriveFileScope(): DriveAuthOutcome {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
            .build()

        return suspendCancellableCoroutine { cont ->
            Identity.getAuthorizationClient(context)
                .authorize(request)
                .addOnSuccessListener { result ->
                    if (!cont.isActive) return@addOnSuccessListener
                    if (result.hasResolution()) {
                        val pendingIntent = result.pendingIntent
                        if (pendingIntent != null) {
                            cont.resume(DriveAuthOutcome.NeedsResolution(pendingIntent.intentSender))
                        } else {
                            cont.resume(DriveAuthOutcome.Failed("Google Authorization membutuhkan izin tambahan."))
                        }
                    } else {
                        val token = result.accessToken
                        if (!token.isNullOrBlank()) {
                            cachedAccessToken = token
                            cont.resume(DriveAuthOutcome.Authorized(token, result.toGoogleSignInAccount()?.email))
                        } else {
                            cont.resume(DriveAuthOutcome.Failed("Access token Drive kosong. Periksa konfigurasi OAuth SHA-1."))
                        }
                    }
                }
                .addOnFailureListener { error ->
                    if (!cont.isActive) return@addOnFailureListener
                    cont.resume(
                        DriveAuthOutcome.Failed(
                            error.localizedMessage
                                ?: "Gagal menghubungkan Google Drive. Pastikan Drive API & SHA-1 terdaftar."
                        )
                    )
                }
        }
    }

    fun handleAuthorizationResultIntent(activity: Activity, data: Intent?): DriveAuthOutcome {
        return runCatching {
            val result: AuthorizationResult = Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                cachedAccessToken = token
                DriveAuthOutcome.Authorized(token, result.toGoogleSignInAccount()?.email)
            } else {
                DriveAuthOutcome.Failed("Otorisasi dibatalkan atau token tidak diterima.")
            }
        }.getOrElse { error ->
            DriveAuthOutcome.Failed(error.localizedMessage ?: "Gagal memproses hasil otorisasi Google.")
        }
    }

    companion object {
        const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
        const val ROOT_FOLDER_NAME = "Photobooth_Results"
    }
}
