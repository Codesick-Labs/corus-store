/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.commons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.aurora.extensions.emptyPagingItems
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.store.R
import com.aurora.store.compose.composable.ContainedLoadingIndicator
import com.aurora.store.compose.composable.CorusAppCard
import com.aurora.store.compose.composable.CorusBrandLockup
import com.aurora.store.compose.composable.CorusCatalogHeader
import com.aurora.store.compose.composable.CorusFilterChip
import com.aurora.store.compose.composable.CorusTv
import com.aurora.store.compose.composable.CorusTvCatalog
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.viewmodel.browse.StreamBrowseViewModel
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun StreamBrowseScreen(
    streamCluster: StreamCluster,
    onNavigateTo: (Destination) -> Unit,
    viewModel: StreamBrowseViewModel = hiltViewModel(
        creationCallback = { factory: StreamBrowseViewModel.Factory ->
            factory.create(streamCluster)
        }
    )
) {
    val apps = viewModel.apps.collectAsLazyPagingItems()

    ScreenContent(
        title = streamCluster.clusterTitle,
        apps = apps,
        onNavigateTo = onNavigateTo
    )
}

@Composable
private fun ScreenContent(
    title: String = String(),
    apps: LazyPagingItems<App> = emptyPagingItems(),
    onNavigateTo: (Destination) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        CorusBrowseHeader(title = title)

        when (apps.loadState.refresh) {
            is LoadState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(CorusSpace.PageMargin),
                contentAlignment = Alignment.Center
            ) {
                ContainedLoadingIndicator()
            }

            is LoadState.Error -> Placeholder(
                painter = painterResource(R.drawable.ic_refresh),
                message = stringResource(R.string.error),
                actionLabel = stringResource(R.string.action_retry),
                onAction = { apps.retry() }
            )

            else -> {
                when {
                    apps.itemCount == 0 -> Placeholder(
                        painter = painterResource(R.drawable.ic_disclaimer),
                        message = stringResource(R.string.corus_no_tv_apps)
                    )

                    else -> LazyVerticalGrid(
                        modifier = Modifier.fillMaxSize(),
                        columns = GridCells.Adaptive(minSize = CorusTv.GridCardMinWidth),
                        contentPadding = PaddingValues(
                            start = CorusSpace.PageMargin,
                            end = CorusSpace.PageMargin,
                            top = CorusSpace.GutterMD,
                            bottom = CorusSpace.PageMargin + CorusSpace.NavbarClearance
                        ),
                        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
                        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                    ) {
                        gridItems(
                            items = (0 until apps.itemCount).toList(),
                            key = { index -> apps[index]?.packageName ?: index }
                        ) { index ->
                            apps[index]?.let { app ->
                                CorusAppCard(
                                    title = app.displayName,
                                    subtitle = appMeta(app = app),
                                    iconUrl =
                                    CorusTvCatalog.thumbnailUrl(app) ?: app.iconArtwork.url,
                                    fallbackIconUrl = app.iconArtwork.url,
                                    onClick = {
                                        onNavigateTo(Destination.AppDetails(app.packageName))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Corus catalog header with the TV-optimized chip, without changing paging. */
@Composable
private fun CorusBrowseHeader(title: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(top = CorusSpace.GutterXL, bottom = CorusSpace.GutterLG)
    ) {
        CorusBrandLockup(modifier = Modifier.padding(horizontal = CorusSpace.PageMargin))
        Spacer(modifier = Modifier.height(CorusSpace.GutterSM))
        CorusCatalogHeader(
            title = title,
            subtitle = stringResource(R.string.corus_tagline)
        )
        Spacer(modifier = Modifier.height(CorusSpace.GutterMD))
        Row(modifier = Modifier.padding(horizontal = CorusSpace.PageMargin)) {
            CorusFilterChip(
                label = stringResource(R.string.corus_tv_optimized),
                selected = true,
                onClick = {}
            )
        }
    }
}

@Composable
private fun appMeta(app: App): String {
    val price = if (app.isFree) {
        stringResource(R.string.details_free)
    } else {
        app.price.ifBlank { stringResource(R.string.details_paid) }
    }
    val category = app.categoryName.ifBlank { app.developerName }
    val rating = app.labeledRating
    return listOf(category, rating, price)
        .filter { it.isNotBlank() }
        .joinToString(separator = "  •  ")
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun StreamBrowseScreenPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    val apps = List(10) { app.copy(id = Random.nextInt()) }
    val pagedApps = MutableStateFlow(PagingData.from(apps)).collectAsLazyPagingItems()
    ScreenContent(apps = pagedApps)
}
