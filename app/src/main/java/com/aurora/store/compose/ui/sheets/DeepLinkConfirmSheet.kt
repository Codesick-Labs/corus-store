/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusBrandMark
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

/**
 * Corus elevated-card confirmation shown before opening a listing from an
 * external deep link. Requires an explicit tap; dismissal cancels the link.
 */
@Composable
fun DeepLinkConfirmSheet(
    targetLabel: String,
    sourceLabel: String?,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    CorusOverlayDialog(onDismiss = onDismiss) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
        ) {
            CorusBrandMark(size = 40.dp)
            Text(
                text = stringResource(R.string.corus_search_corus),
                style = CorusType.HeadlineMd,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
        ) {
            Text(
                text = stringResource(R.string.confirm_deeplink_sheet_title),
                style = CorusType.HeadlineLg,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.confirm_deeplink_sheet_message),
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
        ) {
            CorusOverlayTitleRow(
                title = stringResource(R.string.confirm_deeplink_title),
                iconRes = R.drawable.ic_help
            )
            Text(
                text = targetLabel,
                style = CorusType.LabelLg,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 32.dp)
            )
            if (!sourceLabel.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.confirm_deeplink_sheet_source, sourceLabel),
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 32.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CorusPillButton(
                text = stringResource(R.string.action_cancel),
                primary = false,
                onClick = onDismiss
            )
            Spacer(modifier = Modifier.padding(horizontal = CorusSpace.GutterSM))
            CorusPillButton(
                text = stringResource(R.string.action_open),
                onClick = onOpen
            )
        }
    }
}
