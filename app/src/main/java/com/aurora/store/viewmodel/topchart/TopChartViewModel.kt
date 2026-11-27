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

package com.aurora.store.viewmodel.topchart

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.extensions.TAG
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.helpers.TopChartsHelper
import com.aurora.gplayapi.helpers.contracts.TopChartsContract
import com.aurora.store.TopChartStash
import com.aurora.store.data.model.ViewState
import com.aurora.store.data.tv.CorusCuratedPlayRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel
class TopChartViewModel @Inject constructor(
    private val topChartsHelper: TopChartsHelper,
    private val curatedPlayRepository: CorusCuratedPlayRepository
) : ViewModel() {

    val curatedApps = curatedPlayRepository.apps

    init {
        viewModelScope.launch(Dispatchers.IO) {
            curatedPlayRepository.load()
        }
    }

    private var stash: TopChartStash = mutableMapOf()
    private val loadingCharts =
        ConcurrentHashMap.newKeySet<Pair<TopChartsContract.Type, TopChartsContract.Chart>>()
    private val stashMutex = Mutex()

    private val _state = MutableStateFlow<ViewState>(ViewState.Loading)
    val state: StateFlow<ViewState> = _state.asStateFlow()

    private val topChartsContract: TopChartsContract
        get() = topChartsHelper

    fun getStreamCluster(type: TopChartsContract.Type, chart: TopChartsContract.Chart) {
        val requestKey = type to chart
        if (!loadingCharts.add(requestKey)) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val cached = stashMutex.withLock { targetCluster(type, chart) }
                if (cached.clusterAppList.isNotEmpty()) {
                    _state.value = ViewState.Success(cached)
                    return@launch
                }

                _state.value = ViewState.Loading
                val cluster = topChartsContract.getCluster(type.value, chart.value)
                val updated = stashMutex.withLock {
                    updateCluster(type, chart, cluster)
                    targetCluster(type, chart)
                }
                _state.value = ViewState.Success(updated)
            } catch (e: Exception) {
                _state.value = ViewState.Error(e.message)
            } finally {
                loadingCharts.remove(requestKey)
            }
        }
    }

    fun nextCluster(type: TopChartsContract.Type, chart: TopChartsContract.Chart) {
        val requestKey = type to chart
        if (!loadingCharts.add(requestKey)) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val target = stashMutex.withLock { targetCluster(type, chart) }
                if (target.hasNext()) {
                    val newCluster = topChartsContract.getNextStreamCluster(
                        target.id,
                        target.clusterNextPageUrl
                    )

                    val updated = stashMutex.withLock {
                        updateCluster(type, chart, newCluster)
                        targetCluster(type, chart)
                    }
                    _state.value = ViewState.Success(updated)
                }
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to load next top-chart page", exception)
            } finally {
                loadingCharts.remove(requestKey)
            }
        }
    }

    private fun updateCluster(
        type: TopChartsContract.Type,
        chart: TopChartsContract.Chart,
        newCluster: StreamCluster
    ) {
        val streamCluster = targetCluster(type, chart)
        val mergedCluster = if (streamCluster.clusterAppList.isEmpty()) {
            newCluster
        } else {
            streamCluster.copy(
                clusterNextPageUrl = newCluster.clusterNextPageUrl,
                clusterAppList = (streamCluster.clusterAppList + newCluster.clusterAppList)
                    .distinctBy { it.packageName }
            )
        }

        stash[type]?.set(chart, mergedCluster)
    }

    private fun targetCluster(
        type: TopChartsContract.Type,
        chart: TopChartsContract.Chart
    ): StreamCluster {
        val cluster = stash
            .getOrPut(type) { mutableMapOf() }
            .getOrPut(chart) { StreamCluster.EMPTY }
        return cluster
    }
}
