/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.favourite

import android.text.format.DateUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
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
import com.aurora.Constants.JSON_MIME_TYPE
import com.aurora.extensions.emptyPagingItems
import com.aurora.extensions.toast
import com.aurora.store.R
import com.aurora.store.compose.composable.ContainedLoadingIndicator
import com.aurora.store.compose.composable.CorusAppCard
import com.aurora.store.compose.composable.CorusContextHeader
import com.aurora.store.compose.composable.CorusIconAction
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.ScrollHint
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.preview.FavouritePreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.commons.InstallFavouritesDialog
import com.aurora.store.data.model.AppKey
import com.aurora.store.data.model.AppSource
import com.aurora.store.data.model.DownloadStatus
import com.aurora.store.data.room.download.Download
import com.aurora.store.data.room.favourite.Favourite
import com.aurora.store.viewmodel.all.FavouriteViewModel
import java.util.Calendar
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun FavouriteScreen(
    onNavigateTo: (Destination) -> Unit,
    viewModel: FavouriteViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val favourites = viewModel.favourites.collectAsLazyPagingItems()
    val isEnqueuing by viewModel.isEnqueuing.collectAsStateWithLifecycle()
    val hasInstallableFavourites by viewModel.hasInstallableFavourites
        .collectAsStateWithLifecycle()
    val downloads by viewModel.downloadsList.collectAsStateWithLifecycle()
    val downloadMap = remember(downloads) {
        downloads.associateBy { AppKey(it.packageName, it.source).value }
    }

    LaunchedEffect(Unit) {
        viewModel.enqueueResult.collect { count ->
            when {
                count > 0 -> context.toast(
                    context.getString(R.string.toast_fav_install_enqueued, count)
                )

                count == 0 -> context.toast(R.string.toast_fav_install_none)
                else -> context.toast(R.string.toast_fav_install_failed)
            }
        }
    }

    val documentOpenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = {
            if (it != null) {
                viewModel.importFavourites(it)
                context.toast(R.string.toast_fav_import_success)
            } else {
                context.toast(R.string.toast_fav_import_failed)
            }
        }
    )

    val documentCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(JSON_MIME_TYPE),
        onResult = {
            if (it != null) {
                viewModel.exportFavourites(it)
                context.toast(R.string.toast_fav_export_success)
            } else {
                context.toast(R.string.toast_fav_export_failed)
            }
        }
    )

    ScreenContent(
        favourites = favourites,
        downloads = downloadMap,
        isEnqueuing = isEnqueuing,
        showInstallAll = hasInstallableFavourites,
        onNavigateTo = onNavigateTo,
        onInstallAll = { viewModel.installAll() },
        onRemoveFavourite = { packageName, source ->
            viewModel.removeFavourite(packageName, source)
        },
        onImportFavourites = {
            documentOpenLauncher.launch(arrayOf(JSON_MIME_TYPE))
        },
        onExportFavourites = {
            documentCreateLauncher.launch(
                "aurora_store_favourites_${Calendar.getInstance().time.time}.json"
            )
        }
    )
}

@Composable
private fun ScreenContent(
    favourites: LazyPagingItems<Favourite> = emptyPagingItems(),
    downloads: Map<String, Download> = emptyMap(),
    isEnqueuing: Boolean = false,
    showInstallAll: Boolean = true,
    onNavigateTo: (Destination) -> Unit = {},
    onInstallAll: () -> Unit = {},
    onRemoveFavourite: (packageName: String, source: AppSource) -> Unit = { _, _ -> },
    onImportFavourites: () -> Unit = {},
    onExportFavourites: () -> Unit = {}
) {
    val activity = LocalActivity.current as? ComponentActivity

    /*
     * For some reason paging3 frequently out-of-nowhere invalidates the list which causes
     * the loading animation to play again even if the keys are same causing a glitching effect.
     *
     * Save the initial loading state to make sure we don't replay the loading animation again.
     */
    var initialLoad by rememberSaveable { mutableStateOf(true) }
    var showInstallDialog by remember { mutableStateOf(false) }

    if (showInstallDialog) {
        InstallFavouritesDialog(
            count = favourites.itemCount,
            onConfirm = {
                showInstallDialog = false
                onInstallAll()
            },
            onDismiss = { showInstallDialog = false }
        )
    }

    Scaffold(
        topBar = {
            CorusContextHeader(
                title = stringResource(R.string.title_favourites_manager),
                backLabel = stringResource(R.string.action_back),
                actionLabel = if (showInstallAll && !isEnqueuing) {
                    stringResource(R.string.action_install_all)
                } else {
                    null
                },
                onBack = { activity?.onBackPressedDispatcher?.onBackPressed() },
                onAction = { showInstallDialog = true }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .widthIn(max = 1024.dp)
                .padding(horizontal = CorusSpace.PageMargin)
                .padding(bottom = CorusSpace.PageMargin + CorusSpace.NavbarClearance),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.Section)
        ) {
            when {
                favourites.loadState.refresh is LoadState.Loading && initialLoad -> {
                    ContainedLoadingIndicator()
                }

                else -> {
                    initialLoad = false

                    if (favourites.itemCount == 0) {
                        Placeholder(
                            modifier = Modifier.fillMaxSize(),
                            painter = painterResource(R.drawable.ic_favorite_unchecked),
                            message = stringResource(R.string.details_no_favourites)
                        )
                    } else {
                        val listState = rememberLazyListState()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.favourites_count,
                                    favourites.itemCount,
                                    favourites.itemCount
                                ),
                                style = CorusType.HeadlineMd,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(
                                    CorusSpace.GutterSM
                                )
                            ) {
                                CorusPillButton(
                                    text = stringResource(R.string.action_import),
                                    primary = false,
                                    onClick = onImportFavourites
                                )
                                CorusPillButton(
                                    text = stringResource(R.string.action_export),
                                    primary = false,
                                    enabled = favourites.itemCount > 0,
                                    onClick = onExportFavourites
                                )
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                            LazyColumn(
                                state = listState,
                                verticalArrangement = Arrangement.spacedBy(
                                    CorusSpace.GutterMD
                                )
                            ) {
                                items(
                                    count = (favourites.itemCount + 3) / 4,
                                    key = { row ->
                                        favourites[row * 4]?.let {
                                            AppKey(it.packageName, it.source).value
                                        } ?: "favourites-$row"
                                    }
                                ) { row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem(),
                                        horizontalArrangement = Arrangement.spacedBy(
                                            CorusSpace.GutterMD
                                        )
                                    ) {
                                        (0 until 4).forEach { offset ->
                                            val index = row * 4 + offset
                                            val favourite = if (index < favourites.itemCount) {
                                                favourites[index]
                                            } else {
                                                null
                                            }
                                            if (favourite != null) {
                                                FavouriteCard(
                                                    favourite = favourite,
                                                    download = downloads[
                                                        AppKey(
                                                            favourite.packageName,
                                                            favourite.source
                                                        ).value
                                                    ],
                                                    modifier = Modifier.weight(1f),
                                                    onClick = {
                                                        onNavigateTo(
                                                            Destination.AppDetails(
                                                                favourite.packageName,
                                                                favourite.source
                                                            )
                                                        )
                                                    },
                                                    onClear = {
                                                        onRemoveFavourite(
                                                            favourite.packageName,
                                                            favourite.source
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            ScrollHint(
                                listState = listState,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Corus app card for a favourite, with the inline remove action preserved. */
@Composable
private fun FavouriteCard(
    favourite: Favourite,
    download: Download?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onClear: () -> Unit
) {
    val context = LocalContext.current
    val subtitle = when {
        download?.status == DownloadStatus.DOWNLOADING ->
            "${stringResource(R.string.status_downloading)} • ${download.progress}%"

        download != null && !download.isFinished ->
            stringResource(download.status.localized)

        else -> DateUtils.formatDateTime(
            context,
            favourite.added,
            DateUtils.FORMAT_SHOW_DATE
        )
    }

    Box(modifier = modifier) {
        CorusAppCard(
            title = favourite.displayName,
            subtitle = subtitle,
            iconUrl = favourite.iconURL,
            onClick = onClick
        )
        CorusIconAction(
            iconRes = R.drawable.ic_favorite_checked,
            labelRes = R.string.action_favourite,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(CorusSpace.GutterSM),
            size = 36.dp,
            onClick = onClear
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun FavouriteScreenPreview(
    @PreviewParameter(FavouritePreviewProvider::class) favourite: Favourite
) {
    val favourites = List(10) {
        favourite.copy(packageName = "${favourite.packageName}.${Random.nextInt()}")
    }
    val flow = MutableStateFlow(PagingData.from(favourites)).collectAsLazyPagingItems()

    ScreenContent(favourites = flow)
}
