/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.store.R
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.room.account.Account

/**
 * Corus account row: a surface-container card with a primary-container avatar,
 * title-md / body-md copy and a pill for the default account.
 */
@Composable
fun AccountListItem(account: Account, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val avatarSize = CorusSpace.GutterLG * 2f

    AuroraListItem(
        modifier = modifier,
        headline = if (account.isAnonymous) {
            stringResource(R.string.account_anonymous)
        } else {
            account.displayName ?: account.email
        },
        supporting = account.email,
        onClick = onClick,
        leading = {
            Box(
                modifier = Modifier
                    .requiredSize(avatarSize)
                    .clip(RoundedCornerShape(CorusRadius.Full))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .crossfade(true)
                        .data(account.profilePicUrl ?: R.mipmap.ic_launcher)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .requiredSize(avatarSize)
                        .clip(RoundedCornerShape(CorusRadius.Full))
                )
            }
        },
        trailing = {
            if (account.isDefault) {
                Text(
                    text = stringResource(R.string.account_default),
                    style = CorusType.LabelSm,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(CorusRadius.Full))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(
                            horizontal = CorusSpace.GutterMD,
                            vertical = CorusSpace.GutterXS
                        )
                )
            }
        }
    )
}
