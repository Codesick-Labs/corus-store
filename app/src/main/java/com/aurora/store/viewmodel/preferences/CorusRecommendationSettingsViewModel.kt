/*
 * Corus Store recommendation settings ViewModel.
 */

package com.aurora.store.viewmodel.preferences

import androidx.lifecycle.ViewModel
import com.aurora.store.data.recommendation.CorusUserSignalStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class CorusRecommendationSettingsViewModel @Inject constructor(
    private val signalStore: CorusUserSignalStore
) : ViewModel() {

    private val _enabled = MutableStateFlow(signalStore.isEnabled())
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    fun setEnabled(enabled: Boolean) {
        signalStore.setEnabled(enabled)
        _enabled.value = enabled
    }

    fun clearSignals() = signalStore.clear()
}
