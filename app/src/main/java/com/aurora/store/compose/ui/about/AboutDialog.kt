/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.about

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusAlertDialog
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusType

/**
 * Dialog explaining that Corus Store is built by Codesick Labs and uses an Aurora Store-derived
 * backend without any official affiliation.
 * @param onDismiss Callback on dismiss
 */
@Composable
fun AboutDialog(onDismiss: () -> Unit = {}) {
    CorusAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.corus_about_title),
        text = {
            Text(
                text = stringResource(R.string.corus_about_summary),
                style = CorusType.BodyMd
            )
        },
        confirmLabel = stringResource(android.R.string.ok),
        onConfirm = onDismiss
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun AboutDialogPreview() {
    AboutDialog()
}
