/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.sheets

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusAttributeItem
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.app.AnimatedAppIcon
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.room.download.Download
import com.aurora.store.util.PackageUtil

/** Corus elevated-card download actions overlay. */
@Composable
fun DownloadActionsSheet(
    download: Download,
    onDismiss: () -> Unit,
    onShowDetails: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    onExport: () -> Unit,
    onClear: () -> Unit
) {
    val context = LocalContext.current
    val canInstall = download.canInstall(context)
    val canExport = canInstall || PackageUtil.isInstalled(context, download.packageName)

    CorusOverlayDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            CorusOverlayTitleRow(
                title = stringResource(R.string.action_install),
                iconRes = R.drawable.ic_download_manager
            )

            DownloadHeader(
                download = download,
                onShowDetails = {
                    onShowDetails()
                    onDismiss()
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
            ) {
                CorusAttributeItem(
                    label = stringResource(R.string.corus_version_label),
                    value = download.versionCode.toString(),
                    modifier = Modifier.weight(1f)
                )
                CorusAttributeItem(
                    label = stringResource(R.string.corus_size_label),
                    value = Formatter.formatShortFileSize(context, download.size),
                    modifier = Modifier.weight(1f)
                )
            }

            CorusOverlayDivider()

            if (download.isRunning) {
                CorusOverlayActionRow(
                    label = stringResource(R.string.action_cancel),
                    iconRes = R.drawable.ic_refresh,
                    enabled = download.isRunning,
                    onClick = {
                        onCancel()
                        onDismiss()
                    }
                )
            } else {
                CorusOverlayActionRow(
                    label = stringResource(R.string.action_clear),
                    iconRes = R.drawable.ic_filter,
                    enabled = !download.isRunning,
                    onClick = {
                        onClear()
                        onDismiss()
                    }
                )
            }

            if (!PackageUtil.isInstalled(context, download.packageName)) {
                CorusOverlayActionRow(
                    label = stringResource(R.string.action_install),
                    iconRes = R.drawable.ic_check,
                    enabled = canInstall,
                    onClick = {
                        onInstall()
                        onDismiss()
                    }
                )
            }

            CorusOverlayActionRow(
                label = stringResource(R.string.action_export),
                iconRes = R.drawable.ic_arrow_download,
                enabled = canExport,
                onClick = {
                    onExport()
                    onDismiss()
                }
            )
        }
    }
}

@Composable
private fun DownloadHeader(download: Download, onShowDetails: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        AnimatedAppIcon(
            modifier = Modifier.requiredSize(64.dp),
            iconUrl = download.iconURL,
            inProgress = download.isRunning,
            progress = download.progress.toFloat()
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = download.displayName,
                style = CorusType.TitleLg,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = download.packageName,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        CorusPillButton(
            text = stringResource(R.string.updates_app_details),
            primary = false,
            onClick = onShowDetails
        )
    }
}
