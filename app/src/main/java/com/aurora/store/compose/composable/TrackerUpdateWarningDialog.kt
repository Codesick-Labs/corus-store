/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.store.R
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.data.model.ExodusTracker

/** Tracker warning using the shared Corus confirm-dialog grammar. */
@Composable
fun TrackerUpdateWarningDialog(
    trackers: List<ExodusTracker>,
    onConfirm: () -> Unit = {},
    onDismiss: () -> Unit = {}
) {
    val message = stringResource(R.string.tracker_warning_desc) +
        buildString {
            trackers.forEach { tracker ->
                append("\n• ").append(tracker.name)
            }
        }

    CorusConfirmDialog(
        title = stringResource(R.string.tracker_warning_title),
        message = message,
        confirmLabel = stringResource(R.string.action_update_anyway),
        dismissLabel = stringResource(R.string.action_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun TrackerUpdateWarningDialogPreview() {
    TrackerUpdateWarningDialog(
        trackers = listOf(
            ExodusTracker(id = 312, name = "Sample Ads"),
            ExodusTracker(id = 49, name = "Sample Analytics")
        )
    )
}
