/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusIconAction
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.model.AppState

/**
 * Menu for the app details screen
 * @param modifier The modifier to be applied to the composable
 * @param onMenuItemClicked Callback when a menu item has been clicked
 * @see MenuItem
 */
@Composable
fun AppDetailsMenu(
    modifier: Modifier = Modifier,
    state: AppState = AppState.Unavailable,
    isFavorite: Boolean = false,
    isExpanded: Boolean = false,
    canManualDownload: Boolean = true,
    canUseOtherAccount: Boolean = false,
    onMenuItemClicked: (menuItem: MenuItem) -> Unit = {}
) {
    var expanded by remember { mutableStateOf(isExpanded) }

    fun onClick(menuItem: MenuItem) {
        onMenuItemClicked(menuItem)
        expanded = false
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        CorusIconAction(
            iconRes = if (isFavorite) {
                R.drawable.ic_favorite_checked
            } else {
                R.drawable.ic_favorite_unchecked
            },
            labelRes = R.string.action_favourite,
            onClick = { onClick(MenuItem.FAVORITE) }
        )
        CorusIconAction(
            iconRes = R.drawable.ic_share,
            labelRes = R.string.action_share,
            onClick = { onClick(MenuItem.SHARE) }
        )
        CorusIconAction(
            iconRes = R.drawable.ic_more_vert,
            labelRes = R.string.menu,
            onClick = { expanded = true }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(CorusRadius.MD),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp
        ) {
            CorusMenuItem(
                label = stringResource(R.string.title_manual_download),
                enabled = canManualDownload && !state.inProgress(),
                onClick = { onClick(MenuItem.MANUAL_DOWNLOAD) }
            )
            CorusMenuItem(
                label = stringResource(R.string.action_switch_account),
                enabled = canUseOtherAccount && !state.inProgress(),
                onClick = { onClick(MenuItem.INSTALL_OTHER_ACCOUNT) }
            )
            CorusMenuItem(
                label = stringResource(R.string.action_info),
                enabled = state is AppState.Installed || state is AppState.Updatable,
                onClick = { onClick(MenuItem.APP_INFO) }
            )
            CorusMenuItem(
                label = stringResource(R.string.action_home_screen),
                enabled = state is AppState.Installed || state is AppState.Updatable,
                onClick = { onClick(MenuItem.ADD_TO_HOME) }
            )
        }
    }
}

@Composable
private fun CorusMenuItem(label: String, enabled: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = CorusType.LabelLg,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        },
        enabled = enabled,
        onClick = onClick
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun AppDetailsMenuPreview() {
    Row(horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)) {
        AppDetailsMenu(isFavorite = true, isExpanded = true)
    }
}
