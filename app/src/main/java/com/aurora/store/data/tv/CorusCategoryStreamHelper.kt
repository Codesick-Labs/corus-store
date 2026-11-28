/*
 * Corus Store native category stream helper.
 *
 * gplayapi's CategoryStreamHelper drops the main Payload whenever a response
 * also contains a prefetch Payload, and it throws away the stream next-page
 * URL. Play's category responses legitimately split the category across both
 * payloads, so Corus parses both and merges them before the UI sees the bundle.
 */

package com.aurora.store.data.tv

import com.aurora.gplayapi.BrowseResponse
import com.aurora.gplayapi.ResponseWrapper
import com.aurora.gplayapi.data.models.StreamBundle
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.helpers.CategoryStreamHelper
import com.aurora.gplayapi.helpers.contracts.CategoryStreamContract
import com.aurora.gplayapi.helpers.contracts.StreamContract
import com.aurora.gplayapi.network.IHttpClient
import com.aurora.store.data.providers.AuthProvider
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CorusCategoryStreamHelper @Inject constructor(
    authProvider: AuthProvider,
    httpClient: IHttpClient
) : CategoryStreamContract {

    private val httpClient = httpClient
    private val authData = authProvider.authData!!
    private val delegate = CategoryStreamHelper(authData).using(httpClient)

    override fun fetch(url: String): StreamBundle = fetchInternal(url, HashSet())

    private fun fetchInternal(url: String, visited: MutableSet<String>): StreamBundle {
        if (!visited.add(url)) return StreamBundle.EMPTY

        val headers = CorusHeaderProviderBridge.defaultHeaders(authData)
        val response = httpClient.get("https://android.clients.google.com/fdfe/$url", headers)
        if (!response.isSuccessful) {
            val detail = response.errorString.ifBlank { String(response.errorBytes) }
            throw IOException(
                "Category request failed (${response.code}): ${detail.ifBlank { "unknown error" }}"
            )
        }

        return parse(response.responseBytes, url, url.hashCode(), visited)
    }

    override fun nextStreamCluster(id: Int, nextPageUrl: String): StreamCluster =
        delegate.nextStreamCluster(id, nextPageUrl)

    override fun nextStreamBundle(
        id: Int,
        category: StreamContract.Category,
        nextPageToken: String
    ): StreamBundle = fetch(nextPageToken)

    private fun parse(
        bytes: ByteArray,
        sourceUrl: String,
        id: Int,
        visited: MutableSet<String>
    ): StreamBundle {
        val wrapper = ResponseWrapper.parseFrom(bytes)
        val bundles = mutableListOf<StreamBundle>()

        val mainPayload = wrapper.hasPayload()
        val mainList = mainPayload && wrapper.payload.hasListResponse()
        val prefetch = wrapper.hasPreFetch()
        val prefetchResponse = prefetch && wrapper.preFetch.hasResponse()
        val prefetchPayload = prefetchResponse && wrapper.preFetch.response.hasPayload()
        val prefetchList = prefetchPayload && wrapper.preFetch.response.payload.hasListResponse()

        if (mainList) {
            bundles += delegate.getStreamBundle(id, wrapper.payload.listResponse)
        }

        if (prefetchList) {
            bundles += delegate.getStreamBundle(id, wrapper.preFetch.response.payload.listResponse)
        }

        // Play can place the category contents link in either payload. Following only
        // the main one silently lost the second half of several category grids.
        if (mainPayload && wrapper.payload.hasBrowseResponse()) {
            bundles += followBrowse(wrapper.payload.browseResponse, sourceUrl, visited)
        }
        if (prefetchPayload && wrapper.preFetch.response.payload.hasBrowseResponse()) {
            bundles += followBrowse(
                wrapper.preFetch.response.payload.browseResponse,
                sourceUrl,
                visited
            )
        }

        return mergeBundles(id, bundles)
    }

    private fun followBrowse(
        browse: BrowseResponse,
        sourceUrl: String,
        visited: MutableSet<String>
    ): List<StreamBundle> {
        val contentsUrl = if (browse.hasContentsUrl()) browse.contentsUrl else null
        val tabUrl = if (browse.hasBrowseTab() && browse.browseTab.hasListUrl()) {
            browse.browseTab.listUrl
        } else {
            null
        }
        val followUrl = listOfNotNull(contentsUrl, tabUrl)
            .firstOrNull { it.isNotBlank() && it != sourceUrl && !visited.contains(it) }
        return if (followUrl != null) listOf(fetchInternal(followUrl, visited)) else emptyList()
    }

    private fun mergeBundles(id: Int, bundles: List<StreamBundle>): StreamBundle {
        if (bundles.isEmpty()) return StreamBundle.EMPTY

        val clusters = LinkedHashMap<Int, StreamCluster>()
        var title: String? = null
        var nextPageUrl: String? = null

        bundles.forEach { bundle ->
            if (title.isNullOrBlank()) title = bundle.streamTitle
            if (nextPageUrl.isNullOrBlank()) nextPageUrl = bundle.streamNextPageUrl

            bundle.streamClusters.forEach { (clusterId, incoming) ->
                val existing = clusters[clusterId]
                clusters[clusterId] = if (existing == null) {
                    incoming
                } else {
                    existing.copy(
                        clusterNextPageUrl = existing.clusterNextPageUrl.ifBlank {
                            incoming.clusterNextPageUrl
                        },
                        clusterAppList = (existing.clusterAppList + incoming.clusterAppList)
                            .distinctBy { it.packageName }
                    )
                }
            }
        }

        return StreamBundle(
            id,
            title.orEmpty(),
            nextPageUrl.orEmpty(),
            clusters
        )
    }
}
