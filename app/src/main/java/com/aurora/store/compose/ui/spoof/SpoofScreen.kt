/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.spoof

import android.net.Uri
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aurora.Constants
import com.aurora.extensions.toast
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.CorusTabRow
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.spoof.menu.MenuItem
import com.aurora.store.compose.ui.spoof.menu.SpoofMenu
import com.aurora.store.compose.ui.spoof.navigation.SpoofPage
import com.aurora.store.viewmodel.spoof.SpoofViewModel
import kotlinx.coroutines.launch

@Composable
fun SpoofScreen(onNavigateTo: (Destination) -> Unit, viewModel: SpoofViewModel = hiltViewModel()) {
    ScreenContent(
        onNavigateTo = onNavigateTo,
        onDeviceSpoofImport = { uri -> viewModel.importDeviceSpoof(uri) },
        onDeviceSpoofExport = { uri -> viewModel.exportDeviceSpoof(uri) },
        onLogout = { viewModel.logout() }
    )
}

@Composable
private fun ScreenContent(
    pages: List<SpoofPage> = listOf(SpoofPage.DEVICE, SpoofPage.LOCALE),
    onNavigateTo: (Destination) -> Unit = {},
    onDeviceSpoofImport: (uri: Uri) -> Unit = {},
    onDeviceSpoofExport: (uri: Uri) -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackBarHostState = remember { SnackbarHostState() }
    val pagerState = rememberPagerState { pages.size }

    val docImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = {
            if (it != null) {
                onDeviceSpoofImport(it)
            } else {
                context.toast(R.string.toast_import_failed)
            }
        }
    )
    val docExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(Constants.PROPERTIES_EXPORT_MIME_TYPE),
        onResult = {
            if (it != null) {
                onDeviceSpoofExport(it)
            } else {
                context.toast(R.string.toast_export_failed)
            }
        }
    )

    fun onRequestNavigateToSplash() {
        coroutineScope.launch {
            val result = snackBarHostState.showSnackbar(
                message = context.getString(R.string.force_restart_snack),
                actionLabel = context.getString(R.string.action_restart),
                duration = SnackbarDuration.Indefinite
            )
            when (result) {
                SnackbarResult.ActionPerformed -> {
                    onLogout()
                    onNavigateTo(Destination.Splash())
                }

                else -> Unit
            }
        }
    }

    @Composable
    fun SetupMenu() {
        SpoofMenu { menuItem ->
            when (menuItem) {
                MenuItem.IMPORT -> {
                    docImportLauncher.launch(arrayOf(Constants.PROPERTIES_IMPORT_MIME_TYPE))
                }

                MenuItem.EXPORT -> {
                    docExportLauncher.launch(
                        "aurora_store_${Build.BRAND}_${Build.DEVICE}.properties"
                    )
                }
            }
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackBarHostState)
        },
        topBar = {
            SpoofHeader(actions = { SetupMenu() })
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CorusSpace.PageMargin)
                    .padding(top = CorusSpace.GutterLG, bottom = CorusSpace.GutterMD),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                Text(
                    text = stringResource(R.string.title_spoof_manager),
                    style = CorusType.HeadlineLg,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.spoof_apply),
                    style = CorusType.BodyLg,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            CorusTabRow(
                labels = pages.map { page -> stringResource(page.localized) },
                selectedTabIndex = pagerState.currentPage,
                onTabClick = { index ->
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(index)
                    }
                }
            )
            HorizontalPager(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                state = pagerState,
                verticalAlignment = Alignment.Top
            ) { page ->
                when (pages[page]) {
                    SpoofPage.DEVICE -> DevicePage(
                        onRequestNavigateToSplash = ::onRequestNavigateToSplash
                    )

                    SpoofPage.LOCALE -> LocalePage(
                        onRequestNavigateToSplash = ::onRequestNavigateToSplash
                    )
                }
            }
        }
    }
}

/** Contextual Corus header: 48 dp sides, 32 dp top and 24 dp bottom. */
@Composable
private fun SpoofHeader(actions: @Composable () -> Unit = {}) {
    val activity = LocalActivity.current as? ComponentActivity

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(
                start = CorusSpace.PageMargin,
                end = CorusSpace.PageMargin,
                top = CorusSpace.GutterXL,
                bottom = CorusSpace.GutterLG
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            CorusPillButton(
                text = stringResource(R.string.notifications_back_home),
                primary = false,
                onClick = { activity?.onBackPressedDispatcher?.onBackPressed() }
            )
            Text(
                text = stringResource(R.string.title_spoof_manager),
                style = CorusType.TitleLg,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        actions()
    }
}
