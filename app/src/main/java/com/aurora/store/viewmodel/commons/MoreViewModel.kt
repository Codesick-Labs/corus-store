/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.viewmodel.commons

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.gplayapi.data.models.AuthData
import com.aurora.store.data.AccountRepository
import com.aurora.store.data.model.Installer
import com.aurora.store.data.model.NetworkStatus
import com.aurora.store.data.providers.NetworkProvider
import com.aurora.store.data.room.account.Account
import com.aurora.store.util.Preferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json

@HiltViewModel
class MoreViewModel @Inject constructor(
    accountRepository: AccountRepository,
    networkProvider: NetworkProvider,
    @ApplicationContext private val context: Context,
    private val json: Json
) : ViewModel() {

    data class AccountPresentation(
        val isAnonymous: Boolean,
        val displayName: String?,
        val email: String,
        val avatarUrl: String?
    )

    data class SetupPresentation(
        val installer: Installer,
        val networkAvailable: Boolean,
        val themeStyle: Int
    )

    val accountPresentation = accountRepository.defaultAccount
        .map { account -> account.toPresentation() }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            anonymousPresentation
        )

    val setupPresentation = networkProvider.status
        .map { status -> readSetup(status == NetworkStatus.AVAILABLE) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            readSetup(false)
        )

    private fun readSetup(networkAvailable: Boolean): SetupPresentation {
        val installerIndex = Preferences.getInteger(context, Preferences.PREFERENCE_INSTALLER_ID)
        val themeStyle = Preferences.getInteger(context, Preferences.PREFERENCE_THEME_STYLE)
        return SetupPresentation(
            installer = Installer.entries.getOrElse(installerIndex) { Installer.SESSION },
            networkAvailable = networkAvailable,
            themeStyle = themeStyle.coerceIn(0, 2)
        )
    }

    private fun Account?.toPresentation(): AccountPresentation {
        if (this == null) return anonymousPresentation
        val profile = authDataJson?.takeIf { it.isNotBlank() }?.let { encoded ->
            runCatching { json.decodeFromString<AuthData>(encoded).userProfile }.getOrNull()
        }
        return AccountPresentation(
            isAnonymous = isAnonymous,
            displayName = displayName?.takeIf { it.isNotBlank() }
                ?: profile?.name?.takeIf { it.isNotBlank() },
            email = email.ifBlank { profile?.email.orEmpty() },
            avatarUrl = profilePicUrl?.takeIf { it.isNotBlank() }
                ?: profile?.artwork?.url?.takeIf { it.isNotBlank() }
        )
    }

    private companion object {
        val anonymousPresentation = AccountPresentation(
            isAnonymous = true,
            displayName = null,
            email = "",
            avatarUrl = null
        )
    }
}
