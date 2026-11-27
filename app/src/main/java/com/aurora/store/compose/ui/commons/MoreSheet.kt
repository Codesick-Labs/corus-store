/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.commons

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusAccountIdentity
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.data.model.AppSource
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.sheets.CorusOverlayActionRow
import com.aurora.store.compose.ui.sheets.CorusOverlayDialog
import com.aurora.store.compose.ui.sheets.CorusOverlayDivider
import com.aurora.store.compose.ui.sheets.CorusOverlayTitleRow
import com.aurora.store.viewmodel.commons.MoreViewModel

private data class MoreItem(
    @StringRes val titleRes: Int,
    @DrawableRes val iconRes: Int,
    val onClick: () -> Unit
)

/** Large-screen account and utilities panel. Navigation flows through [onNavigateTo]. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun MoreSheet(
    onDismiss: () -> Unit,
    onNavigateTo: (Destination) -> Unit = {},
    viewModel: MoreViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val account by viewModel.accountPresentation.collectAsStateWithLifecycle()
    val name = if (account.isAnonymous) {
        stringResource(R.string.account_anonymous)
    } else {
        account.displayName?.takeIf { it.isNotBlank() }
            ?: account.email.ifBlank { stringResource(R.string.account_google) }
    }
    val subtitle = if (account.isAnonymous) {
        stringResource(R.string.manage_account)
    } else {
        account.email.ifBlank { stringResource(R.string.status_unavailable) }
    }

    val items = listOf(
        MoreItem(R.string.library_title, R.drawable.ic_apps) {
            onNavigateTo(Destination.Installed)
        },
        MoreItem(R.string.title_blacklist_manager, R.drawable.ic_blacklist) {
            onNavigateTo(Destination.Blacklist)
        },
        MoreItem(R.string.title_favourites_manager, R.drawable.ic_favorite_checked) {
            onNavigateTo(Destination.Favourite)
        },
        MoreItem(R.string.title_spoof_manager, R.drawable.ic_spoof) {
            onNavigateTo(Destination.Spoof)
        },
        MoreItem(R.string.title_settings, R.drawable.ic_menu_settings) {
            onNavigateTo(Destination.Settings)
        },
        MoreItem(R.string.corus_navigation_map, R.drawable.ic_map_marker) {
            onNavigateTo(Destination.NavigationMap)
        },
        MoreItem(R.string.corus_store_details, R.drawable.ic_apps) {
            onNavigateTo(
                Destination.AppDetails(context.packageName, AppSource.GITHUB)
            )
        },
        MoreItem(R.string.title_about, R.drawable.ic_menu_about) {
            onNavigateTo(Destination.About)
        }
    )

    CorusOverlayDialog(
        onDismiss = onDismiss,
        maxWidth = CorusSize.ContentMaxWidth,
        maxHeight = 760.dp,
        verticalSpacing = CorusSpace.GutterMD
    ) {
        CorusOverlayTitleRow(
            title = stringResource(R.string.title_more),
            iconRes = R.drawable.ic_more_vert
        )

        CorusAccountIdentity(
            label = name,
            subtitle = subtitle,
            avatarUrl = account.avatarUrl,
            compact = true,
            onClick = {
                onNavigateTo(Destination.Accounts)
                onDismiss()
            }
        )

        CorusOverlayDivider()

        Text(
            text = stringResource(R.string.corus_nav_library_group),
            style = CorusType.TitleMd,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            maxItemsInEachRow = 3,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            items.forEach { item ->
                CorusOverlayActionRow(
                    label = stringResource(item.titleRes),
                    iconRes = item.iconRes,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = CorusSize.SearchHeight),
                    onClick = {
                        item.onClick()
                        onDismiss()
                    }
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            CorusPillButton(
                text = stringResource(R.string.action_close),
                primary = false,
                onClick = onDismiss
            )
        }
    }
}
