package com.gelder.familyapp.auth

import android.content.Context
import android.content.Intent
import com.gelder.familyapp.data.CalendarRepository
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.tasks.await

/** Gets a Google Calendar access token. May need the user to approve access once. */
object CalendarAuth {
    sealed interface Result {
        data class Token(val value: String) : Result
        data class NeedsConsent(val pendingIntent: android.app.PendingIntent) : Result
    }

    suspend fun authorize(context: Context): Result {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(CalendarRepository.SCOPE)))
            .build()
        val result: AuthorizationResult = Identity.getAuthorizationClient(context).authorize(request).await()
        return if (result.hasResolution()) Result.NeedsConsent(result.pendingIntent!!)
        else Result.Token(result.accessToken ?: error("No access token"))
    }

    fun tokenFromConsent(context: Context, data: Intent?): String? =
        Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data).accessToken
}
