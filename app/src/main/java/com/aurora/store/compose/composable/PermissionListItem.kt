/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.model.Permission
import com.aurora.store.data.model.PermissionType

@Composable
fun PermissionListItem(
    modifier: Modifier = Modifier,
    permission: Permission,
    onAction: () -> Unit = {}
) {
    AuroraListItem(
        modifier = modifier,
        headline = permission.title,
        supporting = permission.subtitle,
        headlineStyle = CorusType.TitleMd,
        trailing = {
            CorusPillButton(
                text = stringResource(
                    if (permission.isGranted) {
                        R.string.action_granted
                    } else {
                        R.string.action_grant
                    }
                ),
                primary = !permission.isGranted,
                enabled = !permission.isGranted,
                onClick = onAction
            )
        }
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun PermissionListItemPreview() {
    PermissionListItem(
        permission = Permission(
            PermissionType.STORAGE_MANAGER,
            stringResource(R.string.onboarding_permission_esm),
            stringResource(R.string.onboarding_permission_esa_desc),
            false
        )
    )
}
