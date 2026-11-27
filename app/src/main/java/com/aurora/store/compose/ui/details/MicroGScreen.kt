/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.extensions.adaptiveNavigationIcon
import com.aurora.extensions.isWindowCompact
import com.aurora.extensions.toast
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.MicroG
import com.aurora.store.compose.composable.ScrollHint
import com.aurora.store.compose.composable.TopAppBar
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.data.model.PermissionType
import com.aurora.store.data.providers.PermissionProvider
import com.aurora.store.viewmodel.details.AppDetailsViewModel
import com.aurora.store.viewmodel.onboarding.MicroGUIState
import com.aurora.store.viewmodel.onboarding.MicroGViewModel

@Composable
fun MicroGScreen(
    packageName: String,
    onProceed: () -> Unit,
    appDetailsViewModel: AppDetailsViewModel = hiltViewModel(key = packageName),
    viewModel: MicroGViewModel = hiltViewModel(),
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2()
) {
    val app by appDetailsViewModel.app.collectAsStateWithLifecycle()
    val topAppBarTitle = when {
        windowAdaptiveInfo.isWindowCompact -> app?.displayName
        else -> stringResource(R.string.onboarding_title_gsf)
    }

    ScreenContent(
        topAppBarTitle = topAppBarTitle,
        uiState = viewModel.uiState,
        onInstall = { viewModel.downloadMicroG() },
        onRetry = { viewModel.retryDownload() },
        onProceed = onProceed
    )
}

@Composable
private fun ScreenContent(
    topAppBarTitle: String? = null,
    uiState: MicroGUIState = MicroGUIState(),
    onInstall: () -> Unit = {},
    onRetry: () -> Unit = {},
    onProceed: () -> Unit = {},
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2()
) {
    val activity = LocalActivity.current as? ComponentActivity
    val context = LocalContext.current
    val listState = rememberLazyListState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = topAppBarTitle,
                navigationIcon = windowAdaptiveInfo.adaptiveNavigationIcon
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .navigationBarsPadding()
                    .padding(
                        horizontal = CorusSpace.PageMargin,
                        vertical = CorusSpace.GutterSM
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                ) {
                    CorusPillButton(
                        modifier = Modifier.weight(1F),
                        text = stringResource(R.string.action_cancel),
                        primary = false,
                        onClick = { activity?.onBackPressedDispatcher?.onBackPressed() }
                    )

                    CorusPillButton(
                        modifier = Modifier.weight(1F),
                        text = if (uiState.isInstalled) {
                            stringResource(R.string.action_install)
                        } else {
                            stringResource(R.string.action_ignore)
                        },
                        enabled = !uiState.isInProgress,
                        onClick = onProceed
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = CorusSpace.PageMargin),
                state = listState
            ) {
                item {
                    MicroG(
                        modifier = Modifier.fillMaxWidth(),
                        onInstall = {
                            when {
                                PermissionProvider.isGranted(
                                    context,
                                    PermissionType.INSTALL_UNKNOWN_APPS
                                ) -> {
                                    onInstall()
                                }

                                else -> context.toast(R.string.permissions_denied)
                            }
                        },
                        onRetry = onRetry,
                        uiState = uiState
                    )
                }
            }

            ScrollHint(
                listState = listState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun MicroGScreenPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    ScreenContent(topAppBarTitle = app.displayName)
}
