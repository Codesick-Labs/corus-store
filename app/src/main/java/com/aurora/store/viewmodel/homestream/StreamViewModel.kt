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

package com.aurora.store.viewmodel.homestream

import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.extensions.TAG
import com.aurora.gplayapi.data.models.StreamBundle
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.helpers.StreamHelper
import com.aurora.gplayapi.helpers.contracts.StreamContract
import com.aurora.store.HomeStash
import com.aurora.store.data.model.ViewState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel
class StreamViewModel @Inject constructor(
    private val streamHelper: StreamHelper
) : ViewModel() {

    val liveData: MutableLiveData<ViewState> = MutableLiveData()

    private val stash: HomeStash = mutableMapOf()

    private val streamContract: StreamContract
        get() = streamHelper

    // Mutex to protect stash access for thread safety
    private val stashMutex = Mutex()
    private val loadingBundles = ConcurrentHashMap.newKeySet<StreamContract.Category>()
    private val loadingClusters = ConcurrentHashMap.newKeySet<Pair<StreamContract.Category, Int>>()

    fun getStreamBundle(category: StreamContract.Category, type: StreamContract.Type) {
        observe(category, type)
    }

    fun observe(category: StreamContract.Category, type: StreamContract.Type) {
        if (!loadingBundles.add(category)) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val initialBundle = stashMutex.withLock { targetBundle(category) }
                if (initialBundle.hasCluster()) {
                    liveData.postValue(ViewState.Success(stashMutex.withLock { stash.toMap() }))
                }

                if (initialBundle.hasCluster() && !initialBundle.hasNext()) {
                    Log.i(TAG, "End of Bundle")
                    return@launch
                }

                // Keep network latency out of the stash lock so Apps and Games can fetch in parallel.
                val fetchedBundle = if (initialBundle.hasCluster()) {
                    streamContract.nextStreamBundle(
                        initialBundle.id,
                        category,
                        initialBundle.streamNextPageUrl
                    )
                } else {
                    streamContract.fetch(type, category)
                }
                val updatedState = stashMutex.withLock {
                    val currentBundle = targetBundle(category)
                    val mergedClusters = currentBundle.streamClusters.toMutableMap().apply {
                        fetchedBundle.streamClusters.forEach { (id, incoming) ->
                            val existing = this[id]
                            this[id] = if (existing == null) {
                                incoming
                            } else {
                                existing.copy(
                                    clusterNextPageUrl = incoming.clusterNextPageUrl,
                                    clusterAppList = (
                                        existing.clusterAppList +
                                            incoming.clusterAppList
                                        )
                                        .distinctBy { it.packageName }
                                )
                            }
                        }
                    }
                    stash[category] = currentBundle.copy(
                        streamClusters = mergedClusters,
                        streamNextPageUrl = fetchedBundle.streamNextPageUrl
                    )
                    ViewState.Success(stash.toMap())
                }
                liveData.postValue(updatedState)
            } catch (e: Exception) {
                liveData.postValue(ViewState.Error(e.message))
            } finally {
                loadingBundles.remove(category)
            }
        }
    }

    fun observeCluster(category: StreamContract.Category, streamCluster: StreamCluster) {
        val requestKey = category to streamCluster.id
        if (!streamCluster.hasNext() || !loadingClusters.add(requestKey)) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val newCluster = streamContract.nextStreamCluster(
                    streamCluster.id,
                    streamCluster.clusterNextPageUrl
                )
                val updatedState = stashMutex.withLock {
                    updateCluster(category, streamCluster.id, newCluster)
                    ViewState.Success(stash.toMap())
                }
                liveData.postValue(updatedState)
            } catch (e: Exception) {
                liveData.postValue(ViewState.Error(e.message))
            } finally {
                loadingClusters.remove(requestKey)
            }
        }
    }

    private fun updateCluster(
        category: StreamContract.Category,
        clusterID: Int,
        newCluster: StreamCluster
    ) {
        val bundle = stash[category] ?: return
        val oldCluster = bundle.streamClusters[clusterID] ?: return

        val mergedCluster = oldCluster.copy(
            clusterNextPageUrl = newCluster.clusterNextPageUrl,
            clusterAppList = (oldCluster.clusterAppList + newCluster.clusterAppList)
                .distinctBy { it.packageName }
        )

        val updatedClusters = bundle.streamClusters.toMutableMap().apply {
            this[clusterID] = mergedCluster
        }

        stash[category] = bundle.copy(streamClusters = updatedClusters)
    }

    private fun targetBundle(category: StreamContract.Category): StreamBundle =
        stash.getOrPut(category) {
            StreamBundle(id = category.value.hashCode())
        }
}
