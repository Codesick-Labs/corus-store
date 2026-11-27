/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.commons

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusConfirmDialog
import com.aurora.store.compose.preview.ThemePreviewProvider

/**
 * Confirmation dialog for bulk-installing all favourite apps.
 * @param count Number of favourites that will be processed
 * @param onConfirm Callback on confirmation
 * @param onDismiss Callback on dismissal
 */
@Composable
fun InstallFavouritesDialog(
    count: Int = 0,
    onConfirm: () -> Unit = {},
    onDismiss: () -> Unit = {}
) {
    val summary = stringResource(R.string.install_favourites_summary, count)
    val warning = stringResource(R.string.install_favourites_warning)

    CorusConfirmDialog(
        title = stringResource(R.string.title_install_favourites),
        message = "$summary\n\n$warning",
        confirmLabel = stringResource(R.string.action_install),
        dismissLabel = stringResource(R.string.action_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun InstallFavouritesDialogPreview() {
    InstallFavouritesDialog(count = 5)
}
