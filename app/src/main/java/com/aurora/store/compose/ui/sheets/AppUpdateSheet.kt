/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.extensions.openInfo
import com.aurora.extensions.toast
import com.aurora.store.AuroraApp
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.event.BusEvent
import com.aurora.store.data.installer.AppInstaller
import com.aurora.store.data.room.account.Account
import com.aurora.store.data.room.update.Update
import com.aurora.store.viewmodel.sheets.AppUpdateViewModel

/** Corus elevated-card update actions overlay. */
@Composable
fun AppUpdateSheet(
    update: Update,
    onDismiss: () -> Unit,
    onNavigateTo: (Destination) -> Unit = {},
    viewModel: AppUpdateViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val isBlacklisted = viewModel.blacklistProvider.isBlacklisted(update.packageName)
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    var showAccounts by remember { mutableStateOf(false) }

    CorusOverlayDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            CorusOverlayTitleRow(
                title = stringResource(R.string.corus_review_updates),
                iconRes = R.drawable.ic_help,
                trailing = {
                    CorusPillButton(
                        text = stringResource(R.string.action_back),
                        primary = false,
                        onClick = onDismiss
                    )
                }
            )

            AppHeader(
                update = update,
                onShowDetails = {
                    onNavigateTo(Destination.AppDetails(update.packageName, update.source))
                    onDismiss()
                }
            )

            if (update.changelog.isNotEmpty()) {
                ChangelogSection(html = update.changelog)
            }

            CorusOverlayDivider()

            Item(
                label = stringResource(R.string.action_ignore_all),
                iconRes = R.drawable.ic_filter,
                onClick = {
                    viewModel.ignoreAllUpdates(update.packageName, update.source)
                    onDismiss()
                }
            )

            Item(
                label = stringResource(R.string.action_ignore_version, update.versionName),
                iconRes = R.drawable.ic_filter,
                onClick = {
                    viewModel.ignoreVersion(update.packageName, update.versionCode, update.source)
                    onDismiss()
                }
            )

            if (accounts.size > 1) {
                CorusOverlayDivider()
                AccountAccordion(
                    expanded = showAccounts,
                    onToggle = { showAccounts = !showAccounts },
                    accounts = accounts,
                    onSelect = { account ->
                        viewModel.updateWithAccount(update, account.id)
                        onDismiss()
                    }
                )
            }

            CorusOverlayDivider()

            Item(
                label = stringResource(
                    if (isBlacklisted) R.string.action_whitelist else R.string.action_blacklist_add
                ),
                iconRes = R.drawable.ic_blacklist,
                onClick = {
                    if (isBlacklisted) {
                        viewModel.blacklistProvider.whitelist(update.packageName)
                        context.toast(R.string.toast_apk_whitelisted)
                    } else {
                        viewModel.blacklistProvider.blacklist(update.packageName)
                        context.toast(R.string.toast_apk_blacklisted)
                    }
                    AuroraApp.events.send(BusEvent.Blacklisted(update.packageName))
                    onDismiss()
                }
            )

            Item(
                label = stringResource(R.string.action_uninstall),
                iconRes = R.drawable.ic_disclaimer,
                destructive = true,
                onClick = {
                    AppInstaller.uninstall(context, update.packageName)
                    onDismiss()
                }
            )

            Item(
                label = stringResource(R.string.action_info),
                iconRes = R.drawable.ic_help,
                onClick = {
                    context.openInfo(update.packageName)
                    onDismiss()
                }
            )
        }
    }
}

@Composable
private fun AppHeader(update: Update, onShowDetails: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(update.iconURL)
                .crossfade(true)
                .build(),
            contentDescription = null,
            modifier = Modifier
                .requiredSize(64.dp)
                .clip(RoundedCornerShape(CorusRadius.MD))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = update.displayName,
                style = CorusType.TitleLg,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = update.packageName,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.version, update.versionName, update.versionCode),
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

@Composable
private fun Item(label: String, iconRes: Int, onClick: () -> Unit, destructive: Boolean = false) {
    CorusOverlayActionRow(
        label = label,
        iconRes = iconRes,
        destructive = destructive,
        onClick = onClick
    )
}

/** Expandable "update using another account" row. */
@Composable
private fun AccountAccordion(
    expanded: Boolean,
    onToggle: () -> Unit,
    accounts: List<Account>,
    onSelect: (Account) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.MD),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
            .corusTvClickable(onClick = onToggle)
            .padding(horizontal = CorusSpace.GutterMD, vertical = CorusSpace.GutterSM),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.action_switch_account),
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSurface
        )
        Icon(
            painter = painterResource(
                if (expanded) R.drawable.ic_keyboard_arrow_up else R.drawable.ic_keyboard_arrow_down
            ),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(CorusRadius.MD)
                )
                .padding(vertical = CorusSpace.GutterXS)
        ) {
            accounts.forEachIndexed { index, account ->
                if (index > 0) CorusOverlayDivider()

                val suffix = if (account.isDefault) {
                    " · " + stringResource(R.string.account_default)
                } else {
                    " · " + account.email
                }
                val name = if (account.isAnonymous) {
                    stringResource(R.string.account_anonymous)
                } else {
                    account.displayName ?: account.email
                }

                Text(
                    text = name + suffix,
                    style = CorusType.LabelLg,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .corusTvClickable { onSelect(account) }
                        .padding(
                            horizontal = CorusSpace.GutterMD,
                            vertical = CorusSpace.GutterSM
                        )
                )
            }
        }
    }
}

@Composable
private fun ChangelogSection(html: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
    ) {
        CorusOverlayTitleRow(
            title = stringResource(R.string.details_changelog),
            iconRes = R.drawable.ic_help
        )
        Text(
            text = AnnotatedString.fromHtml(html),
            style = CorusType.BodyMd,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 32.dp)
        )
    }
}
