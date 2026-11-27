/*
 * Corus Store TV frontend — exact Corus Home & Discover screen.
 */

package com.aurora.store.compose.ui.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Category
import com.aurora.gplayapi.data.models.StreamBundle
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.helpers.contracts.StreamContract
import com.aurora.gplayapi.helpers.contracts.TopChartsContract
import com.aurora.store.CategoryStash
import com.aurora.store.HomeStash
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusCategoryChip
import com.aurora.store.compose.composable.CorusSectionWithAction
import com.aurora.store.compose.composable.CorusTvAppGrid
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.ShimmerCarouselSection
import com.aurora.store.compose.ui.recommendation.CorusRecommendationSection
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.model.ViewState
import com.aurora.store.data.tv.CorusTvCatalogPolicy
import com.aurora.store.data.tv.CorusTvMode
import com.aurora.store.viewmodel.category.CategoryViewModel
import com.aurora.store.viewmodel.homestream.StreamViewModel
import com.aurora.store.viewmodel.recommendation.CorusRecommendationViewModel
import com.aurora.store.viewmodel.topchart.TopChartViewModel

private data class HomeCluster(val apps: List<App>, val anchor: StreamCluster? = null)

/**
 * Picks TV-eligible Play apps across all stream clusters instead of trusting the
 * first cluster to be TV-safe. This lets utilities, tools, file managers and
 * video players appear in the Home row alongside media apps.
 */
private fun tvAppsIn(
    bundle: StreamBundle?,
    mode: CorusTvMode,
    limit: Int = 8,
    extraCluster: StreamCluster? = null,
    extraApps: List<App> = emptyList()
): HomeCluster {
    val clusters = bundle?.streamClusters?.values.orEmpty().toList()
    val allApps = (
        extraApps +
            clusters.flatMap { it.clusterAppList } +
            extraCluster?.clusterAppList.orEmpty()
        )
        .distinctBy { it.packageName }
    val selected = allApps
        .filter { CorusTvCatalogPolicy.isSupported(it, mode) }
        .distinctBy { it.packageName }
        .take(limit)
        .toMutableList()

    // Play's TV HOME collection is small for this device profile. Keep the strict
    // TV-supported apps first, then backfill with safe catalog entries so the row
    // does not collapse to a single card. This stays Play-sourced; no F-Droid
    // entries are mixed into Home.
    if (selected.size < limit) {
        allApps
            .filter { CorusTvCatalogPolicy.isCatalogFallback(it, mode) }
            .distinctBy { it.packageName }
            .filterNot { app -> selected.any { it.packageName == app.packageName } }
            .take(limit - selected.size)
            .let(selected::addAll)
    }

    val apps = selected.toList()
    val visiblePackages = apps.map { it.packageName }.toSet()
    val anchor = clusters.firstOrNull { cluster ->
        cluster.clusterAppList.any { it.packageName in visiblePackages }
    } ?: extraCluster?.takeIf { cluster ->
        cluster.clusterAppList.any { it.packageName in visiblePackages }
    } ?: clusters.firstOrNull { it.hasNext() }
    return HomeCluster(apps = apps, anchor = anchor)
}

private fun categoryFor(categories: List<Category>, label: String): Category? {
    val needle = label.lowercase()
    return categories.firstOrNull { category ->
        val title = category.title.lowercase()
        when {
            needle.contains("stream") -> title.contains("video") ||
                title.contains("entertainment") ||
                title.contains("stream")
            needle.contains("gamepad") -> title.contains("game") ||
                title.contains("arcade") ||
                title.contains("action")
            needle.contains("music") -> title.contains("music") ||
                title.contains("audio") ||
                title.contains("podcast")
            needle.contains("family") -> title.contains("family") || title.contains("kids")
            needle.contains("util") -> listOf(
                "tool", "utility", "utilities", "file", "player", "media",
                "launcher", "personalization", "browser", "network", "cast",
                "productivity", "backup", "cloud"
            ).any(title::contains)
            else -> title == needle
        }
    }
}

@Composable
internal fun HomeDiscoverContent(
    streamViewModel: StreamViewModel,
    categoryViewModel: CategoryViewModel,
    appChartViewModel: TopChartViewModel,
    gameChartViewModel: TopChartViewModel,
    recommendationViewModel: CorusRecommendationViewModel = hiltViewModel(key = "recommendation_home"),
    favourites: List<App> = emptyList(),
    onAppClick: (App) -> Unit,
    onHeaderClick: (StreamCluster) -> Unit,
    onCategoryClick: (Category) -> Unit,
    onFavouritesClick: () -> Unit = {}
) {
    val appsCategory = StreamContract.Category.APPLICATION
    val gamesCategory = StreamContract.Category.GAME

    LaunchedEffect(Unit) {
        streamViewModel.getStreamBundle(appsCategory, StreamContract.Type.HOME)
        streamViewModel.getStreamBundle(gamesCategory, StreamContract.Type.HOME)
        categoryViewModel.getCategoryList(Category.Type.APPLICATION)
        appChartViewModel.getStreamCluster(
            TopChartsContract.Type.APPLICATION,
            TopChartsContract.Chart.TOP_SELLING_FREE
        )
        gameChartViewModel.getStreamCluster(
            TopChartsContract.Type.GAME,
            TopChartsContract.Chart.TOP_SELLING_FREE
        )
        recommendationViewModel.refresh(CorusTvMode.APPS)
    }

    val state by streamViewModel.liveData.observeAsState()
    val categoryState by categoryViewModel.liveData.observeAsState()
    val appChartState by appChartViewModel.state.collectAsStateWithLifecycle()
    val gameChartState by gameChartViewModel.state.collectAsStateWithLifecycle()
    val appCuratedApps by appChartViewModel.curatedApps.collectAsStateWithLifecycle()
    val recommendations by recommendationViewModel.rows.collectAsStateWithLifecycle()
    val hasRecommendationRows = recommendations.recommended.isNotEmpty() ||
        recommendations.searched.isNotEmpty() ||
        recommendations.popular.isNotEmpty()

    @Suppress("UNCHECKED_CAST")
    val homeStash = (state as? ViewState.Success<*>)?.data as? HomeStash

    @Suppress("UNCHECKED_CAST")
    val categoryStash = (categoryState as? ViewState.Success<*>)?.data as? CategoryStash

    val appBundle = homeStash?.get(appsCategory)
    val gameBundle = homeStash?.get(gamesCategory)

    @Suppress("UNCHECKED_CAST")
    val appChartCluster = (appChartState as? ViewState.Success<*>)?.data as? StreamCluster

    @Suppress("UNCHECKED_CAST")
    val gameChartCluster = (gameChartState as? ViewState.Success<*>)?.data as? StreamCluster
    val appCluster = tvAppsIn(
        bundle = appBundle,
        mode = CorusTvMode.APPS,
        extraCluster = appChartCluster,
        extraApps = appCuratedApps
    )
    val gameCluster = tvAppsIn(
        bundle = gameBundle,
        mode = CorusTvMode.GAMES,
        extraCluster = gameChartCluster
    )
    val categories = categoryStash?.get(Category.Type.APPLICATION).orEmpty()
    var emptyAppPageAttempts by remember { mutableIntStateOf(0) }
    var emptyGamePageAttempts by remember { mutableIntStateOf(0) }
    val appClusterContinuation = appBundle?.streamClusters?.values?.firstOrNull { it.hasNext() }
    val gameClusterContinuation = gameBundle?.streamClusters?.values?.firstOrNull { it.hasNext() }
    val appContinuationKey = appBundle?.streamClusters?.values
        ?.filter { it.hasNext() }
        ?.joinToString { "${it.id}:${it.clusterNextPageUrl}" }
    val gameContinuationKey = gameBundle?.streamClusters?.values
        ?.filter { it.hasNext() }
        ?.joinToString { "${it.id}:${it.clusterNextPageUrl}" }

    LaunchedEffect(appBundle?.streamNextPageUrl, appContinuationKey, appCluster.apps.size) {
        if (appCluster.apps.size < 8 &&
            emptyAppPageAttempts < 5 &&
            (appClusterContinuation != null || appBundle?.hasNext() == true)
        ) {
            emptyAppPageAttempts++
            if (appClusterContinuation != null) {
                streamViewModel.observeCluster(appsCategory, appClusterContinuation)
            } else {
                streamViewModel.getStreamBundle(appsCategory, StreamContract.Type.HOME)
            }
        }
    }
    LaunchedEffect(gameBundle?.streamNextPageUrl, gameContinuationKey, gameCluster.apps.size) {
        if (gameCluster.apps.size < 8 &&
            emptyGamePageAttempts < 5 &&
            (gameClusterContinuation != null || gameBundle?.hasNext() == true)
        ) {
            emptyGamePageAttempts++
            if (gameClusterContinuation != null) {
                streamViewModel.observeCluster(gamesCategory, gameClusterContinuation)
            } else {
                streamViewModel.getStreamBundle(gamesCategory, StreamContract.Type.HOME)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
    ) {
        if (favourites.isEmpty() &&
            appCluster.apps.isEmpty() &&
            gameCluster.apps.isEmpty() &&
            !hasRecommendationRows
        ) {
            if (state !is ViewState.Success<*> && state !is ViewState.Error) {
                items(3) { ShimmerCarouselSection() }
            } else {
                item(key = "home_no_tv_apps") {
                    Placeholder(
                        modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
                        painter = androidx.compose.ui.res.painterResource(R.drawable.ic_apps),
                        message = stringResource(R.string.corus_no_tv_apps),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = {
                            emptyAppPageAttempts = 0
                            emptyGamePageAttempts = 0
                            if (appClusterContinuation != null) {
                                streamViewModel.observeCluster(appsCategory, appClusterContinuation)
                            } else {
                                streamViewModel.getStreamBundle(
                                    appsCategory,
                                    StreamContract.Type.HOME
                                )
                            }
                            if (gameClusterContinuation != null) {
                                streamViewModel.observeCluster(
                                    gamesCategory,
                                    gameClusterContinuation
                                )
                            } else {
                                streamViewModel.getStreamBundle(
                                    gamesCategory,
                                    StreamContract.Type.HOME
                                )
                            }
                        }
                    )
                }
            }
            return@LazyColumn
        }

        if (favourites.isNotEmpty()) {
            item(key = "home_favourites") {
                CorusSectionWithAction(
                    title = stringResource(R.string.title_favourites_manager),
                    actionLabel = stringResource(R.string.view_all),
                    onAction = onFavouritesClick
                ) {
                    CorusTvAppGrid(
                        apps = favourites,
                        onAppClick = onAppClick
                    )
                }
            }
        }

        if (recommendations.recommended.isNotEmpty()) {
            item(key = "corus_recommended_for_you") {
                CorusRecommendationSection(
                    title = stringResource(R.string.corus_recommended_for_you),
                    apps = recommendations.recommended,
                    onAppClick = onAppClick
                )
            }
        }

        if (recommendations.searched.isNotEmpty()) {
            item(key = "corus_because_you_searched") {
                CorusRecommendationSection(
                    title = stringResource(
                        R.string.corus_because_you_searched,
                        recommendations.searchTerm
                    ),
                    apps = recommendations.searched,
                    onAppClick = onAppClick
                )
            }
        }

        if (recommendations.popular.isNotEmpty()) {
            item(key = "corus_popular_in") {
                CorusRecommendationSection(
                    title = stringResource(
                        R.string.corus_popular_in,
                        recommendations.regionLabel
                    ),
                    apps = recommendations.popular,
                    onAppClick = onAppClick
                )
            }
        }

        if (appCluster.apps.isNotEmpty()) {
            item(key = "home_apps") {
                CorusSectionWithAction(
                    title = stringResource(R.string.home_essential_apps),
                    actionLabel = stringResource(R.string.view_all),
                    onAction = { appCluster.anchor?.let(onHeaderClick) }
                ) {
                    CorusTvAppGrid(
                        apps = appCluster.apps,
                        onAppClick = onAppClick
                    )
                }
            }
        }

        if (gameCluster.apps.isNotEmpty()) {
            item(key = "home_games") {
                CorusSectionWithAction(
                    title = stringResource(R.string.home_top_controller_games),
                    actionLabel = stringResource(R.string.view_all),
                    onAction = { gameCluster.anchor?.let(onHeaderClick) }
                ) {
                    CorusTvAppGrid(
                        apps = gameCluster.apps,
                        onAppClick = onAppClick
                    )
                }
            }
        }

        item(key = "home_categories") {
            val labels = listOf(
                R.string.corus_streaming,
                R.string.corus_gamepad_games,
                R.string.corus_music_audio,
                R.string.corus_family,
                R.string.corus_utilities
            )
            Column(
                modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                Text(
                    text = stringResource(R.string.corus_browse_categories),
                    style = CorusType.HeadlineMd,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)) {
                    items(items = labels, key = { it }) { labelRes ->
                        val label = stringResource(labelRes)
                        CorusCategoryChip(
                            label = label,
                            selected = false,
                            onClick = {
                                categoryFor(categories, label)?.let(onCategoryClick)
                            }
                        )
                    }
                }
            }
        }
    }
}
