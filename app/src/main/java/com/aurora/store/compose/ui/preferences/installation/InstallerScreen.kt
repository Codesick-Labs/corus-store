/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.preferences.installation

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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.store.R
import com.aurora.store.compose.composable.InstallerListItem
import com.aurora.store.compose.composable.CorusScaffoldHeader
import com.aurora.store.compose.composable.CorusSettingsPanel
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.ui.commons.MicroGInstallerPrerequisiteDialog
import com.aurora.store.data.installer.AppInstaller
import com.aurora.store.data.installer.SessionInstaller
import com.aurora.store.data.model.Installer
import com.aurora.store.data.model.InstallerInfo
import com.aurora.store.viewmodel.preferences.InstallerViewModel

@Composable
fun InstallerScreen(viewModel: InstallerViewModel = hiltViewModel()) {
    val currentInstallerId by viewModel.currentInstaller.collectAsStateWithLifecycle()
    val snackBarHostState = remember { SnackbarHostState() }

    LaunchedEffect(key1 = Unit) {
        viewModel.error.collect { error ->
            snackBarHostState.showSnackbar(message = error)
        }
    }

    ScreenContent(
        snackBarHostState = snackBarHostState,
        currentInstaller = Installer.entries[currentInstallerId],
        availableInstallers = AppInstaller.getAvailableInstallersInfo(LocalContext.current),
        onInstallerSelected = { installer -> viewModel.save(installer) }
    )
}

@Composable
private fun ScreenContent(
    snackBarHostState: SnackbarHostState = SnackbarHostState(),
    currentInstaller: Installer = Installer.SESSION,
    availableInstallers: List<InstallerInfo> = emptyList(),
    onInstallerSelected: (installer: Installer) -> Unit = {}
) {
    val snackBarHostState = remember { snackBarHostState }
    val activity = LocalActivity.current as? ComponentActivity
    var showMicroGPrerequisite by remember { mutableStateOf(false) }

    if (showMicroGPrerequisite) {
        MicroGInstallerPrerequisiteDialog(
            onConfirm = {
                showMicroGPrerequisite = false
                onInstallerSelected(Installer.MICROG)
            },
            onDismiss = { showMicroGPrerequisite = false }
        )
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackBarHostState)
        },
        topBar = {
            CorusScaffoldHeader(
                title = stringResource(R.string.pref_install_mode_title),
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
                    availableInstallers.forEachIndexed { index, installerInfo ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant
                                    .copy(alpha = 0.4f)
                            )
                        }
                        InstallerListItem(
                            installerInfo = installerInfo,
                            isSelected = installerInfo.installer == currentInstaller,
                            onClick = {
                                if (installerInfo.installer == Installer.MICROG) {
                                    showMicroGPrerequisite = true
                                } else {
                                    onInstallerSelected(installerInfo.installer)
                                }
                            }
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
private fun InstallerScreenPreview() {
    ScreenContent(
        availableInstallers = listOf(SessionInstaller.installerInfo)
    )
}
