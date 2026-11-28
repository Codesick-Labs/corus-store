/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.installed

import android.os.Environment
import android.os.StatFs
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.ContainedLoadingIndicator
import com.aurora.store.compose.composable.CorusContextHeader
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.CorusStorageCard
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.commons.InstalledAppMeta
import com.aurora.store.compose.ui.commons.SortFilterSheet
import com.aurora.store.compose.ui.commons.SortFilterState
import com.aurora.store.compose.ui.sheets.StorageUninstallSheet as CorusStorageUninstallSheet
import com.aurora.store.data.room.update.Update
import com.aurora.store.util.CommonUtil
import com.aurora.store.viewmodel.all.InstalledViewModel
import kotlin.random.Random

@Composable
fun InstalledScreen(
    onNavigateTo: (Destination) -> Unit,
    viewModel: InstalledViewModel = hiltViewModel()
) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val installers by viewModel.installers.collectAsStateWithLifecycle()
    val metadata by viewModel.metadata.collectAsStateWithLifecycle()
    val pendingUpdates by viewModel.pendingUpdates.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    ScreenContent(
        apps = apps,
        state = state,
        installers = installers,
        metadata = metadata,
        pendingUpdates = pendingUpdates,
        isLoading = isLoading,
        onStateChange = viewModel::updateState,
        onNavigateTo = onNavigateTo
    )
}

@Composable
private fun ScreenContent(
    apps: List<App> = emptyList(),
    state: SortFilterState = SortFilterState(),
    installers: Map<String, String> = emptyMap(),
    metadata: Map<String, InstalledAppMeta> = emptyMap(),
    pendingUpdates: List<Update> = emptyList(),
    isLoading: Boolean = false,
    onStateChange: (SortFilterState) -> Unit = {},
    onNavigateTo: (Destination) -> Unit = {}
) {
    val activity = LocalActivity.current as? ComponentActivity
    var sheetVisible by remember { mutableStateOf(false) }
    var selectedPackage by remember { mutableStateOf<String?>(null) }
    var showStorageSheet by remember { mutableStateOf(false) }
    var cacheCleared by remember { mutableStateOf(false) }

    val storage = remember {
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.blockSizeLong * stat.blockCountLong
            val free = stat.blockSizeLong * stat.availableBlocksLong
            total to free
        } catch (_: Exception) {
            0L to 0L
        }
    }
    val (totalBytes, freeBytes) = storage
    val usedByApps = metadata.values.sumOf { it.sizeBytes }
    val usedBytes = if (totalBytes > 0) maxOf(usedByApps, totalBytes - freeBytes) else usedByApps
    val usedFraction = if (totalBytes > 0) {
        (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val usedLabel = CommonUtil.addSiPrefix(usedBytes)
    val freeLabel = stringResource(
        R.string.library_storage_available,
        CommonUtil.addSiPrefix(freeBytes)
    )

    if (sheetVisible) {
        SortFilterSheet(
            state = state,
            installers = installers,
            onStateChange = onStateChange,
            onDismiss = { sheetVisible = false }
        )
    }

    if (showStorageSheet) {
        CorusStorageUninstallSheet(
            usedLabel = usedLabel,
            freeLabel = freeLabel,
            fraction = usedFraction,
            cacheCleared = cacheCleared,
            canUninstall = selectedPackage != null,
            onClearCache = { cacheCleared = true },
            onUninstall = {
                val packageName = selectedPackage
                showStorageSheet = false
                if (packageName != null) onNavigateTo(Destination.AppDetails(packageName))
            },
            onDismiss = { showStorageSheet = false }
        )
    }

    Scaffold(
        topBar = {
            CorusContextHeader(
                title = stringResource(R.string.library_title),
                backLabel = stringResource(R.string.action_back),
                actionLabel = stringResource(R.string.installed_sort_filter),
                onBack = { activity?.onBackPressedDispatcher?.onBackPressed() },
                onAction = { sheetVisible = true }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                isLoading && apps.isEmpty() -> {
                    ContainedLoadingIndicator()
                }

                apps.isEmpty() -> {
                    Placeholder(
                        modifier = Modifier.fillMaxSize(),
                        painter = painterResource(R.drawable.ic_apps_outage),
                        message = stringResource(R.string.no_apps_available)
                    )
                }

                else -> {
                    // Storage, heading and apps share one scroller. Previously the
                    // summary was fixed outside the grid, which squeezed the grid to
                    // zero height on 540 dp STBs and clipped the bottom app row.
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 260.dp),
                        modifier = Modifier
                            .widthIn(max = CorusSize.ContentMaxWidth)
                            .fillMaxSize()
                            .padding(horizontal = CorusSpace.PageMargin),
                        contentPadding = PaddingValues(
                            bottom = CorusSpace.PageMargin + CorusSpace.NavbarClearance
                        ),
                        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
                        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                    ) {
                        item(
                            key = "library_summary",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            LibrarySummary(
                                usedLabel = usedLabel,
                                freeLabel = freeLabel,
                                usedFraction = usedFraction,
                                pendingUpdates = pendingUpdates,
                                onManageStorage = { showStorageSheet = true },
                                onReviewUpdates = {
                                    onNavigateTo(Destination.Main(initialTab = 2))
                                },
                                onOpenUpdate = { update ->
                                    onNavigateTo(
                                        Destination.AppDetails(update.packageName, update.source)
                                    )
                                }
                            )
                        }

                        item(
                            key = "library_installed_title",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = stringResource(R.string.title_installed),
                                    style = CorusType.HeadlineMd,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.installed_apps_size, apps.size),
                                    style = CorusType.LabelLg,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        items(items = apps, key = { it.packageName }) { app ->
                            val meta = metadata[app.packageName]
                            val subtitle = buildList {
                                add(stringResource(R.string.status_installed))
                                meta?.sizeBytes?.takeIf { it > 0 }?.let {
                                    add(CommonUtil.addSiPrefix(it))
                                }
                            }.joinToString(separator = " • ")
                            InstalledAppCard(
                                title = app.displayName,
                                subtitle = subtitle,
                                iconUrl = app.iconArtwork.url,
                                onClick = {
                                    selectedPackage = app.packageName
                                    onNavigateTo(Destination.AppDetails(app.packageName))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibrarySummary(
    usedLabel: String,
    freeLabel: String,
    usedFraction: Float,
    pendingUpdates: List<Update>,
    onManageStorage: () -> Unit,
    onReviewUpdates: () -> Unit,
    onOpenUpdate: (Update) -> Unit
) {
    var storageFocused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
    ) {
        Text(
            text = stringResource(R.string.library_subtitle),
            style = CorusType.BodyLg,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .corusFocusSurface(
                    focused = storageFocused,
                    shape = RoundedCornerShape(CorusRadius.LG),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
                .corusTvClickable(onClick = onManageStorage)
                .onFocusChanged { storageFocused = it.isFocused }
        ) {
            CorusStorageCard(
                title = stringResource(R.string.library_tv_storage),
                usedLabel = usedLabel,
                freeLabel = freeLabel,
                historyLabel = stringResource(R.string.library_manage),
                fraction = usedFraction
            )
        }

        if (pendingUpdates.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.title_updates),
                        style = CorusType.HeadlineMd,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(
                            R.string.library_updates_pending,
                            pendingUpdates.size
                        ),
                        style = CorusType.LabelLg,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(CorusSpace.GutterMD))
                    CorusPillButton(
                        text = stringResource(R.string.notifications_review_updates),
                        primary = false,
                        onClick = onReviewUpdates
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                ) {
                    pendingUpdates.take(2).forEach { update ->
                        PendingUpdateCard(
                            update = update,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenUpdate(update) }
                        )
                    }
                }
            }
        }
    }
}

/** Compact Corus installed-app tile: fixed height so titles never clip in grid columns. */
@Composable
private fun InstalledAppCard(
    title: String,
    subtitle: String,
    iconUrl: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .heightIn(min = 72.dp)
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.LG),
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            .corusTvClickable(onClick = onClick)
            .onFocusChanged { focused = it.isFocused }
            .padding(CorusSpace.GutterSM),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        Box(
            modifier = Modifier
                .requiredSize(48.dp)
                .clip(RoundedCornerShape(CorusRadius.MD))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            if (!iconUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(iconUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            Text(
                text = title,
                style = CorusType.TitleMd,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Corus action card for one pending library update; one D-pad focus target. */
@Composable
private fun PendingUpdateCard(update: Update, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.LG),
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            .corusTvClickable(onClick = onClick)
            .onFocusChanged { focused = it.isFocused }
            .padding(CorusSpace.GutterLG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Box(
            modifier = Modifier
                .requiredSize(64.dp)
                .clip(RoundedCornerShape(CorusRadius.MD))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(update.iconURL)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            Text(
                text = update.displayName,
                style = CorusType.TitleLg,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${update.versionName}  •  ${CommonUtil.addSiPrefix(update.size)}",
                style = CorusType.MonoMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_arrow_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.requiredSize(24.dp)
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun InstalledScreenPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    ScreenContent(
        apps = List(15) { app.copy(packageName = Random.nextInt().toString()) },
        metadata = List(15) { index ->
            object : InstalledAppMeta {
                override val packageName = index.toString()
                override val label = app.displayName
                override val firstInstallTime = 0L
                override val lastUpdateTime = 0L
                override val sizeBytes = 1024L * 1024L
                override val isSystem = false
                override val installer = null
            }
        }.associateBy { it.packageName }
    )
}
