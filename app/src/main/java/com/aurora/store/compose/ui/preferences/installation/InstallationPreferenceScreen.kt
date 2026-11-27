/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.preferences.installation

import android.app.admin.DevicePolicyManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusActionRow
import com.aurora.store.compose.composable.CorusAlertDialog
import com.aurora.store.compose.composable.CorusScaffoldHeader
import com.aurora.store.compose.composable.CorusSectionTitle
import com.aurora.store.compose.composable.CorusSettingsPanel
import com.aurora.store.compose.composable.CorusSwitchRow
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCE_AUTO_DELETE
import com.aurora.store.util.save

@Composable
fun InstallationPreferenceScreen(onNavigateTo: (Destination) -> Unit) {
    val context = LocalContext.current
    val devicePolicyManager = context.getSystemService<DevicePolicyManager>()
    val isDeviceOwner = devicePolicyManager?.isDeviceOwnerApp(context.packageName) ?: false

    ScreenContent(
        onNavigateTo = onNavigateTo,
        isDeviceOwner = isDeviceOwner,
        onClearDeviceOwner = {
            @Suppress("DEPRECATION")
            devicePolicyManager?.clearDeviceOwnerApp(context.packageName)
        }
    )
}

@Composable
private fun ScreenContent(
    onNavigateTo: (Destination) -> Unit = {},
    isDeviceOwner: Boolean = false,
    onClearDeviceOwner: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = LocalActivity.current as? ComponentActivity
    var autoDelete by remember {
        mutableStateOf(Preferences.getBoolean(context, PREFERENCE_AUTO_DELETE, true))
    }
    var showClearOwnerDialog by remember { mutableStateOf(false) }

    if (showClearOwnerDialog) {
        CorusAlertDialog(
            onDismissRequest = { showClearOwnerDialog = false },
            title = stringResource(R.string.pref_clear_device_owner_title),
            text = {
                Text(
                    text = stringResource(R.string.pref_clear_device_owner_desc),
                    style = CorusType.BodyMd
                )
            },
            confirmLabel = stringResource(android.R.string.ok),
            onConfirm = {
                showClearOwnerDialog = false
                onClearDeviceOwner()
            },
            dismissLabel = stringResource(android.R.string.cancel),
            onDismiss = { showClearOwnerDialog = false }
        )
    }

    Scaffold(
        topBar = {
            CorusScaffoldHeader(
                title = stringResource(R.string.title_installation),
                subtitle = stringResource(R.string.pref_install_mode_summary),
                backLabel = stringResource(R.string.notifications_back_home),
                onBack = { activity?.onBackPressedDispatcher?.onBackPressed() }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .widthIn(max = 1024.dp)
                .padding(horizontal = CorusSpace.PageMargin)
                .padding(bottom = CorusSpace.PageMargin),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.Section)
        ) {
            item {
                CorusSettingsPanel {
                    CorusActionRow(
                        title = stringResource(R.string.pref_install_mode_title),
                        subtitle = stringResource(R.string.pref_install_mode_summary),
                        onClick = { onNavigateTo(Destination.Installer) }
                    )
                }
            }

            item { CorusSectionTitle(text = stringResource(R.string.pref_common_extra)) }
            item {
                CorusSettingsPanel {
                    CorusSwitchRow(
                        title = stringResource(R.string.pref_install_delete_title),
                        subtitle = stringResource(R.string.pref_install_delete_summary),
                        checked = autoDelete,
                        onCheckedChange = { checked ->
                            autoDelete = checked
                            context.save(PREFERENCE_AUTO_DELETE, checked)
                        }
                    )
                    if (isDeviceOwner) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        CorusActionRow(
                            title = stringResource(R.string.pref_clear_device_owner_title),
                            subtitle = stringResource(R.string.pref_clear_device_owner_summary),
                            onClick = { showClearOwnerDialog = true }
                        )
                    }
                }
            }
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun InstallationPreferenceScreenPreview() {
    ScreenContent()
}
