/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.viewmodel.accounts

import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.extensions.TAG
import com.aurora.gplayapi.helpers.AuthHelper
import com.aurora.store.data.AccountRepository
import com.aurora.store.data.model.AccountType
import com.aurora.store.data.providers.AuthProvider
import com.aurora.store.data.providers.GoogleAccountTokenProvider
import com.aurora.store.data.room.account.Account
import com.aurora.store.util.SignInError
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AccountsViewModel @Inject constructor(
    val authProvider: AuthProvider,
    private val accountRepository: AccountRepository,
    private val tokenProvider: GoogleAccountTokenProvider
) : ViewModel() {

    val accounts = accountRepository.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Emits true when the default switched (caller should restart), false on failure. */
    private val _switched = MutableSharedFlow<Boolean>()
    val switched = _switched.asSharedFlow()

    /** Post-removal navigation signal for the screen. */
    enum class RemoveResult { RESTART, LOGGED_OUT }

    private val _removeResult = MutableSharedFlow<RemoveResult>()
    val removeResult = _removeResult.asSharedFlow()

    /** Outcome of an account add. SIGNED_IN means the new account is now the active session. */
    sealed interface AddResult {
        data object ADDED : AddResult
        data object SIGNED_IN : AddResult
        data class FAILED(val reason: FailureReason = FailureReason.GENERIC) : AddResult

        enum class FailureReason { GENERIC, UNREGISTERED_ON_API_CONSOLE }
    }

    private val _addResult = MutableSharedFlow<AddResult>()
    val addResult = _addResult.asSharedFlow()

    /** Number of accounts that failed to refresh in the last refresh-all (0 = all succeeded). */
    private val _refreshResult = MutableSharedFlow<Int>()
    val refreshResult = _refreshResult.asSharedFlow()

    /** Refreshes the session/token for every account; the default's prefs mirror is re-synced. */
    fun refreshAll(activity: Activity?) {
        viewModelScope.launch(Dispatchers.IO) {
            val all = accountRepository.getAll()
            val failures = all.count { authProvider.refresh(it.id, activity).isFailure }
            authProvider.syncDefaultToPrefs()
            _refreshResult.emit(failures)
        }
    }

    fun setDefault(account: Account) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = authProvider.setDefaultAccount(account.id).isSuccess
            _switched.emit(ok)
        }
    }

    fun remove(account: Account) {
        viewModelScope.launch(Dispatchers.IO) {
            val wasDefault = account.isDefault
            accountRepository.removeAccount(account.id)
            // Keep the legacy login gate / refresh prefs in sync with the new DB default (or clear
            // them when nothing is left) — otherwise removing the active account doesn't log out.
            authProvider.syncDefaultToPrefs()
            when {
                accountRepository.getDefault() == null -> _removeResult.emit(
                    RemoveResult.LOGGED_OUT
                )
                wasDefault -> _removeResult.emit(RemoveResult.RESTART)
                else -> Unit
            }
        }
    }

    /** Adds an anonymous account (non-default) so it can be used without making it active. */
    fun addAnonymousAccount() {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val authData = authProvider.buildAnonymousAuthData().getOrThrow()
                authProvider.persistAccount(
                    authData = authData,
                    accountType = AccountType.ANONYMOUS,
                    authViaMicroG = false,
                    makeDefault = false
                )
            }.fold(
                onSuccess = { AddResult.ADDED },
                onFailure = { exception ->
                    Log.e(TAG, "Failed to add anonymous account", exception)
                    AddResult.FAILED()
                }
            )
            _addResult.emit(result)
        }
    }

    /** Google accounts present on-device (microG, stock GMS or GSF) that aren't already added. */
    suspend fun discoverableEmails(): List<String> {
        val existing = accountRepository.getAll().map { it.email.lowercase() }.toSet()
        return tokenProvider.systemGoogleAccountEmails().filter { it.lowercase() !in existing }
    }

    /**
     * Adds a device Google account by minting an AUTH token and makes it the active session.
     * Without makeDefault the row appears in Account Manager but the app keeps the old session,
     * which looks like "account added but not signed in".
     */
    fun addSystemAccount(email: String, activity: Activity?) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val token = tokenProvider.fetchAuthToken(email = email, activity = activity)
                val authData = authProvider
                    .buildGoogleAuthData(email, token, AuthHelper.Token.AUTH)
                    .getOrThrow()
                require(authData.authToken.isNotBlank() && authData.deviceConfigToken.isNotBlank())
                authProvider.persistAccount(
                    authData = authData,
                    accountType = AccountType.GOOGLE,
                    authViaMicroG = tokenProvider.usesMicroG(),
                    makeDefault = true
                )
            }.fold(
                onSuccess = { AddResult.SIGNED_IN },
                onFailure = { exception ->
                    Log.e(TAG, "Failed to sign in device account $email", exception)
                    val reason = if (SignInError.isUnregisteredOnApiConsole(exception)) {
                        AddResult.FailureReason.UNREGISTERED_ON_API_CONSOLE
                    } else {
                        AddResult.FailureReason.GENERIC
                    }
                    AddResult.FAILED(reason)
                }
            )
            _addResult.emit(result)
        }
    }
}
