/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusAppCard
import com.aurora.store.compose.composable.CorusTvCatalog
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace

/**
 * Corus interactive app card: rounded-lg surface-container with 8 dp padding,
 * an aspect-video rounded-md artwork tile and a title-md / body-md header.
 */
@Composable
fun AppListItem(modifier: Modifier = Modifier, app: App, onClick: () -> Unit = {}) {
    CorusAppCard(
        title = app.displayName,
        subtitle = appCardMeta(app),
        iconUrl = CorusTvCatalog.thumbnailUrl(app) ?: app.iconArtwork.url,
        fallbackIconUrl = app.iconArtwork.url,
        modifier = modifier,
        onClick = onClick
    )
}

/** Tabular "Cinema • 4.8 ★ • Free" meta line used by the Corus app cards. */
@Composable
private fun appCardMeta(app: App): String = buildList {
    if (!app.categoryName.isNullOrBlank()) add(app.categoryName.orEmpty())
    if (app.labeledRating.isNotBlank()) add("★ ${app.labeledRating}")
    add(stringResource(if (app.isFree) R.string.details_free else R.string.details_paid))
}.joinToString(separator = "  •  ")

/** Card width used by TV shimmers, matching the compact five-column grid. */
internal val CorusCardWidth: Dp = CorusSpace.PageMargin * 4

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun AppListItemPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    AppListItem(app = app)
}
