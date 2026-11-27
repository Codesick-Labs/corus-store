/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable.app

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.model.DownloadStatus
import com.aurora.store.data.room.download.Download
import com.aurora.store.data.room.update.Update
import com.aurora.store.util.CommonUtil

@Composable
fun AppUpdateItem(
    modifier: Modifier = Modifier,
    update: Update,
    download: Download? = null,
    isChecking: Boolean = false,
    onClick: () -> Unit = {},
    onUpdate: () -> Unit = {},
    onCancel: () -> Unit = {},
    onUnignore: (() -> Unit)? = null
) {
    // Only the INSTALLING status shows as "Installing"; a downloaded-but-not-installed
    // (COMPLETED) app falls back to the "Update" action. isChecking is the pre-download
    // tracker check, shown with the same indeterminate progress + Cancel as an active download.
    val inProgress = isChecking || (download != null && !download.isFinished)
    val installing = download?.status == DownloadStatus.INSTALLING
    val progress = if (download?.status == DownloadStatus.DOWNLOADING) {
        download.progress.toFloat()
    } else {
        0f
    }
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(CorusRadius.LG)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = shape,
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(CorusSpace.GutterLG),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.requiredSize(64.dp)) {
            AnimatedAppIcon(
                modifier = Modifier.requiredSize(64.dp),
                iconUrl = update.iconURL,
                fallbackText = update.displayName,
                inProgress = inProgress,
                progress = progress
            )
        }
        Spacer(Modifier.width(CorusSpace.GutterMD))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = update.displayName,
                style = CorusType.TitleLg,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "v${update.versionName}  •  ${CommonUtil.addSiPrefix(update.size)}",
                style = CorusType.MonoMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(CorusSpace.GutterSM))
        when {
            onUnignore != null -> CorusPillButton(
                text = stringResource(R.string.action_unignore),
                primary = false,
                onClick = onUnignore
            )

            installing -> CorusPillButton(
                text = stringResource(R.string.action_installing),
                enabled = false,
                onClick = {}
            )

            inProgress -> CorusPillButton(
                text = stringResource(R.string.action_cancel),
                primary = false,
                onClick = onCancel
            )

            else -> CorusPillButton(
                text = stringResource(R.string.action_update),
                onClick = onUpdate
            )
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun AppUpdateItemPreview() {
    val update = Update(
        packageName = "com.example.app",
        versionCode = 100,
        versionName = "1.0.0",
        displayName = "Example App",
        iconURL = "",
        changelog = "• Bug fixes<br>• Performance improvements",
        id = 1,
        developerName = "Developer",
        size = 5_000_000,
        updatedOn = "May 2025",
        hasValidCert = true,
        offerType = 1,
        fileList = emptyList(),
        sharedLibs = emptyList()
    )
    AppUpdateItem(update = update)
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun AppUpdateItemDownloadingPreview() {
    val update = Update(
        packageName = "com.example.app",
        versionCode = 100,
        versionName = "1.0.0",
        displayName = "Example App",
        iconURL = "",
        changelog = "",
        id = 1,
        developerName = "Developer",
        size = 5_000_000,
        updatedOn = "May 2025",
        hasValidCert = true,
        offerType = 1,
        fileList = emptyList(),
        sharedLibs = emptyList()
    )
    val download = Download.fromUpdate(update).copy(
        status = DownloadStatus.DOWNLOADING,
        progress = 45
    )
    AppUpdateItem(update = update, download = download)
}
