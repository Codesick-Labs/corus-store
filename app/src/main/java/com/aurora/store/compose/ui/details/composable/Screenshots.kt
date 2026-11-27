/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details.composable

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Artwork
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace

/**
 * Corus 16:9 screenshot strip. Duplicate URLs are removed so the row indices
 * continue to match the full-screen pager.
 */
@Composable
fun Screenshots(screenshots: List<Artwork>, onNavigateToScreenshot: (index: Int) -> Unit = {}) {
    val context = LocalContext.current
    val distinctScreenshots = screenshots.distinctBy { it.url }

    LazyRow(
        contentPadding = PaddingValues(horizontal = CorusSpace.PageMargin),
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
    ) {
        items(items = distinctScreenshots, key = { artwork -> artwork.url }) { artwork ->
            val index = distinctScreenshots.indexOf(artwork)
            var focused by remember { mutableStateOf(false) }
            val shape = RoundedCornerShape(CorusRadius.MD)

            Box(
                modifier = Modifier
                    .fillParentMaxWidth(0.32f)
                    .aspectRatio(16f / 9f)
                    .corusFocusSurface(
                        focused = focused,
                        shape = shape,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                    .corusTvClickable(onClick = { onNavigateToScreenshot(index) })
                    .focusable()
                    .onFocusChanged { focused = it.isFocused },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data("${artwork.url}=rw-w480-v1-e15")
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun ScreenshotsPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Screenshots(screenshots = app.screenshots)
    }
}
