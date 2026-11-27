/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.extensions.copyToClipBoard
import com.aurora.extensions.toast
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusAttributeItem
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

/** Corus elevated-card install error overlay. */
@Composable
fun InstallErrorSheet(
    app: App,
    error: String?,
    extra: String?,
    isAnonymous: Boolean = true,
    onBuy: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val canBuy = !app.isFree && !isAnonymous

    CorusOverlayDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            CorusOverlayTitleRow(
                title = stringResource(R.string.title_installer),
                iconRes = R.drawable.ic_help,
                trailing = {
                    if (canBuy) {
                        CorusPillButton(
                            text = stringResource(R.string.action_buy, app.price),
                            onClick = onBuy
                        )
                    }
                }
            )

            Header(app = app)

            if (!error.isNullOrBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(CorusRadius.MD)
                        )
                        .padding(CorusSpace.GutterMD),
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_disclaimer),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.requiredSize(24.dp)
                    )
                    Text(
                        text = error,
                        style = CorusType.BodyMd,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CorusPillButton(
                    text = stringResource(R.string.action_copy),
                    primary = false,
                    onClick = {
                        context.copyToClipBoard(listOfNotNull(error, extra).joinToString("\n\n"))
                        context.toast(R.string.toast_clipboard_copied)
                    }
                )
                Spacer(modifier = Modifier.padding(horizontal = CorusSpace.GutterSM))
                CorusPillButton(
                    text = stringResource(R.string.action_ok),
                    onClick = onDismiss
                )
            }
        }
    }
}

@Composable
private fun Header(app: App) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(app.iconArtwork.url)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .requiredSize(64.dp)
                .clip(RoundedCornerShape(CorusRadius.MD))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.displayName,
                style = CorusType.TitleLg,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.developerName,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
    ) {
        CorusAttributeItem(
            label = stringResource(R.string.corus_version_label),
            value = app.versionName,
            modifier = Modifier.weight(1f)
        )
        CorusAttributeItem(
            label = stringResource(R.string.corus_size_label),
            value = app.size.toString(),
            modifier = Modifier.weight(1f)
        )
    }
}
