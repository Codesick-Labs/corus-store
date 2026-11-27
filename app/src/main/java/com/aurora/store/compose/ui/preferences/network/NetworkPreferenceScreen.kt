/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.preferences.network

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.CorusActionRow
import com.aurora.store.compose.composable.CorusAlertDialog
import com.aurora.store.compose.composable.CorusScaffoldHeader
import com.aurora.store.compose.composable.CorusSectionTitle
import com.aurora.store.compose.composable.CorusSettingsPanel
import com.aurora.store.compose.composable.CorusSwitchRow
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.commons.ForceRestartDialog
import com.aurora.store.util.CommonUtil
import com.aurora.store.util.MicroGAuth
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCE_MICROG_AUTH
import com.aurora.store.util.Preferences.PREFERENCE_PROXY_INFO
import com.aurora.store.util.Preferences.PREFERENCE_PROXY_URL
import com.aurora.store.util.Preferences.PREFERENCE_VENDING_VERSION
import com.aurora.store.util.remove
import com.aurora.store.util.save
import com.aurora.store.viewmodel.preferences.ProxyURLViewModel
import com.jakewharton.processphoenix.ProcessPhoenix

@Composable
fun NetworkPreferenceScreen(
    onNavigateTo: (Destination) -> Unit,
    viewModel: ProxyURLViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val hasNativeProvider = MicroGAuth.isInstalled(context)

    ScreenContent(
        onNavigateTo = onNavigateTo,
        hasNativeProvider = hasNativeProvider,
        onSaveProxyUrl = { url ->
            val proxyInfo = CommonUtil.parseProxyUrl(url)
            if (proxyInfo != null) {
                context.save(PREFERENCE_PROXY_URL, url)
                context.save(PREFERENCE_PROXY_INFO, viewModel.json.encodeToString(proxyInfo))
                true
            } else {
                false
            }
        },
        onDeleteProxyUrl = {
            Preferences.remove(context, PREFERENCE_PROXY_URL)
            Preferences.remove(context, PREFERENCE_PROXY_INFO)
        }
    )
}

@Composable
private fun ScreenContent(
    onNavigateTo: (Destination) -> Unit = {},
    hasNativeProvider: Boolean = false,
    onSaveProxyUrl: (String) -> Boolean = { false },
    onDeleteProxyUrl: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = LocalActivity.current as? ComponentActivity

    val vendingEntries = stringArrayResource(R.array.pref_vending_version)
    var vendingVersion by remember {
        mutableIntStateOf(Preferences.getInteger(context, PREFERENCE_VENDING_VERSION))
    }
    var microGAuth by remember {
        mutableStateOf(Preferences.getBoolean(context, PREFERENCE_MICROG_AUTH, true))
    }
    var showProxyDialog by remember { mutableStateOf(false) }
    var showVendingDialog by remember { mutableStateOf(false) }
    var showForceRestartDialog by remember { mutableStateOf(false) }

    if (showForceRestartDialog) {
        ForceRestartDialog(
            onConfirm = { ProcessPhoenix.triggerRebirth(context) },
            onDismiss = { showForceRestartDialog = false }
        )
    }

    if (showProxyDialog) {
        ProxyURLDialog(
            currentUrl = Preferences.getString(context, PREFERENCE_PROXY_URL),
            onSave = { url ->
                showProxyDialog = false
                if (onSaveProxyUrl(url)) {
                    showForceRestartDialog = true
                }
            },
            onDelete = {
                showProxyDialog = false
                onDeleteProxyUrl()
                showForceRestartDialog = true
            },
            onDismiss = { showProxyDialog = false }
        )
    }

    if (showVendingDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.pref_vending_version_title),
            options = vendingEntries.toList(),
            selected = vendingVersion,
            onSelect = { index ->
                vendingVersion = index
                context.save(PREFERENCE_VENDING_VERSION, index)
                showVendingDialog = false
            },
            onDismiss = { showVendingDialog = false }
        )
    }

    Scaffold(
        topBar = {
            CorusScaffoldHeader(
                title = stringResource(R.string.pref_network_title),
                subtitle = stringResource(R.string.pref_network_proxy_desc),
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
                        title = stringResource(R.string.pref_dispenser_title),
                        subtitle = stringResource(R.string.pref_dispenser_summary),
                        onClick = { onNavigateTo(Destination.Dispenser) }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    CorusActionRow(
                        title = stringResource(R.string.pref_network_proxy_url),
                        subtitle = stringResource(R.string.pref_network_proxy_desc),
                        onClick = { showProxyDialog = true }
                    )
                }
            }

            item { CorusSectionTitle(text = stringResource(R.string.pref_common_extra)) }
            item {
                CorusSettingsPanel {
                    if (hasNativeProvider) {
                        CorusSwitchRow(
                            title = stringResource(R.string.pref_network_native_login_title),
                            subtitle = stringResource(R.string.pref_network_native_login_desc),
                            checked = microGAuth,
                            onCheckedChange = { checked ->
                                microGAuth = checked
                                context.save(PREFERENCE_MICROG_AUTH, checked)
                            }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    }
                    CorusActionRow(
                        title = stringResource(R.string.pref_vending_version_title),
                        subtitle = vendingEntries.getOrElse(vendingVersion) { "" },
                        onClick = { showVendingDialog = true }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProxyURLDialog(
    currentUrl: String,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var url by remember { mutableStateOf(currentUrl) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text(
                text = stringResource(R.string.pref_network_proxy_url),
                style = CorusType.HeadlineMd
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)) {
                Text(
                    text = stringResource(R.string.pref_network_proxy_url_message),
                    style = CorusType.BodyMd
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(R.string.pref_network_proxy_url_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    textStyle = CorusType.BodyMd,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            CorusPillButton(
                text = stringResource(R.string.set),
                enabled = url.isNotBlank(),
                onClick = { onSave(url.trim()) }
            )
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (currentUrl.isNotBlank()) {
                    CorusPillButton(
                        text = stringResource(R.string.disable),
                        primary = false,
                        onClick = onDelete
                    )
                    Spacer(modifier = Modifier.width(CorusSpace.GutterSM))
                }
                CorusPillButton(
                    text = stringResource(android.R.string.cancel),
                    primary = false,
                    onClick = onDismiss
                )
            }
        }
    )
}

@Composable
internal fun SingleChoiceDialog(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    CorusAlertDialog(
        onDismissRequest = onDismiss,
        title = title,
        text = {
            Column(
                modifier = Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                options.forEachIndexed { index, option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .corusTvClickable(onClick = { onSelect(index) })
                            .semantics { role = Role.RadioButton }
                            .padding(vertical = CorusSpace.GutterSM),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = index == selected,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(CorusSpace.GutterSM))
                        Text(text = option, style = CorusType.BodyMd)
                    }
                }
            }
        },
        confirmLabel = stringResource(android.R.string.ok),
        onConfirm = onDismiss,
        dismissLabel = stringResource(android.R.string.cancel),
        onDismiss = onDismiss
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun NetworkPreferenceScreenPreview() {
    ScreenContent(hasNativeProvider = true)
}
