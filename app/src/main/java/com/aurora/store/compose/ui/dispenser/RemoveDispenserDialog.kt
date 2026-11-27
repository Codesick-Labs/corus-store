/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.dispenser

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusConfirmDialog

/**
 * Dialog for removing a token dispenser
 * @param onRemove Callback on removing a dispenser
 * @param onDismiss Callback on dismiss
 */
@Composable
fun RemoveDispenserDialog(url: String, onRemove: () -> Unit = {}, onDismiss: () -> Unit = {}) {
    CorusConfirmDialog(
        title = stringResource(R.string.remove_dispenser_title),
        message = stringResource(R.string.remove_dispenser_summary, url),
        confirmLabel = stringResource(R.string.remove),
        dismissLabel = stringResource(android.R.string.cancel),
        onConfirm = onRemove,
        onDismiss = onDismiss
    )
}

@Preview
@Composable
private fun RemoveDispenserDialogPreview() {
    RemoveDispenserDialog(url = "https://example.com/corus-store/auth/")
}
