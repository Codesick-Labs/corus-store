/*
 * SPDX-FileCopyrightText: 2024 Aurora OSS
 * SPDX-FileCopyrightText: 2021 Rahul Kumar Patel <whyorean@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.viewmodel.subcategory

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.extensions.TAG
import com.aurora.gplayapi.data.models.StreamBundle
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.helpers.contracts.CategoryStreamContract
import com.aurora.gplayapi.helpers.contracts.StreamContract
import com.aurora.store.data.model.ViewState
import com.aurora.store.data.tv.CorusCategoryStreamHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel(assistedFactory = CategoryStreamViewModel.Factory::class)
class CategoryStreamViewModel @AssistedInject constructor(
    @Assisted val browseUrl: String,
    private val categoryStreamHelper: CorusCategoryStreamHelper
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(browseUrl: String): CategoryStreamViewModel
    }

    private val _viewState = MutableStateFlow<ViewState>(ViewState.Loading)
    val viewState: StateFlow<ViewState> = _viewState.asStateFlow()

    private val categoryStreamContract: CategoryStreamContract
        get() = categoryStreamHelper

    private var streamBundle = StreamBundle.EMPTY
    private val fetchMutex = Mutex()
    private var loadAllJob: Job? = null

    // Visited page markers prevent a malformed next-page token from looping forever.
    private val loadedClusterPages = ConcurrentHashMap.newKeySet<String>()
    private val loadedBundlePages = ConcurrentHashMap.newKeySet<String>()

    init {
        fetch()
    }

    /**
     * Load every page available for this category, not just the first page that
     * happens to fill the grid. Progressive [ViewState.Success] emissions keep the
     * screen usable while the remaining pages arrive.
     */
    fun fetch() {
        if (loadAllJob?.isActive == true) return
        loadAllJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                fetchMutex.withLock {
                    if (streamBundle.streamClusters.isEmpty()) {
                        streamBundle = categoryStreamContract.fetch(browseUrl)
                        publish()
                    }

                    while (true) {
                        val cluster = streamBundle.streamClusters.values.firstOrNull { candidate ->
                            candidate.hasNext() &&
                                loadedClusterPages.add(
                                    "cluster:${candidate.id}:${candidate.clusterNextPageUrl}"
                                )
                        }
                        if (cluster != null) {
                            val incoming = categoryStreamContract.nextStreamCluster(
                                cluster.id,
                                cluster.clusterNextPageUrl
                            )
                            val existing = streamBundle.streamClusters[cluster.id] ?: cluster
                            val merged = existing.copy(
                                clusterNextPageUrl = incoming.clusterNextPageUrl,
                                clusterAppList = (existing.clusterAppList + incoming.clusterAppList)
                                    .distinctBy { it.packageName }
                            )
                            streamBundle = streamBundle.copy(
                                streamClusters = streamBundle.streamClusters.toMutableMap().apply {
                                    this[cluster.id] = merged
                                }
                            )
                            publish()
                            continue
                        }

                        if (streamBundle.hasNext() &&
                            loadedBundlePages.add(
                                "bundle:${streamBundle.id}:${streamBundle.streamNextPageUrl}"
                            )
                        ) {
                            val incoming = categoryStreamContract.nextStreamBundle(
                                streamBundle.id,
                                StreamContract.Category.NONE,
                                streamBundle.streamNextPageUrl
                            )
                            mergeBundle(incoming)
                            continue
                        }

                        break
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load category bundle", e)
                _viewState.value = ViewState.Error(e.message)
            } finally {
                loadAllJob = null
            }
        }
    }

    /**
     * Kept for the existing grid callback. [fetch] already drains cluster and
     * bundle pages, so the request is deduplicated instead of racing the loader.
     */
    fun fetchNextCluster(streamCluster: StreamCluster) {
        fetch()
    }

    private fun mergeBundle(incoming: StreamBundle) {
        val mergedClusters = streamBundle.streamClusters.toMutableMap().apply {
            incoming.streamClusters.forEach { (id, incomingCluster) ->
                val existing = this[id]
                this[id] = if (existing == null) {
                    incomingCluster
                } else {
                    existing.copy(
                        clusterNextPageUrl = incomingCluster.clusterNextPageUrl,
                        clusterAppList = (existing.clusterAppList + incomingCluster.clusterAppList)
                            .distinctBy { it.packageName }
                    )
                }
            }
        }
        streamBundle = streamBundle.copy(
            streamClusters = mergedClusters,
            streamNextPageUrl = incoming.streamNextPageUrl
        )
        publish()
    }

    private fun publish() {
        _viewState.value = ViewState.Success(streamBundle)
    }
}
