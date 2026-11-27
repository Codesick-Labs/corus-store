/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.sheets

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

/**
 * Local-only Corus storage panel with app/cache breakdown. No installer logic
 * is invoked here; all destructive work stays with the caller's callbacks.
 */
@Composable
fun StorageUninstallSheet(
    usedLabel: String,
    freeLabel: String,
    fraction: Float,
    cacheCleared: Boolean,
    canUninstall: Boolean,
    onClearCache: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit
) {
    CorusOverlayDialog(onDismiss = onDismiss) {
        CorusOverlayHeadlineRow(
            title = stringResource(R.string.storage_manage_title),
            iconRes = R.drawable.ic_download_manager,
            trailing = {
                Text(
                    text = usedLabel,
                    style = CorusType.MonoMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        )

        Text(
            text = freeLabel,
            style = CorusType.BodyMd,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(CorusRadius.Full)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
        ) {
            StorageRow(
                label = stringResource(R.string.storage_label_app),
                value = usedLabel,
                iconRes = R.drawable.ic_apps
            )
            CorusOverlayDivider()
            StorageRow(
                label = stringResource(R.string.storage_label_cache),
                value = if (cacheCleared) {
                    stringResource(R.string.action_clear)
                } else {
                    stringResource(R.string.storage_clear_cache)
                },
                iconRes = R.drawable.ic_filter
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CorusPillButton(
                text = stringResource(R.string.storage_clear_cache),
                primary = false,
                enabled = !cacheCleared,
                onClick = onClearCache
            )
            CorusPillButton(
                text = stringResource(R.string.action_uninstall),
                primary = false,
                enabled = canUninstall,
                onClick = onUninstall
            )
            CorusPillButton(
                text = stringResource(R.string.storage_done),
                onClick = onDismiss
            )
        }
    }
}

@Composable
private fun StorageRow(label: String, value: String, iconRes: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = CorusSpace.GutterXS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.requiredSize(24.dp)
        )
        Text(
            text = label,
            style = CorusType.BodyMd,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
