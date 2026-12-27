package com.ridecomp.platform.drive

import android.accounts.Account
import android.content.Context
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailabilityLight
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import com.ridecomp.core.config.DriveConfig
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.source.DriveAccess
import com.ridecomp.core.source.DriveAuthorizer
import com.ridecomp.core.source.DriveConsent
import com.ridecomp.core.source.Logger
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Google's permission screen; the app module opens [sender]. */
class GoogleDriveConsent(val sender: IntentSender) : DriveConsent

/**
 * Access to Drive through Google Play services (D-281): the phone keeps the grant, RideComp only gets a
 * short-lived token that stays in memory. No client id or secret in the app: Google knows it by its package
 * name and signature.
 */
class GoogleDriveAuthorizer(
    private val context: Context,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger,
) : DriveAuthorizer {
    private val client by lazy { Identity.getAuthorizationClient(context) }
    private val scopes = listOf(Scope(DriveConfig.SCOPE))

    override suspend fun isAvailable(): Boolean = withContext(dispatchers.io) {
        GoogleApiAvailabilityLight.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
    }

    override suspend fun access(): DriveAccess {
        if (!isAvailable()) return DriveAccess.Failed(DriveError.UNAVAILABLE)
        val request = AuthorizationRequest.builder().setRequestedScopes(scopes).build()
        return try {
            client.authorize(request).await().toAccess()
        } catch (error: ApiException) {
            // The code only: messages can name the account.
            logger.info(TAG) { "Google access failed: ${error.statusCode}" }
            DriveAccess.Failed(error.toDriveError())
        }
    }

    override suspend fun forget(token: String) {
        quietly { client.clearToken(ClearTokenRequest.builder().setToken(token).build()).await() }
    }

    override suspend fun giveBack(account: String) {
        val request = RevokeAccessRequest.builder().setAccount(Account(account, ACCOUNT_TYPE)).setScopes(scopes).build()
        quietly { client.revokeAccess(request).await() }
    }

    private fun AuthorizationResult.toAccess(): DriveAccess {
        val screen = pendingIntent.takeIf { hasResolution() }
        val token = accessToken
        return when {
            screen != null -> DriveAccess.NeedsConsent(GoogleDriveConsent(screen.intentSender))
            token != null && DriveConfig.SCOPE in grantedScopes -> DriveAccess.Granted(token)
            else -> DriveAccess.Failed(DriveError.ACCESS_LOST)
        }
    }

    private fun ApiException.toDriveError(): DriveError = when (statusCode) {
        CommonStatusCodes.NETWORK_ERROR, CommonStatusCodes.TIMEOUT -> DriveError.OFFLINE
        CommonStatusCodes.CANCELED, CommonStatusCodes.SIGN_IN_REQUIRED -> DriveError.ACCESS_LOST
        else -> DriveError.SERVER
    }

    private suspend fun quietly(block: suspend () -> Unit) {
        try {
            block()
        } catch (error: ApiException) {
            logger.info(TAG) { "Google access call failed: ${error.statusCode}" }
        }
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { continuation.resume(it) }
        addOnFailureListener { continuation.resumeWithException(it) }
        addOnCanceledListener { continuation.cancel() }
    }

    private companion object {
        const val TAG = "DriveBackup"
        const val ACCOUNT_TYPE = "com.google"
    }
}
