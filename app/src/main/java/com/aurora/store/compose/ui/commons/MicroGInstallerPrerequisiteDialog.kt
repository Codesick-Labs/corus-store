/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.commons

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.Constants.PACKAGE_NAME_GMS
import com.aurora.extensions.TAG
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

private const val MICROG_SETTINGS_ACTIVITY = "org.microg.gms.ui.SettingsActivity"

/**
 * Dialog informing users about the prerequisite for using the microG installer
 * @param onConfirm Callback on confirmation
 * @param onDismiss Callback on dismissal
 */
@Composable
fun MicroGInstallerPrerequisiteDialog(onConfirm: () -> Unit = {}, onDismiss: () -> Unit = {}) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text(
                text = stringResource(R.string.microg_installer_prerequisite_title),
                style = CorusType.HeadlineMd
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                Text(
                    text = stringResource(R.string.microg_installer_prerequisite_desc),
                    style = CorusType.BodyMd
                )
                CorusPillButton(
                    text = stringResource(R.string.microg_installer_open_settings),
                    primary = false,
                    onClick = {
                        try {
                            context.startActivity(
                                Intent().apply {
                                    component = ComponentName(
                                        PACKAGE_NAME_GMS,
                                        MICROG_SETTINGS_ACTIVITY
                                    )
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        } catch (_: ActivityNotFoundException) {
                            Log.i(TAG, "Unable to launch microG settings")
                        }
                    }
                )
            }
        },
        confirmButton = {
            CorusPillButton(
                text = stringResource(R.string.action_ok),
                onClick = onConfirm
            )
        },
        dismissButton = {
            CorusPillButton(
                text = stringResource(R.string.action_cancel),
                primary = false,
                onClick = onDismiss
            )
        }
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun MicroGInstallerPrerequisiteDialogPreview() {
    MicroGInstallerPrerequisiteDialog()
}
