/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2021 Rahul Kumar Patel <whyorean@gmail.com>
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.viewmodel.search

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import com.aurora.extensions.TAG
import com.aurora.extensions.requiresGMS
import com.aurora.gplayapi.SearchSuggestEntry
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Category
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.exceptions.GooglePlayException
import com.aurora.gplayapi.helpers.CategoryHelper
import com.aurora.gplayapi.helpers.SearchHelper
import com.aurora.gplayapi.helpers.TopChartsHelper
import com.aurora.gplayapi.helpers.contracts.SearchContract
import com.aurora.gplayapi.helpers.contracts.TopChartsContract
import com.aurora.store.AuroraApp
import com.aurora.store.R
import com.aurora.store.data.FDroidRepository
import com.aurora.store.data.GitHubRepository
import com.aurora.store.data.PageResult
import com.aurora.store.data.event.AuthEvent
import com.aurora.store.data.mapper.FDroidAppMapper
import com.aurora.store.data.mapper.GitHubAppMapper
import com.aurora.store.data.model.AppKey
import com.aurora.store.data.model.CorusSearchApp
import com.aurora.store.data.model.CorusSearchCategory
import com.aurora.store.data.model.FDroidApp
import com.aurora.store.data.model.GitHubApp
import com.aurora.store.data.model.SearchFilter
import com.aurora.store.data.model.appSource
import com.aurora.store.data.paging.GenericPagingSource.Companion.manualPager
import com.aurora.store.data.providers.AuthProvider
import com.aurora.store.data.recommendation.CorusRecommendationRepository
import com.aurora.store.data.recommendation.CorusUserSignalStore
import com.aurora.store.data.tv.CorusCuratedPlayRepository
import com.aurora.store.data.tv.CorusTvCatalogPolicy
import com.aurora.store.data.tv.CorusTvMode
import com.aurora.store.util.Preferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@HiltViewModel
class SearchViewModel @Inject constructor(
    val authProvider: AuthProvider,
    private val searchHelper: SearchHelper,
    private val categoryHelper: CategoryHelper,
    private val topChartsHelper: TopChartsHelper,
    private val fdroidRepository: FDroidRepository,
    private val githubRepository: GitHubRepository,
    private val curatedPlayRepository: CorusCuratedPlayRepository,
    private val recommendationRepository: CorusRecommendationRepository,
    private val signalStore: CorusUserSignalStore,
    private val json: Json,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val contract: SearchContract
        get() = searchHelper

    private val _recentApps = MutableStateFlow<List<CorusSearchApp>>(emptyList())
    val recentApps = _recentApps.asStateFlow()

    private val _recommendedApps = MutableStateFlow<List<CorusSearchApp>>(emptyList())
    val recommendedApps = _recommendedApps.asStateFlow()

    private val _categories = MutableStateFlow<List<CorusSearchCategory>>(emptyList())
    val categories = _categories.asStateFlow()

    private var discoveryJob: Job? = null

    init {
        _categories.value = defaultSearchCategories()
        loadRecentApps()
        fetchDiscovery()
    }

    private val _suggestions = MutableStateFlow<List<SearchSuggestEntry>>(emptyList())
    val suggestions = _suggestions.asStateFlow()
    private var suggestionsJob: Job? = null

    private val searchFilter = MutableStateFlow(SearchFilter())
    private val _apps = MutableStateFlow<PagingData<App>>(PagingData.empty())
    private var searchJob: Job? = null

    private val _fdroidResults = MutableStateFlow<List<App>>(emptyList())
    val fdroidResults = _fdroidResults.asStateFlow()
    private var fdroidJob: Job? = null
    private var fdroidCandidates: List<FDroidApp> = emptyList()
    private val _githubResults = MutableStateFlow<List<App>>(emptyList())
    val githubResults = _githubResults.asStateFlow()
    private var githubJob: Job? = null
    private var githubCandidates: List<GitHubApp> = emptyList()
    private val playPackageNames = ConcurrentHashMap.newKeySet<String>()

    private fun isGameApp(app: App): Boolean =
        app.categoryName.orEmpty().contains("game", ignoreCase = true) ||
            app.tags.any { it.name.orEmpty().contains("game", ignoreCase = true) }

    private fun matchesSearchFilter(app: App, filter: SearchFilter): Boolean = when {
        filter.noAds && app.containsAds -> false
        filter.isFree && !app.isFree -> false
        filter.noGMS && app.requiresGMS() -> false
        app.rating.average < filter.minRating -> false
        app.installs < filter.minInstalls -> false
        filter.onlyApps && isGameApp(app) -> false
        filter.onlyGames && !isGameApp(app) -> false
        filter.gamepadSupported && !CorusTvCatalogPolicy.hasControllerSupport(app) -> false
        else -> true
    }

    private fun publishFdroidResults() {
        val filter = searchFilter.value
        _fdroidResults.value = fdroidCandidates
            .filterNot { it.packageName in playPackageNames }
            .map(FDroidAppMapper::toApp)
            .filter { matchesSearchFilter(it, filter) }
    }

    private fun publishGithubResults() {
        val filter = searchFilter.value
        val fdroidPackages = fdroidCandidates.map { it.packageName }.toSet()
        _githubResults.value = githubCandidates
            .filterNot { it.packageName in playPackageNames || it.packageName in fdroidPackages }
            .map(GitHubAppMapper::toApp)
            .filter { matchesSearchFilter(it, filter) }
    }

    val apps = combine(searchFilter, _apps) { filter, pagingData ->
        pagingData.filter { app -> matchesSearchFilter(app, filter) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), PagingData.empty())

    fun filterResults(filter: SearchFilter) {
        searchFilter.value = filter
        publishFdroidResults()
        publishGithubResults()
    }

    fun recordRecentApp(app: App) {
        recordRecentApps(listOf(app))
    }

    fun recordRecentApp(app: CorusSearchApp) {
        saveRecentApps(listOf(app) + _recentApps.value)
    }

    private fun recordRecentApps(apps: List<App>) {
        if (apps.isEmpty()) return
        saveRecentApps(apps.map(::toSearchApp) + _recentApps.value)
    }

    private fun saveRecentApps(apps: List<CorusSearchApp>) {
        val updated = apps.distinctBy { AppKey(it.packageName, it.source).value }
            .take(RECENT_LIMIT)
        _recentApps.value = updated
        Preferences.putString(
            context,
            Preferences.PREFERENCE_RECENT_SEARCH_APPS,
            json.encodeToString(updated)
        )
    }

    private fun loadRecentApps() {
        try {
            val stored = Preferences.getString(context, Preferences.PREFERENCE_RECENT_SEARCH_APPS)
            if (stored.isNotBlank()) {
                _recentApps.value = json.decodeFromString<List<CorusSearchApp>>(stored)
                    .distinctBy { AppKey(it.packageName, it.source).value }
                    .take(RECENT_LIMIT)
            }
        } catch (exception: Exception) {
            Log.w(TAG, "Failed to load recent search apps", exception)
            _recentApps.value = emptyList()
        }
    }

    private fun toSearchApp(app: App) = CorusSearchApp(
        packageName = app.packageName,
        title = app.displayName.takeIf { it.isNotBlank() } ?: app.packageName,
        subtitle = app.developerName.takeIf { it.isNotBlank() } ?: app.categoryName,
        thumbnailUrl = CorusTvCatalogPolicy.thumbnailUrl(app),
        iconUrl = app.iconArtwork.url.takeIf { it.isNotBlank() },
        source = app.appSource()
    )

    private fun fetchDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = viewModelScope.launch(Dispatchers.IO) {
            launch { fetchRecommendations() }
            launch { fetchCategories() }
        }
    }

    private suspend fun fetchRecommendations() {
        try {
            curatedPlayRepository.load()
            val cluster = topChartsHelper.getCluster(
                TopChartsContract.Type.APPLICATION.value,
                TopChartsContract.Chart.TOP_SELLING_FREE.value
            )
            _recommendedApps.value = CorusTvCatalogPolicy
                .filterApps(
                    cluster.clusterAppList + curatedPlayRepository.apps.value,
                    CorusTvMode.APPS
                )
                .take(RECOMMENDED_LIMIT)
                .map(::toSearchApp)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: GooglePlayException.AuthException) {
            Log.w(TAG, "Recommendations returned ${exception.code}, redirecting to Splash")
            AuroraApp.events.send(AuthEvent.SessionExpired())
        } catch (exception: Exception) {
            Log.w(TAG, "Failed to load recommended apps", exception)
        }
    }

    private suspend fun fetchCategories() {
        try {
            val appCategories = categoryHelper.getAllCategories(Category.Type.APPLICATION)
            val gameCategories = categoryHelper.getAllCategories(Category.Type.GAME)
            _categories.value = buildSearchCategories(appCategories, gameCategories)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: GooglePlayException.AuthException) {
            Log.w(TAG, "Categories returned ${exception.code}, redirecting to Splash")
            AuroraApp.events.send(AuthEvent.SessionExpired())
        } catch (exception: Exception) {
            Log.w(TAG, "Failed to load search categories", exception)
        }
    }

    private fun defaultSearchCategories(): List<CorusSearchCategory> = CATEGORY_SPECS.map { spec ->
        CorusSearchCategory(
            title = context.getString(spec.labelRes),
            subtitle = context.getString(spec.type.subtitleRes()),
            imageUrl = null,
            iconRes = spec.iconRes,
            category = null
        )
    }

    private fun buildSearchCategories(
        appCategories: List<Category>,
        gameCategories: List<Category>
    ): List<CorusSearchCategory> {
        val usedTitles = mutableSetOf<String>()
        val categories = CATEGORY_SPECS.map { spec ->
            val preferred = when (spec.type) {
                Category.Type.GAME -> gameCategories + appCategories
                else -> appCategories + gameCategories
            }
            val match = preferred.firstOrNull { category ->
                category.title.matchesAlias(spec.aliases) &&
                    category.title.lowercase() !in usedTitles
            }
            if (match != null) usedTitles += match.title.lowercase()
            CorusSearchCategory(
                title = context.getString(spec.labelRes),
                subtitle = context.getString((match?.type ?: spec.type).subtitleRes()),
                imageUrl = match?.imageUrl?.takeIf { it.isNotBlank() },
                iconRes = spec.iconRes,
                category = match
            )
        }.toMutableList()

        if (categories.size < CATEGORY_LIMIT) {
            (appCategories + gameCategories)
                .filter { it.imageUrl.isNotBlank() && it.title.lowercase() !in usedTitles }
                .take(CATEGORY_LIMIT - categories.size)
                .forEach { category ->
                    usedTitles += category.title.lowercase()
                    categories += CorusSearchCategory(
                        title = category.title,
                        subtitle = context.getString(category.type.subtitleRes()),
                        imageUrl = category.imageUrl,
                        iconRes = if (category.type == Category.Type.GAME) {
                            R.drawable.ic_category_games
                        } else {
                            R.drawable.ic_apps
                        },
                        category = category
                    )
                }
        }
        return categories.take(CATEGORY_LIMIT)
    }

    private fun String.matchesAlias(aliases: List<String>): Boolean {
        val normalized = lowercase()
        return aliases.any { alias ->
            normalized == alias || normalized.contains(alias)
        }
    }

    private fun Category.Type.subtitleRes(): Int = when (this) {
        Category.Type.GAME -> R.string.title_games
        else -> R.string.title_apps
    }

    fun search(query: String) {
        val normalizedQuery = query.trim()
        searchJob?.cancel()
        fdroidJob?.cancel()
        githubJob?.cancel()
        _apps.value = PagingData.empty()
        _fdroidResults.value = emptyList()
        _githubResults.value = emptyList()
        fdroidCandidates = emptyList()
        githubCandidates = emptyList()
        playPackageNames.clear()
        if (normalizedQuery.isBlank()) return

        signalStore.recordQuery(normalizedQuery)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val ranked = recommendationRepository
                    .rows(CorusTvMode.APPS, normalizedQuery)
                    .searched
                    .distinctBy { it.packageName }
                    .take(RECOMMENDED_LIMIT)
                    .map(::toSearchApp)
                _recommendedApps.value = ranked
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                // An empty strip is better than unrelated "because you searched" cards.
                _recommendedApps.value = emptyList()
            }
        }

        fdroidJob = viewModelScope.launch(Dispatchers.IO) {
            fdroidRepository.ensureLoaded()
            fdroidCandidates = fdroidRepository.apps(query = normalizedQuery)
            publishFdroidResults()
            publishGithubResults()
        }
        githubJob = viewModelScope.launch(Dispatchers.IO) {
            githubRepository.ensureLoaded()
            githubCandidates = githubRepository.apps(query = normalizedQuery)
            publishGithubResults()
        }

        var nextBundleUrl: String? = null
        val nextStreamUrls = mutableSetOf<String>()

        fun Collection<StreamCluster>.flatClusters(): List<App> = this.flatMap { streamCluster ->
            if (streamCluster.hasNext()) {
                nextStreamUrls.add(streamCluster.clusterNextPageUrl)
            }
            streamCluster.clusterAppList.also { foundApps ->
                foundApps.forEach { playPackageNames.add(it.packageName) }
            }
        }.distinctBy { app -> app.packageName }

        suspend fun fetchPage(page: Int): List<App> = try {
            when (page) {
                1 -> {
                    curatedPlayRepository.load()
                    val playApps = contract.searchResults(normalizedQuery)
                        .also { nextBundleUrl = it.streamNextPageUrl }
                        .streamClusters.values
                        .flatClusters()
                    val curatedApps = curatedPlayRepository.matching(normalizedQuery)
                    playPackageNames.addAll(curatedApps.map { it.packageName })
                    val foundApps = (curatedApps + playApps).distinctBy { it.packageName }
                    if (normalizedQuery.startsWith("pub:")) {
                        foundApps
                    } else {
                        val eligible = CorusTvCatalogPolicy.filterApps(
                            foundApps,
                            CorusTvMode.ANY
                        )
                        eligible.ifEmpty { foundApps }
                    }
                }

                else -> {
                    when {
                        nextStreamUrls.isNotEmpty() -> {
                            nextStreamUrls.map { nextPageStreamUrl ->
                                contract.nextStreamCluster(normalizedQuery, nextPageStreamUrl)
                            }.also { nextStreamUrls.clear() }.flatClusters()
                        }

                        !nextBundleUrl.isNullOrBlank() -> {
                            contract.nextStreamBundle(normalizedQuery, nextBundleUrl!!)
                                .also { nextBundleUrl = it.streamNextPageUrl }
                                .streamClusters.values
                                .flatClusters()
                        }

                        else -> emptyList()
                    }
                }
            }
        } catch (exception: GooglePlayException.AuthException) {
            Log.w(TAG, "Search returned ${exception.code}, redirecting to Splash")
            AuroraApp.events.send(AuthEvent.SessionExpired())
            nextBundleUrl = null
            nextStreamUrls.clear()
            emptyList()
        }

        manualPager { page ->
            var requestPage = page
            var items: List<App>
            var eligibleItems: List<App>
            var hasMore: Boolean
            var skippedEmptyPages = 0
            do {
                items = fetchPage(requestPage)
                publishFdroidResults()
                publishGithubResults()
                eligibleItems = items.distinctBy { it.packageName }
                hasMore = nextStreamUrls.isNotEmpty() || !nextBundleUrl.isNullOrBlank()
                if (eligibleItems.isNotEmpty() || !hasMore) break
                requestPage += 1
                skippedEmptyPages += 1
            } while (skippedEmptyPages < 8)

            PageResult(
                items = eligibleItems,
                hasMore = hasMore
            )
        }.flow.distinctUntilChanged()
            .cachedIn(viewModelScope)
            .onEach { _apps.value = it }
            .launchIn(viewModelScope).also { searchJob = it }
    }

    fun fetchSuggestions(query: String) {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isBlank()) {
            suggestionsJob?.cancel()
            _suggestions.value = emptyList()
            return
        }
        suggestionsJob?.cancel()
        suggestionsJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                _suggestions.value = contract.searchSuggestions(normalizedQuery)
                    .filter { it.title.isNotBlank() }
                    .distinctBy { it.title.lowercase() }
                    .take(5)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.w(TAG, "Search suggestions failed", exception)
                _suggestions.value = emptyList()
            }
        }
    }

    companion object {
        private const val RECENT_LIMIT = 8
        private const val RECOMMENDED_LIMIT = 4
        private const val CATEGORY_LIMIT = 6

        private data class CategorySpec(
            val labelRes: Int,
            val aliases: List<String>,
            val type: Category.Type,
            val iconRes: Int
        )

        private val CATEGORY_SPECS = listOf(
            CategorySpec(
                labelRes = R.string.corus_streaming_video,
                aliases = listOf(
                    "entertainment",
                    "video players",
                    "video players & editors",
                    "movies & tv",
                    "streaming",
                    "video"
                ),
                type = Category.Type.APPLICATION,
                iconRes = R.drawable.ic_category_video
            ),
            CategorySpec(
                labelRes = R.string.corus_action_arcade,
                aliases = listOf("action & adventure", "action", "adventure", "arcade"),
                type = Category.Type.GAME,
                iconRes = R.drawable.ic_category_games
            ),
            CategorySpec(
                labelRes = R.string.corus_racing_sports,
                aliases = listOf("racing", "sports"),
                type = Category.Type.GAME,
                iconRes = R.drawable.ic_category_racing
            ),
            CategorySpec(
                labelRes = R.string.corus_music_podcasts,
                aliases = listOf("music & audio", "music and audio", "music", "audio", "podcasts"),
                type = Category.Type.APPLICATION,
                iconRes = R.drawable.ic_category_music
            ),
            CategorySpec(
                labelRes = R.string.corus_family_kids,
                aliases = listOf("family & kids", "family", "kids", "education"),
                type = Category.Type.GAME,
                iconRes = R.drawable.ic_category_family
            ),
            CategorySpec(
                labelRes = R.string.corus_tools_utilities,
                aliases = listOf("tools & utilities", "tools", "utilities"),
                type = Category.Type.APPLICATION,
                iconRes = R.drawable.ic_category_tools
            )
        )
    }
}
