/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.helpers.contracts.StreamContract
import com.aurora.gplayapi.helpers.contracts.TopChartsContract
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusCatalogHeader
import com.aurora.store.compose.composable.CorusFilterRow
import com.aurora.store.compose.composable.CorusSectionWithAction
import com.aurora.store.compose.composable.CorusTvAppGrid
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.ShimmerCarouselSection
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.ui.recommendation.CorusRecommendationSection
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.mapper.FDroidAppMapper
import com.aurora.store.data.mapper.GitHubAppMapper
import com.aurora.store.data.model.ViewState
import com.aurora.store.data.model.appSource
import com.aurora.store.data.tv.CorusTvMode
import com.aurora.store.viewmodel.apps.FDroidBrowseViewModel
import com.aurora.store.viewmodel.apps.GitHubBrowseViewModel
import com.aurora.store.viewmodel.category.CategoryViewModel
import com.aurora.store.viewmodel.homestream.StreamViewModel
import com.aurora.store.viewmodel.recommendation.CorusRecommendationViewModel
import com.aurora.store.viewmodel.topchart.TopChartViewModel

internal fun category(pageType: Int): StreamContract.Category =
    if (pageType == 1) StreamContract.Category.GAME else StreamContract.Category.APPLICATION

private fun matchesFilter(app: App, filter: String): Boolean {
    val needle = filter.lowercase()
    if (needle.contains("all")) return true

    val metadata = buildList {
        add(app.displayName.orEmpty())
        add(app.categoryName.orEmpty())
        add(app.shortDescription.orEmpty())
        app.tags.forEach { add(it.name.orEmpty()) }
    }.joinToString(" ").lowercase()

    return when {
        needle.contains("free") -> app.isFree
        needle.contains("4k") -> metadata.contains("4k") ||
            metadata.contains("hdr") ||
            metadata.contains("uhd")
        needle.contains("stream") -> metadata.contains("stream") ||
            metadata.contains("cinema") ||
            metadata.contains("video")
        needle.contains("music") -> metadata.contains("music") ||
            metadata.contains("audio") ||
            metadata.contains("podcast")
        needle.contains("util") -> metadata.contains("util") ||
            metadata.contains("tool") ||
            metadata.contains("cast") ||
            metadata.contains("remote")
        needle.contains("gamepad") -> metadata.contains("gamepad") ||
            metadata.contains("controller")
        needle.contains("co-op") -> metadata.contains("co-op") ||
            metadata.contains("coop") ||
            metadata.contains("local")
        needle.contains("racing") -> metadata.contains("racing") ||
            metadata.contains("race") ||
            metadata.contains("drift")
        needle.contains("strategy") -> metadata.contains("strategy") || metadata.contains("tactic")
        else -> true
    }
}

@Composable
@Suppress("UNUSED_PARAMETER")
fun AppsGamesScreen(
    pageType: Int,
    header: @Composable () -> Unit = {},
    streamViewModel: StreamViewModel = hiltViewModel(key = "stream_$pageType"),
    topChartViewModel: TopChartViewModel = hiltViewModel(key = "topChart_$pageType"),
    categoryViewModel: CategoryViewModel = hiltViewModel(key = "category_$pageType"),
    fdroidViewModel: FDroidBrowseViewModel = hiltViewModel(key = "fdroid_$pageType"),
    githubViewModel: GitHubBrowseViewModel = hiltViewModel(key = "github_$pageType"),
    recommendationViewModel: CorusRecommendationViewModel = hiltViewModel(
        key = "recommendation_$pageType"
    ),
    onNavigateTo: (Destination) -> Unit = {}
) {
    val isGamesPage = pageType == 1
    val chartType = if (isGamesPage) {
        TopChartsContract.Type.GAME
    } else {
        TopChartsContract.Type.APPLICATION
    }
    val recommendationMode = if (isGamesPage) CorusTvMode.GAMES else CorusTvMode.APPS
    LaunchedEffect(chartType) {
        topChartViewModel.getStreamCluster(chartType, TopChartsContract.Chart.TOP_SELLING_FREE)
        recommendationViewModel.refresh(recommendationMode)
    }

    val filterLabels = (
        if (pageType == 1) {
            listOf(
                R.string.filter_all_games,
                R.string.filter_gamepad_required,
                R.string.filter_local_coop,
                R.string.filter_racing,
                R.string.filter_strategy,
                R.string.filter_free_to_play
            )
        } else {
            listOf(
                R.string.filter_all_apps,
                R.string.filter_4k_hdr,
                R.string.filter_streaming,
                R.string.filter_music_audio,
                R.string.filter_utilities,
                R.string.details_free
            )
        }
        ).map { stringResource(it) }

    var selectedFilter by rememberSaveable { mutableIntStateOf(0) }
    val state by topChartViewModel.state.collectAsStateWithLifecycle()
    val curatedApps by topChartViewModel.curatedApps.collectAsStateWithLifecycle()
    val cluster = (state as? ViewState.Success<*>)?.data as? StreamCluster
    // Corus-curated Play listings are app-only; Games must stay on the game chart.
    val allPlayApps = remember(cluster, curatedApps, isGamesPage) {
        (if (isGamesPage) emptyList() else curatedApps)
            .plus(cluster?.clusterAppList.orEmpty())
            .distinctBy { it.packageName }
    }
    val apps = remember(allPlayApps, selectedFilter, filterLabels) {
        allPlayApps.filter { app -> matchesFilter(app, filterLabels[selectedFilter]) }
    }
    val fdroidApps by fdroidViewModel.apps.collectAsStateWithLifecycle()
    val visibleFdroidApps = remember(fdroidApps, allPlayApps, pageType) {
        val playPackages = allPlayApps.map { it.packageName }.toSet()
        fdroidApps
            .filter { it.isGame == (pageType == 1) }
            .filterNot { it.packageName in playPackages }
            .take(8)
            .map(FDroidAppMapper::toApp)
    }
    val githubApps by githubViewModel.apps.collectAsStateWithLifecycle()
    val recommendations by recommendationViewModel.rows.collectAsStateWithLifecycle()
    val rankedApps = remember(recommendations, recommendationMode) {
        when (recommendationMode) {
            CorusTvMode.GAMES -> recommendations.recommended + recommendations.popular
            else -> recommendations.recommended + recommendations.searched + recommendations.popular
        }.distinctBy { it.packageName }.take(8)
    }
    val visibleGithubApps = remember(githubApps, allPlayApps, visibleFdroidApps, pageType) {
        val knownPackages = buildSet {
            addAll(allPlayApps.map { it.packageName })
            addAll(visibleFdroidApps.map { it.packageName })
        }
        githubApps
            .filter { it.isGame == (pageType == 1) }
            .filterNot { it.packageName in knownPackages }
            .take(8)
            .map(GitHubAppMapper::toApp)
    }
    LaunchedEffect(cluster?.clusterAppList?.size, cluster?.clusterNextPageUrl, apps.isEmpty()) {
        if (cluster != null && apps.isEmpty() && cluster.hasNext()) {
            topChartViewModel.nextCluster(chartType, TopChartsContract.Chart.TOP_SELLING_FREE)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CorusSpace.PageMargin),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(
            CorusSpace.Section
        )
    ) {
        item(key = "main_top_bar") {
            header()
        }

        item(key = "catalog_header") {
            CorusCatalogHeader(
                title = stringResource(
                    if (pageType == 1) R.string.games_for_tv_title else R.string.apps_for_tv_title
                ),
                subtitle = stringResource(
                    if (pageType ==
                        1
                    ) {
                        R.string.games_for_tv_subtitle
                    } else {
                        R.string.apps_for_tv_subtitle
                    }
                )
            )
        }

        item(key = "catalog_filters") {
            CorusFilterRow(
                labels = filterLabels,
                selectedIndex = selectedFilter,
                onFilterSelected = { selectedFilter = it }
            )
        }

        if (rankedApps.isNotEmpty()) {
            item(key = "catalog_ranked") {
                CorusRecommendationSection(
                    title = stringResource(R.string.corus_recommended_for_you),
                    apps = rankedApps,
                    onAppClick = { app ->
                        onNavigateTo(Destination.AppDetails(app.packageName, app.appSource()))
                    }
                )
            }
        }

        when {
            apps.isEmpty() && state !is ViewState.Loading -> {
                item(key = "catalog_empty") {
                    Placeholder(
                        modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
                        painter = painterResource(R.drawable.ic_refresh),
                        message = stringResource(R.string.no_apps_available),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = {
                            topChartViewModel.getStreamCluster(
                                chartType,
                                TopChartsContract.Chart.TOP_SELLING_FREE
                            )
                        }
                    )
                }
            }

            apps.isEmpty() -> {
                items(3) { ShimmerCarouselSection() }
            }

            else -> {
                item(key = "catalog_popular") {
                    CorusSectionWithAction(
                        title = stringResource(
                            if (pageType ==
                                1
                            ) {
                                R.string.top_rated_on_tv
                            } else {
                                R.string.popular_tv_apps
                            }
                        ),
                        actionLabel = stringResource(R.string.view_all),
                        onAction = {
                            cluster?.let { onNavigateTo(Destination.StreamBrowse(it)) }
                        }
                    ) {
                        CorusTvAppGrid(
                            apps = apps.take(8),
                            onAppClick = { app ->
                                onNavigateTo(
                                    Destination.AppDetails(app.packageName, app.appSource())
                                )
                            }
                        )
                    }
                }
            }
        }

        if (visibleFdroidApps.isNotEmpty()) {
            item(key = "catalog_fdroid") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                ) {
                    Text(
                        text = stringResource(R.string.corus_fdroid_apps),
                        style = CorusType.HeadlineMd,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = CorusSpace.PageMargin)
                    )
                    CorusTvAppGrid(
                        apps = visibleFdroidApps,
                        onAppClick = { app ->
                            onNavigateTo(
                                Destination.AppDetails(app.packageName, app.appSource())
                            )
                        }
                    )
                }
            }
        }

        if (visibleGithubApps.isNotEmpty()) {
            item(key = "catalog_github") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                ) {
                    Text(
                        text = stringResource(R.string.corus_github_apps),
                        style = CorusType.HeadlineMd,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = CorusSpace.PageMargin)
                    )
                    CorusTvAppGrid(
                        apps = visibleGithubApps,
                        onAppClick = { app ->
                            onNavigateTo(
                                Destination.AppDetails(app.packageName, app.appSource())
                            )
                        }
                    )
                }
            }
        }
    }
}
