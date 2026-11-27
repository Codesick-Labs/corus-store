/*
 * Corus Store recommendation ViewModel.
 */

package com.aurora.store.viewmodel.recommendation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.store.data.recommendation.CorusRecommendationRepository
import com.aurora.store.data.recommendation.CorusRecommendationRows
import com.aurora.store.data.tv.CorusTvMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class CorusRecommendationViewModel @Inject constructor(
    private val repository: CorusRecommendationRepository
) : ViewModel() {

    private val _rows = MutableStateFlow(CorusRecommendationRows())
    val rows: StateFlow<CorusRecommendationRows> = _rows.asStateFlow()

    private var loadedMode: CorusTvMode? = null

    fun refresh(mode: CorusTvMode = CorusTvMode.APPS) {
        if (loadedMode == mode) return
        loadedMode = mode
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _rows.value = repository.rows(mode)
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _rows.value = CorusRecommendationRows()
            }
        }
    }
}
