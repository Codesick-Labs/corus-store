/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.compose.ui.sheets

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.room.account.Account

/** Corus elevated-card account switcher. */
@Composable
fun AccountPickerSheet(
    accounts: List<Account>,
    onSelect: (Account) -> Unit,
    onDismiss: () -> Unit
) {
    CorusOverlayDialog(onDismiss = onDismiss) {
        CorusOverlayTitleRow(
            title = stringResource(R.string.action_switch_account),
            iconRes = R.drawable.ic_account_manager,
            trailing = {
                CorusPillButton(
                    text = stringResource(R.string.action_back),
                    primary = false,
                    onClick = onDismiss
                )
            }
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            accounts.forEachIndexed { index, account ->
                if (index > 0) CorusOverlayDivider()
                AccountRow(account = account, onClick = { onSelect(account) })
            }
        }
    }
}

@Composable
private fun AccountRow(account: Account, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val name = if (account.isAnonymous) {
        stringResource(R.string.account_anonymous)
    } else {
        account.displayName ?: account.email
    }
    val suffix = if (account.isDefault) {
        stringResource(R.string.account_default)
    } else {
        account.email
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.MD),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = CorusSpace.GutterMD, vertical = CorusSpace.GutterSM),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        CorusOverlayAvatar(label = name, modifier = Modifier.requiredSize(40.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = CorusType.LabelLg,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = suffix,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
