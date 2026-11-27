/*
 * Cluster-free Corus TV app grid.
 *
 * Play's home rows are flattened into one predictable five-column grid so D-pad
 * navigation never gets trapped in a horizontal carousel. Card sizing lives in
 * CorusTv so every catalog surface scales together.
 */

package com.aurora.store.compose.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.aurora.gplayapi.data.models.App
import com.aurora.store.compose.composable.app.AppListItem
import com.aurora.store.compose.theme.CorusSpace

/**
 * Single flat grid of TV apps. [onNearEnd] is invoked once after every distinct
 * data set is rendered, which is where the caller requests the next backend page.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CorusTvAppGrid(
    apps: List<App>,
    modifier: Modifier = Modifier,
    columns: Int = CorusTv.GridColumns,
    scrollable: Boolean = false,
    pagingKey: Any? = apps.size,
    onAppClick: (App) -> Unit = {},
    onNearEnd: () -> Unit = {}
) {
    val distinctApps = remember(apps) { apps.distinctBy { it.packageName } }
    val gap = CorusSpace.GutterMD

    if (scrollable) {
        if (distinctApps.isEmpty()) {
            LaunchedEffect(pagingKey) { onNearEnd() }
            ContainedLoadingIndicator(modifier = modifier)
            return
        }

        val gridState = rememberLazyGridState()
        val reachedEnd by remember(gridState) {
            derivedStateOf {
                val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                last >= gridState.layoutInfo.totalItemsCount - columns
            }
        }
        LaunchedEffect(reachedEnd, pagingKey) {
            if (reachedEnd && distinctApps.isNotEmpty()) onNearEnd()
        }

        LazyVerticalGrid(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = CorusSpace.PageMargin),
            state = gridState,
            columns = GridCells.Adaptive(minSize = CorusTv.GridCardMinWidth),
            contentPadding = PaddingValues(bottom = CorusSpace.PageMargin),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            items(items = distinctApps, key = { it.packageName }) { app ->
                AppListItem(app = app, onClick = { onAppClick(app) })
            }
        }
    } else {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = CorusSpace.PageMargin)
        ) {
            // Fit columns to the available width instead of forcing five cards that
            // overflow on 960 dp STBs and clip the last row/card.
            val fittingColumns = ((maxWidth + gap) / (CorusTv.GridCardMinWidth + gap))
                .toInt()
                .coerceIn(1, columns)
            val cardWidth = (maxWidth - gap * (fittingColumns - 1)) / fittingColumns

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = fittingColumns,
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalArrangement = Arrangement.spacedBy(gap)
            ) {
                distinctApps.forEach { app ->
                    AppListItem(
                        modifier = Modifier.width(cardWidth),
                        app = app,
                        onClick = { onAppClick(app) }
                    )
                }
            }
        }
    }
}
