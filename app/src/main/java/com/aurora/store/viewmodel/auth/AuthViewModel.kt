/*
 * Aurora Store
 *  Copyright (C) 2021, Rahul Kumar Patel <whyorean@gmail.com>
 *
 *  Aurora Store is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 2 of the License, or
 *  (at your option) any later version.
 *
 *  Aurora Store is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with Aurora Store.  If not, see <http://www.gnu.org/licenses/>.
 *
 */

package com.aurora.store.viewmodel.auth

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.extensions.TAG
import com.aurora.gplayapi.data.models.AuthData
import com.aurora.gplayapi.helpers.AuthHelper
import com.aurora.store.AuroraApp
import com.aurora.store.R
import com.aurora.store.data.event.AuthEvent
import com.aurora.store.data.model.AccountType
import com.aurora.store.data.model.AuthState
import com.aurora.store.data.providers.AccountProvider
import com.aurora.store.data.providers.AuthProvider
import com.aurora.store.util.AC2DMTask
import com.aurora.store.util.MicroGAuth
import com.aurora.store.util.Preferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.ConnectException
import java.net.UnknownHostException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class AuthViewModel @Inject constructor(
    val authProvider: AuthProvider,
    @ApplicationContext private val context: Context,
    private val ac2dmTask: AC2DMTask
) : ViewModel() {

    private companion object {
        const val AUTH_VALIDATION_CACHE_TTL_MS = 15 * 60 * 1000L
    }

    private val _authState: MutableStateFlow<AuthState> = MutableStateFlow(AuthState.Init)
    val authState = _authState.asStateFlow()

    /** Emits the outcome of adding a Google account (non-default) so the caller can navigate back. */
    private val _accountAdded = MutableSharedFlow<Boolean>()
    val accountAdded = _accountAdded.asSharedFlow()

    init {
        updateAuthState()
    }

    fun buildGoogleAuthData(email: String, token: String, tokenType: AuthHelper.Token) {
        _authState.value = AuthState.Fetching
        viewModelScope.launch(Dispatchers.IO) {
            try {
                verifyAndSaveAuth(
                    authProvider.buildGoogleAuthData(email, token, tokenType).getOrThrow(),
                    AccountType.GOOGLE
                )
            } catch (exception: Exception) {
                _authState.value =
                    AuthState.Failed(context.getString(R.string.failed_to_generate_session))
                Log.e(TAG, "Failed to generate Session", exception)
            }
        }
    }

    /**
     * Adds a Google account WITHOUT changing the active default (used by the account screen's
     * "add account" flow). Does not touch [authState], so the current session/UI is unaffected.
     * Re-syncs the prefs to the real default afterwards, because the AC2DM step
     * ([buildAuthData]) writes the new account's e-mail/token into the legacy prefs mid-flow.
     */
    fun addGoogleAuthData(email: String, token: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val added = runCatching {
                val authData = authProvider
                    .buildGoogleAuthData(email, token, AuthHelper.Token.AAS)
                    .getOrThrow()
                require(authData.authToken.isNotEmpty() && authData.deviceConfigToken.isNotEmpty())
                authProvider.persistAccount(
                    authData = authData,
                    accountType = AccountType.GOOGLE,
                    authViaMicroG = false,
                    makeDefault = false
                )
            }.isSuccess
            authProvider.syncDefaultToPrefs()
            _accountAdded.emit(added)
        }
    }

    /**
     * Exchanges a WebView `oauth_token` for an AAS token and persists the session.
     *
     * This is the stock-GMS/GSF fallback: no AccountManager package/certificate override is used.
     * microG devices keep using [buildGoogleAuthData] with an AUTH token through the native path.
     * [makeDefault] keeps onboarding as the active session while account-sheet adds stay secondary.
     */
    fun exchangeWebToken(email: String, oauthToken: String, makeDefault: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            // A logged-in user must not be sent through AC2DM again just because the WebView
            // page finished. This also covers the "add existing account" path, where the saved
            // account is not the current default but already has a usable session.
            val alreadySaved = if (
                makeDefault &&
                email.equals(AccountProvider.getLoginEmail(context), ignoreCase = true) &&
                hasRecentAuthValidation()
            ) {
                true
            } else {
                runCatching { authProvider.isSavedGoogleSessionValid(email) }.getOrDefault(false)
            }
            if (alreadySaved) {
                if (makeDefault) {
                    recordAuthValidation()
                    _authState.value = AuthState.Valid
                    AuroraApp.events.send(AuthEvent.GoogleLogin(true, email, ""))
                } else {
                    _accountAdded.emit(true)
                }
                return@launch
            }

            runCatching {
                val response = ac2dmTask.getAC2DMResponse(email, oauthToken)
                val aasToken = response["Token"]?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("AC2DM response did not contain a Token")
                val authData = authProvider
                    .buildGoogleAuthData(email, aasToken, AuthHelper.Token.AAS)
                    .getOrThrow()
                require(authData.authToken.isNotBlank() && authData.deviceConfigToken.isNotBlank())

                if (makeDefault) {
                    verifyAndSaveAuth(authData, AccountType.GOOGLE)
                    recordAuthValidation()
                } else {
                    authProvider.persistAccount(
                        authData = authData,
                        accountType = AccountType.GOOGLE,
                        authViaMicroG = false,
                        makeDefault = false
                    )
                    authProvider.syncDefaultToPrefs()
                }
                aasToken
            }.onSuccess { token ->
                if (makeDefault) {
                    AuroraApp.events.send(AuthEvent.GoogleLogin(true, email, token))
                } else {
                    _accountAdded.emit(true)
                }
            }.onFailure { exception ->
                Log.e(TAG, "Failed to exchange WebView sign-in token", exception)
                if (makeDefault) {
                    AuroraApp.events.send(AuthEvent.GoogleLogin(false, email, ""))
                } else {
                    _accountAdded.emit(false)
                }
            }
        }
    }

    fun buildAnonymousAuthData() {
        _authState.value = AuthState.Fetching
        viewModelScope.launch(Dispatchers.IO) {
            try {
                verifyAndSaveAuth(
                    authProvider.buildAnonymousAuthData().getOrThrow(),
                    AccountType.ANONYMOUS
                )
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to generate Session", exception)
                val message = when (exception) {
                    is UnknownHostException -> context.getString(R.string.check_connectivity)
                    else -> exception.message.toString()
                }

                _authState.value = AuthState.Failed(message)
            }
        }
    }

    fun retry() = updateAuthState()

    /**
     * Reuses an already valid default Google session instead of opening the WebView flow.
     * The recent-validation shortcut avoids even a Play round-trip on a warm launch.
     * Returns the reused e-mail, or null when a fresh sign-in is genuinely required.
     */
    suspend fun reuseDefaultGoogleSessionIfValid(): String? = withContext(Dispatchers.IO) {
        if (AccountProvider.getAccountType(context) != AccountType.GOOGLE) {
            return@withContext null
        }
        val email = AccountProvider.getLoginEmail(context)?.takeIf { it.isNotBlank() }
            ?: return@withContext null
        val valid = if (hasRecentAuthValidation()) {
            true
        } else {
            runCatching { authProvider.isSavedAuthDataValid() }.getOrDefault(false)
        }
        if (!valid) return@withContext null

        recordAuthValidation()
        _authState.value = AuthState.Valid
        email
    }

    /**
     * Rebuilds the saved session without showing a verification screen. The user
     * stays on Home; failures simply leave login reachable from the account pill.
     */
    fun refreshInBackground() {
        _authState.value = AuthState.Fetching
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { authProvider.refreshDefault().getOrThrow() }
                .onSuccess {
                    recordAuthValidation()
                    _authState.value = AuthState.Valid
                }
                .onFailure { exception ->
                    val message = when (exception) {
                        is UnknownHostException -> context.getString(R.string.check_connectivity)
                        is ConnectException -> context.getString(R.string.server_unreachable)
                        else -> context.getString(R.string.bad_request)
                    }
                    _authState.value = AuthState.Failed(message)
                    Log.e(TAG, "Failed to refresh session in background", exception)
                }
        }
    }

    /** Drops the recent-validation shortcut and rebuilds the session after a server rejection. */
    fun invalidateAndRefresh() {
        Preferences.putLong(context, Preferences.PREFERENCE_AUTH_VALIDATED_AT, 0L)
        Preferences.putString(context, Preferences.PREFERENCE_AUTH_VALIDATION_SIGNATURE, "")
        refreshInBackground()
    }

    private fun updateAuthState() {
        if (_authState.value != AuthState.Fetching) {
            if (AccountProvider.isLoggedIn(context)) {
                if (hasRecentAuthValidation()) {
                    _authState.value = AuthState.Valid
                } else {
                    _authState.value = AuthState.Available
                    buildSavedAuthData()
                }
            } else {
                _authState.value = AuthState.Unavailable
            }
        }
    }

    /** Avoid a blocking Play validation round-trip on every foreground launch. */
    private fun hasRecentAuthValidation(): Boolean {
        val validatedAt = Preferences.getLong(
            context,
            Preferences.PREFERENCE_AUTH_VALIDATED_AT
        )
        val age = System.currentTimeMillis() - validatedAt
        val savedAuthData = Preferences.getString(context, Preferences.PREFERENCE_AUTH_DATA)
        return validatedAt > 0 &&
            age >= 0 &&
            age <= AUTH_VALIDATION_CACHE_TTL_MS &&
            savedAuthData.isNotBlank() &&
            Preferences.getString(
                context,
                Preferences.PREFERENCE_AUTH_VALIDATION_SIGNATURE
            ) == authValidationSignature()
    }

    private fun authValidationSignature(): String {
        val email = AccountProvider.getLoginEmail(context).orEmpty().lowercase()
        val token = AccountProvider.getLoginToken(context)
        // Enum hashCode() is identity-based and changes between process starts, so use the
        // stable name instead. Otherwise a saved cache can never match after a cold start.
        val tokenFingerprint = token?.let { (value, type) ->
            31 * value.hashCode() + type.name.hashCode()
        } ?: 0
        return "$email:$tokenFingerprint"
    }

    private fun recordAuthValidation() {
        Preferences.putLong(
            context,
            Preferences.PREFERENCE_AUTH_VALIDATED_AT,
            System.currentTimeMillis()
        )
        Preferences.putString(
            context,
            Preferences.PREFERENCE_AUTH_VALIDATION_SIGNATURE,
            authValidationSignature()
        )
    }

    private fun buildSavedAuthData() = viewModelScope.launch(Dispatchers.IO) {
        try {
            if (authProvider.isSavedAuthDataValid()) {
                recordAuthValidation()
                _authState.value = AuthState.Valid
            } else {
                // Generate and validate new auth
                when (AccountProvider.getAccountType(context)) {
                    AccountType.ANONYMOUS -> buildAnonymousAuthData()

                    AccountType.GOOGLE -> {
                        val email = AccountProvider.getLoginEmail(context)
                        val tokenPair = AccountProvider.getLoginToken(context)

                        if (email == null || tokenPair == null) {
                            throw Exception()
                        }

                        when (tokenPair.second) {
                            AuthHelper.Token.AAS -> {
                                buildGoogleAuthData(email, tokenPair.first, AuthHelper.Token.AAS)
                            }

                            AuthHelper.Token.AUTH -> {
                                _authState.value =
                                    AuthState.PendingAccountManager(email, tokenPair.first)
                            }
                        }
                    }
                }
            }
        } catch (exception: Exception) {
            val error = when (exception) {
                is UnknownHostException -> context.getString(R.string.title_no_network)
                is ConnectException -> context.getString(R.string.server_unreachable)
                else -> context.getString(R.string.bad_request)
            }
            _authState.value = AuthState.Failed(error)
        }
    }

    private suspend fun verifyAndSaveAuth(authData: AuthData, accountType: AccountType) {
        _authState.value = AuthState.Verifying
        if (authData.authToken.isNotEmpty() && authData.deviceConfigToken.isNotEmpty()) {
            authProvider.saveAuthData(authData)
            val tokenType =
                if (authData.aasToken.isBlank()) AuthHelper.Token.AUTH else AuthHelper.Token.AAS
            AccountProvider.login(
                context,
                authData.email,
                authData.aasToken.ifBlank {
                    authData.authToken
                },
                tokenType,
                accountType
            )
            // Record whether this Google session relies on microG's AccountManager so we
            // can warn the user if microG is later uninstalled.
            Preferences.putBoolean(
                context,
                Preferences.PREFERENCE_AUTH_VIA_MICROG,
                accountType == AccountType.GOOGLE &&
                    tokenType == AuthHelper.Token.AUTH &&
                    MicroGAuth.usesMicroG(context)
            )
            authProvider.persistAccount(
                authData = authData,
                accountType = accountType,
                authViaMicroG = Preferences.getBoolean(
                    context,
                    Preferences.PREFERENCE_AUTH_VIA_MICROG,
                    false
                ),
                makeDefault = true
            )
            _authState.value = AuthState.SignedIn
        } else {
            authProvider.removeAuthData(context)
            authProvider.logout()
            _authState.value =
                AuthState.Failed(context.getString(R.string.failed_to_generate_session))
        }
    }
}
