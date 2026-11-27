/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.blacklist

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.Constants
import com.aurora.extensions.toast
import com.aurora.store.R
import com.aurora.store.compose.composable.BlackListItem
import com.aurora.store.compose.composable.ContainedLoadingIndicator
import com.aurora.store.compose.composable.CorusContextHeader
import com.aurora.store.compose.composable.CorusIconAction
import com.aurora.store.compose.composable.ScrollHint
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.blacklist.menu.BlacklistMenu
import com.aurora.store.compose.ui.blacklist.menu.MenuItem
import com.aurora.store.compose.ui.commons.SortFilterSheet
import com.aurora.store.compose.ui.commons.SortFilterState
import com.aurora.store.data.model.BlacklistAppItem
import com.aurora.store.viewmodel.blacklist.BlacklistViewModel
import java.util.Calendar

@Composable
fun BlacklistScreen(viewModel: BlacklistViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val packages by viewModel.filteredPackages.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val installers by viewModel.installers.collectAsStateWithLifecycle()

    ScreenContent(
        packages = packages,
        sortFilterState = state,
        installers = installers,
        isPackageBlacklisted = { pkgName -> pkgName in viewModel.blacklist },
        onBlacklistImport = { uri ->
            viewModel.importBlacklist(uri)
            context.toast(R.string.toast_black_import_success)
        },
        onBlacklistExport = { uri ->
            viewModel.exportBlacklist(uri)
            context.toast(R.string.toast_black_export_success)
        },
        onBlacklist = { packageName -> viewModel.blacklist(packageName) },
        onBlacklistAll = { viewModel.blacklistAll() },
        onWhitelist = { packageName -> viewModel.whitelist(packageName) },
        onWhitelistAll = { viewModel.whitelistAll() },
        onSearch = { query -> viewModel.search(query) },
        onSortFilterStateChange = viewModel::updateState
    )
}

@Composable
private fun ScreenContent(
    packages: List<BlacklistAppItem>? = null,
    sortFilterState: SortFilterState = SortFilterState(),
    installers: Map<String, String> = emptyMap(),
    isPackageBlacklisted: (packageName: String) -> Boolean = { false },
    onBlacklistImport: (uri: Uri) -> Unit = {},
    onBlacklistExport: (uri: Uri) -> Unit = {},
    onBlacklist: (packageName: String) -> Unit = {},
    onBlacklistAll: () -> Unit = {},
    onWhitelist: (packageName: String) -> Unit = {},
    onWhitelistAll: () -> Unit = {},
    onSearch: (query: String) -> Unit = {},
    onSortFilterStateChange: (SortFilterState) -> Unit = {}
) {
    val activity = LocalActivity.current as? ComponentActivity
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var sheetVisible by remember { mutableStateOf(false) }

    val docImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = {
            if (it != null) {
                onBlacklistImport(it)
            } else {
                context.toast(R.string.toast_black_import_failed)
            }
        }
    )

    val docExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(Constants.JSON_MIME_TYPE),
        onResult = {
            if (it != null) {
                onBlacklistExport(it)
            } else {
                context.toast(R.string.toast_black_export_failed)
            }
        }
    )

    @Composable
    fun SetupMenu() {
        BlacklistMenu { menuItem ->
            when (menuItem) {
                MenuItem.SELECT_ALL -> onBlacklistAll()

                MenuItem.REMOVE_ALL -> onWhitelistAll()

                MenuItem.IMPORT -> {
                    docImportLauncher.launch(arrayOf(Constants.JSON_MIME_TYPE))
                }

                MenuItem.EXPORT -> {
                    docExportLauncher.launch(
                        "aurora_store_apps_${Calendar.getInstance().time.time}.json"
                    )
                }
            }
        }
    }

    fun onRequestSearch(value: String) {
        val trimmed = value.trim()
        query = trimmed
        onSearch(trimmed)
    }

    @Composable
    fun SearchField(modifier: Modifier = Modifier) {
        var fieldFocused by remember { mutableStateOf(false) }
        val shape = RoundedCornerShape(CorusRadius.Full)

        Row(
            modifier = modifier
                .heightIn(min = CorusSize.SearchHeight)
                .corusFocusSurface(
                    focused = fieldFocused,
                    shape = shape,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
                .padding(horizontal = CorusSpace.GutterLG),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_round_search),
                contentDescription = stringResource(R.string.action_search),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BasicTextField(
                value = query,
                onValueChange = { value ->
                    query = value
                    onSearch(value.trim())
                },
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { fieldFocused = it.isFocused },
                textStyle = CorusType.BodyLg.copy(color = MaterialTheme.colorScheme.onSurface),
                singleLine = true,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onRequestSearch(query) }),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_hint),
                                style = CorusType.BodyLg,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )
            if (query.isNotBlank()) {
                CorusIconAction(
                    iconRes = R.drawable.ic_cancel,
                    labelRes = R.string.action_clear,
                    onClick = {
                        query = ""
                        onSearch("")
                    }
                )
            }
        }
    }

    Scaffold(
        topBar = {
            CorusContextHeader(
                title = stringResource(R.string.title_blacklist_manager),
                actionLabel = stringResource(R.string.installed_sort_filter),
                onBack = { activity?.onBackPressedDispatcher?.onBackPressed() },
                onAction = { sheetVisible = true }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .widthIn(max = 1024.dp)
                .padding(horizontal = CorusSpace.PageMargin)
                .padding(bottom = CorusSpace.PageMargin),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.Section)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                SearchField(modifier = Modifier.weight(1f))
                SetupMenu()
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.title_blacklist_manager),
                    style = CorusType.HeadlineLg,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        R.string.installed_apps_size,
                        packages?.size ?: 0
                    ),
                    style = CorusType.BodyLg,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                if (packages == null) {
                    ContainedLoadingIndicator()
                } else {
                    val (selectedPackages, otherPackages) = packages.partition { pkg ->
                        isPackageBlacklisted(pkg.packageName) || pkg.isFiltered
                    }

                    @Composable
                    fun BlacklistRow(pkg: BlacklistAppItem) {
                        val isBlacklisted = isPackageBlacklisted(pkg.packageName)
                        BlackListItem(
                            icon = pkg.icon,
                            displayName = pkg.displayName,
                            packageName = pkg.packageName,
                            versionName = pkg.versionName,
                            versionCode = pkg.versionCode,
                            isChecked = isBlacklisted || pkg.isFiltered,
                            isEnabled = !pkg.isFiltered,
                            onClick = {
                                if (isBlacklisted) {
                                    onWhitelist(pkg.packageName)
                                } else {
                                    onBlacklist(pkg.packageName)
                                }
                            }
                        )
                    }

                    val listState = rememberLazyListState()
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
                        ) {
                            if (selectedPackages.isNotEmpty()) {
                                stickyHeader(key = "header_selected") {
                                    SectionLabel(
                                        title = stringResource(R.string.header_blacklist_selected)
                                    )
                                }
                                items(items = selectedPackages, key = { p ->
                                    p.packageName.hashCode()
                                }) { pkg -> BlacklistRow(pkg) }
                            }

                            if (otherPackages.isNotEmpty()) {
                                stickyHeader(key = "header_others") {
                                    SectionLabel(
                                        title = stringResource(R.string.header_blacklist_others)
                                    )
                                }
                                items(items = otherPackages, key = { p ->
                                    p.packageName.hashCode()
                                }) { pkg -> BlacklistRow(pkg) }
                            }
                        }
                        ScrollHint(
                            listState = listState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = CorusSpace.GutterMD)
                        )
                    }
                }
            }
        }
    }

    if (sheetVisible) {
        SortFilterSheet(
            state = sortFilterState,
            installers = installers,
            onStateChange = onSortFilterStateChange,
            onDismiss = { sheetVisible = false }
        )
    }
}

@Composable
private fun SectionLabel(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = CorusSpace.GutterSM),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = CorusType.LabelSm,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun BlacklistScreenPreview() {
    ScreenContent()
}
