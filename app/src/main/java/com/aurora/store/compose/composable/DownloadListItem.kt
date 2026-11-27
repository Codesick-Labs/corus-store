/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.app.AnimatedAppIcon
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.model.DownloadStatus
import com.aurora.store.data.room.download.Download
import com.aurora.store.util.CommonUtil.getETAString

/** Corus storage/status card row: app tile, status copy and an inline progress bar. */
@Composable
fun DownloadListItem(modifier: Modifier = Modifier, download: Download, onClick: () -> Unit = {}) {
    val context = LocalContext.current
    var focused by remember { mutableStateOf(false) }
    val isRunning = download.status in DownloadStatus.running

    val statusLine = stringResource(download.status.localized)
    val tertiaryLine = if (isRunning) {
        val progress = "${download.progress}%"
        val speed = "${Formatter.formatShortFileSize(context, download.speed)}/s"
        val eta = getETAString(context, download.timeRemaining)
        "$progress • $speed • $eta"
    } else {
        DateUtils.formatDateTime(context, download.downloadedAt, DateUtils.FORMAT_SHOW_DATE)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.LG),
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            .corusTvClickable(onClick = onClick)
            .onFocusChanged { focused = it.isFocused }
            .padding(CorusSpace.GutterLG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Box(
            modifier = Modifier
                .requiredSize(56.dp)
                .clip(RoundedCornerShape(CorusRadius.MD))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            AnimatedAppIcon(
                modifier = Modifier.requiredSize(56.dp),
                iconUrl = download.iconURL,
                inProgress = download.isRunning,
                progress = download.progress.toFloat()
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            Text(
                text = download.displayName,
                style = CorusType.TitleLg,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = statusLine,
                style = CorusType.LabelLg,
                color = if (isRunning) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tertiaryLine,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isRunning) {
                LinearProgressIndicator(
                    progress = { download.progress.coerceIn(0, 100) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CorusSpace.GutterXS)
                        .clip(RoundedCornerShape(CorusRadius.SM)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }
        }

        when (download.status) {
            DownloadStatus.COMPLETED, DownloadStatus.INSTALLED -> {
                StatusBadge(
                    iconRes = R.drawable.ic_check,
                    label = stringResource(R.string.download_completed),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            DownloadStatus.CANCELLED, DownloadStatus.FAILED -> {
                StatusBadge(
                    iconRes = R.drawable.ic_cancel,
                    label = stringResource(R.string.download_canceled),
                    tint = MaterialTheme.colorScheme.error
                )
            }

            else -> Unit
        }
    }
}

@Composable
private fun StatusBadge(iconRes: Int, label: String, tint: Color) {
    Box(
        modifier = Modifier
            .requiredSize(36.dp)
            .clip(RoundedCornerShape(CorusRadius.Full))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = tint,
            modifier = Modifier.requiredSize(20.dp)
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun DownloadListItemPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    DownloadListItem(download = Download.fromApp(app))
}
