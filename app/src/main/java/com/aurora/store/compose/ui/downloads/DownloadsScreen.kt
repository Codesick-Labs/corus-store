/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.downloads

import android.text.format.Formatter
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.aurora.extensions.emptyPagingItems
import com.aurora.extensions.toast
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.ContainedLoadingIndicator
import com.aurora.store.compose.composable.CorusContextHeader
import com.aurora.store.compose.composable.CorusStorageCard
import com.aurora.store.compose.composable.DownloadListItem
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.ui.downloads.menu.DownloadsMenu
import com.aurora.store.compose.ui.downloads.menu.MenuItem
import com.aurora.store.compose.ui.sheets.DownloadActionsSheet
import com.aurora.store.data.model.AppSource
import com.aurora.store.data.model.DownloadStatus
import com.aurora.store.data.model.key
import com.aurora.store.data.room.download.Download
import com.aurora.store.viewmodel.downloads.DownloadsViewModel
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun DownloadsScreen(
    onNavigateTo: (Destination) -> Unit,
    viewModel: DownloadsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val downloads = viewModel.downloads.collectAsLazyPagingItems()
    val storage by viewModel.storageSummary.collectAsStateWithLifecycle()

    val exportMimeType = "application/zip"
    var requestedExport by remember { mutableStateOf<Download?>(null) }
    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(exportMimeType),
        onResult = {
            if (it != null) {
                requestedExport?.let { download -> viewModel.export(download, it) }
            } else {
                context.toast(R.string.failed_apk_export)
            }
            requestedExport = null
        }
    )

    ScreenContent(
        downloads = downloads,
        storedBytes = storage.storedBytes,
        freeBytes = storage.freeBytes,
        onNavigateTo = onNavigateTo,
        onCancelAll = { viewModel.cancelAll() },
        onForceClearAll = { viewModel.clearAll() },
        onClearFinished = { viewModel.clearFinished() },
        onCancel = { packageName, source -> viewModel.cancel(packageName, source) },
        onInstall = { download -> viewModel.install(download) },
        onClear = { download ->
            viewModel.clear(download.packageName, download.versionCode, download.source)
        },
        onExport = { download ->
            requestedExport = download
            documentLauncher.launch("${download.packageName}.zip")
        }
    )
}

@Composable
private fun ScreenContent(
    downloads: LazyPagingItems<Download> = emptyPagingItems(),
    storedBytes: Long = 0L,
    freeBytes: Long = 0L,
    onNavigateTo: (Destination) -> Unit = {},
    onCancel: (packageName: String, source: AppSource) -> Unit = { _, _ -> },
    onClear: (download: Download) -> Unit = {},
    onExport: (download: Download) -> Unit = {},
    onInstall: (download: Download) -> Unit = {},
    onCancelAll: () -> Unit = {},
    onForceClearAll: () -> Unit = {},
    onClearFinished: () -> Unit = {}
) {
    /*
     * Paging3 can invalidate and replay the initial spinner even when keys are
     * unchanged. Keep one initial-load latch so the TV grid does not flicker.
     */
    var initialLoad by remember { mutableStateOf(true) }
    var actionsTarget by remember { mutableStateOf<Download?>(null) }

    val context = LocalContext.current
    val activity = LocalActivity.current as? ComponentActivity
    val usedLabel = "${Formatter.formatShortFileSize(context, storedBytes)} used"
    val freeLabel = "${Formatter.formatShortFileSize(context, freeBytes)} free"
    val usageFraction = if (storedBytes + freeBytes > 0L) {
        storedBytes.toFloat() / (storedBytes + freeBytes).toFloat()
    } else {
        0f
    }
    val historyLabel = stringResource(R.string.corus_download_history, downloads.itemCount)

    actionsTarget?.let { target ->
        DownloadActionsSheet(
            download = target,
            onDismiss = { actionsTarget = null },
            onShowDetails = {
                onNavigateTo(Destination.AppDetails(target.packageName, target.source))
            },
            onCancel = { onCancel(target.packageName, target.source) },
            onInstall = { onInstall(target) },
            onExport = { onExport(target) },
            onClear = { onClear(target) }
        )
    }

    @Composable
    fun SetupMenu() {
        DownloadsMenu { menuItem ->
            when (menuItem) {
                MenuItem.CANCEL_ALL -> onCancelAll()
                MenuItem.FORCE_CLEAR_ALL -> onForceClearAll()
                MenuItem.CLEAR_FINISHED -> onClearFinished()
            }
        }
    }

    Scaffold(
        topBar = {
            CorusContextHeader(
                title = stringResource(R.string.title_download_manager),
                backLabel = stringResource(R.string.notifications_back_home),
                actions = {
                    if (downloads.itemCount != 0) {
                        SetupMenu()
                    }
                },
                onBack = { activity?.onBackPressedDispatcher?.onBackPressed() }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = CorusSize.ContentMaxWidth)
                    .fillMaxSize()
                    .padding(horizontal = CorusSpace.PageMargin)
                    .padding(bottom = CorusSpace.PageMargin + CorusSpace.NavbarClearance),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
            ) {
                CorusStorageCard(
                    title = stringResource(R.string.corus_download_storage),
                    usedLabel = usedLabel,
                    freeLabel = freeLabel,
                    historyLabel = historyLabel,
                    fraction = usageFraction
                )

                when {
                    downloads.loadState.refresh is LoadState.Loading && initialLoad -> {
                        ContainedLoadingIndicator()
                    }

                    else -> {
                        initialLoad = false

                        if (downloads.itemCount == 0) {
                            Placeholder(
                                modifier = Modifier.fillMaxSize(),
                                painter = painterResource(R.drawable.ic_download_manager),
                                message = stringResource(R.string.download_none)
                            )
                        } else {
                            Box(modifier = Modifier.weight(1f)) {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 420.dp),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = CorusSpace.GutterXL),
                                    horizontalArrangement = Arrangement.spacedBy(
                                        CorusSpace.GutterLG
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(
                                        CorusSpace.GutterLG
                                    )
                                ) {
                                    items(
                                        count = downloads.itemCount,
                                        key = downloads.itemKey { it.key }
                                    ) { index ->
                                        downloads[index]?.let { download ->
                                            DownloadListItem(
                                                modifier = Modifier.animateItem(),
                                                download = download,
                                                onClick = { actionsTarget = download }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun DownloadsScreenPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    val downloads = List(10) {
        Download.fromApp(app).copy(
            packageName = Random.nextInt().toString(),
            status = DownloadStatus.entries.random()
        )
    }
    val pagedDownloads = MutableStateFlow(PagingData.from(downloads)).collectAsLazyPagingItems()
    ScreenContent(downloads = pagedDownloads)
}
