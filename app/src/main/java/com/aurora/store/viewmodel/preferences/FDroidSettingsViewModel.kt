/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.viewmodel.preferences

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.store.data.FDroidRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FDroidSettingsState(
    val enabled: Boolean = false,
    val repoUrl: String = FDroidRepository.DEFAULT_REPO_URL,
    val updatedAt: Long = 0L,
    val isRefreshing: Boolean = false,
    val reloadFailed: Boolean = false
)

@HiltViewModel
class FDroidSettingsViewModel @Inject constructor(
    private val repository: FDroidRepository
) : ViewModel() {

    private val reloadFailedFlow = MutableStateFlow(false)

    val state = combine(
        repository.enabled,
        repository.updatedAt,
        repository.isRefreshing,
        reloadFailedFlow
    ) { enabled, updatedAt, isRefreshing, reloadFailed ->
        FDroidSettingsState(
            enabled = enabled,
            repoUrl = repository.repoUrl,
            updatedAt = updatedAt,
            isRefreshing = isRefreshing,
            reloadFailed = reloadFailed
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FDroidSettingsState())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.loadCached() }
        }
    }

    fun setEnabled(enabled: Boolean) {
        repository.setEnabled(enabled)
        reloadFailedFlow.value = false
        if (!enabled) return

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.ensureLoaded()
                repository.refreshIfStale()
            }.onFailure {
                reloadFailedFlow.value = true
            }
        }
    }

    fun reload() {
        if (!repository.isEnabled) return
        reloadFailedFlow.value = false
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.refresh(force = true) }
                .onFailure { reloadFailedFlow.value = true }
        }
    }
}
