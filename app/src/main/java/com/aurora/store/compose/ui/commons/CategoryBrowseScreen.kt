/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.commons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.StreamBundle
import com.aurora.store.R
import com.aurora.store.compose.composable.ContainedLoadingIndicator
import com.aurora.store.compose.composable.CorusBrandLockup
import com.aurora.store.compose.composable.CorusCatalogHeader
import com.aurora.store.compose.composable.CorusTvAppGrid
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.data.model.ViewState
import com.aurora.store.data.tv.CorusCategoryCatalog
import com.aurora.store.viewmodel.subcategory.CategoryStreamViewModel

@Composable
fun CategoryBrowseScreen(
    title: String,
    categoryKey: String,
    browseUrl: String,
    onNavigateTo: (Destination) -> Unit,
    viewModel: CategoryStreamViewModel = hiltViewModel(
        creationCallback = { factory: CategoryStreamViewModel.Factory ->
            factory.create(browseUrl)
        }
    )
) {
    val uiState by viewModel.viewState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        CorusCategoryHeader(title = title)

        when (uiState) {
            is ViewState.Error -> Placeholder(
                painter = painterResource(R.drawable.ic_refresh),
                message = stringResource(R.string.error),
                actionLabel = stringResource(R.string.action_retry),
                onAction = { viewModel.fetch() }
            )

            else -> {
                val bundle = (uiState as? ViewState.Success<*>)?.data as? StreamBundle
                CategoryContent(
                    streamBundle = bundle,
                    categoryTitle = title,
                    categoryKey = categoryKey,
                    onAppClick = { app ->
                        onNavigateTo(Destination.AppDetails(app.packageName))
                    },
                    onScrolledToEnd = { viewModel.fetch() }
                )
            }
        }
    }
}

@Composable
private fun CorusCategoryHeader(title: String) {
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
            subtitle = stringResource(R.string.corus_browse_categories)
        )
    }
}

@Composable
private fun CategoryContent(
    streamBundle: StreamBundle?,
    categoryTitle: String,
    categoryKey: String,
    onAppClick: (App) -> Unit,
    onScrolledToEnd: () -> Unit
) {
    if (streamBundle == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(CorusSpace.PageMargin),
            contentAlignment = Alignment.Center
        ) {
            ContainedLoadingIndicator()
        }
        return
    }

    val apps = remember(streamBundle, categoryTitle, categoryKey) {
        CorusCategoryCatalog.filterAndSort(
            apps = streamBundle.streamClusters.values.flatMap { cluster ->
                cluster.clusterAppList
            },
            categoryTitle = categoryTitle,
            categoryKey = categoryKey
        )
    }

    val hasClusterPages = streamBundle.streamClusters.values.any { it.hasNext() }
    if (apps.isEmpty() && !streamBundle.hasNext() && !hasClusterPages) {
        Placeholder(
            painter = painterResource(R.drawable.ic_apps),
            message = stringResource(R.string.no_apps_available)
        )
        return
    }

    CorusTvAppGrid(
        apps = apps,
        modifier = Modifier.fillMaxSize(),
        scrollable = true,
        pagingKey = streamBundle.hashCode(),
        onAppClick = onAppClick,
        onNearEnd = onScrolledToEnd
    )
}
