/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.StreamBundle
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.store.R
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace

/**
 * TV-safe stream surface. Play clusters are flattened into a single grid so the
 * user never has to navigate a horizontal carousel with a D-pad.
 */
@Composable
fun StreamCarousel(
    modifier: Modifier = Modifier,
    streamBundle: StreamBundle?,
    lazyListState: LazyListState = rememberLazyListState(),
    onAppClick: (App) -> Unit = {},
    onClusterScrolled: (StreamCluster) -> Unit = {},
    onScrolledToEnd: () -> Unit = {}
) {
    if (streamBundle == null) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            state = lazyListState,
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
        ) {
            items(5) { ShimmerCarouselSection() }
        }
        return
    }

    val apps = remember(streamBundle) {
        streamBundle.streamClusters.values.asSequence()
            .flatMap { cluster -> cluster.clusterAppList.asSequence() }
            .distinctBy { app -> app.packageName }
            .toList()
    }

    if (apps.isEmpty() &&
        !streamBundle.hasNext() &&
        streamBundle.streamClusters.values.none { it.hasNext() }
    ) {
        Placeholder(
            modifier = modifier,
            painter = painterResource(R.drawable.ic_apps),
            message = stringResource(R.string.corus_no_tv_apps)
        )
        return
    }

    CorusTvAppGrid(
        apps = apps,
        modifier = modifier,
        scrollable = true,
        pagingKey = streamBundle.hashCode(),
        onAppClick = onAppClick,
        onNearEnd = {
            val clusterWithMore = streamBundle.streamClusters.values.firstOrNull { it.hasNext() }
            if (clusterWithMore != null) {
                onClusterScrolled(clusterWithMore)
            } else if (streamBundle.hasNext()) {
                onScrolledToEnd()
            }
        }
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun StreamCarouselLoadingPreview() {
    StreamCarousel(streamBundle = null)
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun StreamCarouselEmptyPreview() {
    StreamCarousel(streamBundle = StreamBundle.EMPTY)
}
