/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.preferences.updates

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusActionRow
import com.aurora.store.compose.composable.CorusAlertDialog
import com.aurora.store.compose.composable.CorusScaffoldHeader
import com.aurora.store.compose.composable.CorusSectionTitle
import com.aurora.store.compose.composable.CorusSettingsPanel
import com.aurora.store.compose.composable.CorusSwitchRow
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCE_FILTER_AURORA_ONLY
import com.aurora.store.util.Preferences.PREFERENCE_FILTER_INSTALLERS
import com.aurora.store.util.save
import com.aurora.store.viewmodel.all.UpdatesViewModel

@Composable
fun SourceFiltersScreen(viewModel: UpdatesViewModel = hiltViewModel()) {
    ScreenContent(onCheckUpdatesNow = { viewModel.updateHelper.checkUpdatesNow() })
}

@Composable
private fun ScreenContent(onCheckUpdatesNow: () -> Unit = {}) {
    val context = LocalContext.current
    val activity = LocalActivity.current as? ComponentActivity

    var auroraOnly by remember {
        mutableStateOf(Preferences.getBoolean(context, PREFERENCE_FILTER_AURORA_ONLY))
    }
    var installers by remember {
        mutableStateOf(Preferences.getStringSet(context, PREFERENCE_FILTER_INSTALLERS))
    }
    var showAddDialog by remember { mutableStateOf(false) }

    // Trigger a fresh check on the way out so removed/added installers take effect
    // without waiting for the next periodic run.
    DisposableEffect(Unit) {
        onDispose { onCheckUpdatesNow() }
    }

    if (showAddDialog) {
        AddInstallerDialog(
            existing = installers,
            onAdd = { name ->
                installers = installers + name
                context.save(PREFERENCE_FILTER_INSTALLERS, installers)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    Scaffold(
        topBar = {
            CorusScaffoldHeader(
                title = stringResource(R.string.pref_source_filters_title),
                subtitle = stringResource(R.string.pref_source_filters_desc_all),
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
                    CorusSwitchRow(
                        title = stringResource(R.string.source_filters_all),
                        subtitle = stringResource(R.string.pref_source_filters_desc_all),
                        checked = auroraOnly,
                        onCheckedChange = { checked ->
                            auroraOnly = checked
                            context.save(PREFERENCE_FILTER_AURORA_ONLY, checked)
                        }
                    )
                }
            }

            item {
                CorusSectionTitle(text = stringResource(R.string.source_filters_installers_header))
            }
            item {
                CorusSettingsPanel {
                    if (installers.isEmpty()) {
                        Text(
                            text = stringResource(R.string.source_filters_installers_empty),
                            style = CorusType.BodyMd,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(CorusSpace.GutterLG)
                        )
                    } else {
                        installers.toList().forEachIndexed { index, name ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant
                                        .copy(alpha = 0.4f)
                                )
                            }
                            CorusActionRow(
                                title = name,
                                actionLabel = stringResource(R.string.source_filters_remove),
                                onClick = {
                                    installers = installers - name
                                    context.save(PREFERENCE_FILTER_INSTALLERS, installers)
                                }
                            )
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    CorusActionRow(
                        title = stringResource(R.string.source_filters_add),
                        onClick = { showAddDialog = true }
                    )
                }
            }
        }
    }
}

@Composable
private fun AddInstallerDialog(
    existing: Set<String>,
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableStateOf("") }
    val trimmed = value.trim()
    val canAdd = trimmed.isNotEmpty() && trimmed !in existing

    CorusAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.source_filters_add),
        text = {
            OutlinedTextField(
                value = value,
                label = { Text(stringResource(R.string.source_filters_add_dialog_hint)) },
                onValueChange = { value = it },
                singleLine = true,
                textStyle = CorusType.BodyMd
            )
        },
        confirmLabel = stringResource(android.R.string.ok),
        confirmEnabled = canAdd,
        onConfirm = { onAdd(trimmed) },
        dismissLabel = stringResource(R.string.action_cancel),
        onDismiss = onDismiss
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun SourceFiltersScreenPreview() {
    ScreenContent()
}
