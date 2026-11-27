/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.viewmodel.preferences

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.store.data.GitHubRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GitHubSettingsState(
    val enabled: Boolean = false,
    val catalogUrl: String = GitHubRepository.DEFAULT_CATALOG_URL,
    val updatedAt: Long = 0L,
    val isRefreshing: Boolean = false,
    val reloadFailed: Boolean = false
)

@HiltViewModel
class GitHubSettingsViewModel @Inject constructor(
    private val repository: GitHubRepository
) : ViewModel() {

    private val reloadFailedState = MutableStateFlow(false)

    val state = combine(
        repository.enabled,
        repository.updatedAt,
        repository.isRefreshing,
        reloadFailedState
    ) { enabled, updatedAt, isRefreshing, reloadFailed ->
        GitHubSettingsState(
            enabled = enabled,
            catalogUrl = repository.catalogUrl,
            updatedAt = updatedAt,
            isRefreshing = isRefreshing,
            reloadFailed = reloadFailed
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GitHubSettingsState())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.loadCached() }
        }
    }

    fun setEnabled(enabled: Boolean) {
        repository.setEnabled(enabled)
        reloadFailedState.value = false
        if (!enabled) return

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.ensureLoaded()
                repository.refreshIfStale()
            }.onFailure {
                reloadFailedState.value = true
            }
        }
    }

    fun reload() {
        if (!repository.isEnabled) return
        reloadFailedState.value = false
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.refresh(force = true) }
                .onFailure { reloadFailedState.value = true }
        }
    }
}
