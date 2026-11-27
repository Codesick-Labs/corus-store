/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.helpers.contracts.TopChartsContract
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusAppCard
import com.aurora.store.compose.composable.CorusCatalogHeader
import com.aurora.store.compose.composable.CorusFilterRow
import com.aurora.store.compose.composable.CorusTv
import com.aurora.store.compose.composable.CorusTvCatalog
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.data.model.ViewState
import com.aurora.store.viewmodel.topchart.TopChartViewModel

private const val LOAD_MORE_THRESHOLD = 2

@Composable
private fun chartMeta(app: App): String = buildString {
    if (!app.categoryName.isNullOrBlank()) append(app.categoryName)
    if (app.labeledRating.isNotBlank()) {
        if (isNotEmpty()) append("  •  ")
        append("★ ").append(app.labeledRating)
    }
    if (isNotEmpty()) append("  •  ")
    append(stringResource(if (app.isFree) R.string.details_free else R.string.details_paid))
}

@Composable
internal fun TopChartsContent(
    pageType: Int,
    viewModel: TopChartViewModel,
    onAppClick: (App) -> Unit
) {
    val charts = listOf(
        TopChartsContract.Chart.TOP_SELLING_FREE,
        TopChartsContract.Chart.TOP_GROSSING,
        TopChartsContract.Chart.MOVERS_SHAKERS,
        TopChartsContract.Chart.TOP_SELLING_PAID
    )
    val chartTitles = listOf(
        R.string.tab_top_free,
        R.string.tab_top_grossing,
        R.string.tab_trending,
        R.string.tab_top_paid
    )
    val chartType =
        if (pageType == 1) TopChartsContract.Type.GAME else TopChartsContract.Type.APPLICATION
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedChart = charts[selectedIndex]
    val state by viewModel.state.collectAsStateWithLifecycle()
    val cluster = (state as? ViewState.Success<*>)?.data as? StreamCluster
    val listState = rememberLazyGridState()

    LaunchedEffect(selectedChart) {
        listState.scrollToItem(0)
        viewModel.getStreamCluster(chartType, selectedChart)
    }

    val apps = remember(cluster) { cluster?.clusterAppList.orEmpty() }
    LaunchedEffect(cluster?.clusterAppList?.size, cluster?.clusterNextPageUrl, apps.isEmpty()) {
        if (cluster != null && apps.isEmpty() && cluster.hasNext()) {
            viewModel.nextCluster(chartType, selectedChart)
        }
    }
    val reachedEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val total = listState.layoutInfo.totalItemsCount
            last >= total - LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(reachedEnd) {
        if (reachedEnd && cluster?.hasNext() == true) {
            viewModel.nextCluster(chartType, selectedChart)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.Section)
    ) {
        CorusCatalogHeader(
            title = stringResource(
                if (pageType ==
                    1
                ) {
                    R.string.title_games
                } else {
                    R.string.title_apps
                }
            ),
            subtitle = stringResource(R.string.corus_featured)
        )

        CorusFilterRow(
            labels = chartTitles.map { stringResource(it) },
            selectedIndex = selectedIndex,
            onFilterSelected = { selectedIndex = it }
        )

        when {
            state is ViewState.Error -> Placeholder(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = CorusSpace.PageMargin),
                painter = painterResource(R.drawable.ic_apps),
                message = stringResource(R.string.no_apps_available),
                actionLabel = stringResource(R.string.action_retry),
                onAction = { viewModel.getStreamCluster(chartType, selectedChart) }
            )

            cluster != null && apps.isEmpty() -> Placeholder(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = CorusSpace.PageMargin),
                painter = painterResource(R.drawable.ic_apps),
                message = stringResource(R.string.no_apps_available)
            )

            cluster != null -> LazyVerticalGrid(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                state = listState,
                columns = GridCells.Fixed(CorusTv.GridColumns),
                contentPadding = PaddingValues(
                    start = CorusSpace.PageMargin,
                    end = CorusSpace.PageMargin,
                    bottom = CorusSpace.GutterLG
                ),
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                items(items = apps, key = { it.id }) { app ->
                    CorusAppCard(
                        modifier = Modifier.height(CorusTv.CardHeight),
                        title = app.displayName,
                        subtitle = chartMeta(app),
                        iconUrl = CorusTvCatalog.thumbnailUrl(app) ?: app.iconArtwork.url,
                        fallbackIconUrl = app.iconArtwork.url,
                        onClick = { onAppClick(app) }
                    )
                }
                if (cluster.hasNext()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "progress") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(CorusSpace.GutterLG),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            else -> LazyVerticalGrid(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                state = listState,
                columns = GridCells.Fixed(CorusTv.GridColumns),
                contentPadding = PaddingValues(
                    start = CorusSpace.PageMargin,
                    end = CorusSpace.PageMargin,
                    bottom = CorusSpace.GutterLG
                ),
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                itemsIndexed(items = (0 until 8).toList()) { _, _ ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(CorusTv.CardHeight)
                            .clip(RoundedCornerShape(CorusRadius.LG))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                    )
                }
            }
        }
    }
}
