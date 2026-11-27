/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable.app

import android.text.format.DateUtils
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.AuroraListItem
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.util.CommonUtil

/**
 * Corus action card for the installed-apps library. The tertiary line carries
 * installation metadata (APK size, last update, installer) rather than Play listing
 * metadata; each segment is omitted when its value is missing.
 */
@Composable
fun InstalledAppListItem(
    modifier: Modifier = Modifier,
    app: App,
    sizeBytes: Long = 0L,
    lastUpdateTime: Long = 0L,
    installerLabel: String? = null,
    onClick: () -> Unit = {}
) {
    AuroraListItem(
        modifier = modifier,
        headline = app.displayName,
        supporting = app.packageName,
        tertiary = buildInstalledExtras(sizeBytes, lastUpdateTime, installerLabel),
        headlineStyle = CorusType.TitleLg,
        onClick = onClick,
        leading = {
            AsyncImage(
                modifier = Modifier
                    .requiredSize(CorusSpace.GutterMD * 4)
                    .clip(RoundedCornerShape(CorusRadius.MD)),
                model = ImageRequest.Builder(LocalContext.current)
                    .data(app.iconArtwork.url)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop
            )
        }
    )
}

@Composable
private fun buildInstalledExtras(
    sizeBytes: Long,
    lastUpdateTime: Long,
    installerLabel: String?
): String = buildList {
    if (sizeBytes > 0) add(CommonUtil.addSiPrefix(sizeBytes))
    if (lastUpdateTime > 0) {
        val relative = DateUtils.getRelativeTimeSpanString(
            lastUpdateTime,
            System.currentTimeMillis(),
            DateUtils.DAY_IN_MILLIS
        )
        add(stringResource(R.string.installed_updated_at, relative))
    }
    if (!installerLabel.isNullOrBlank()) add(installerLabel)
}.joinToString(separator = "  •  ")

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun InstalledAppListItemPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    InstalledAppListItem(
        app = app,
        sizeBytes = 54_300_000L,
        lastUpdateTime = System.currentTimeMillis() - DateUtils.DAY_IN_MILLIS * 5,
        installerLabel = "Corus Store"
    )
}
