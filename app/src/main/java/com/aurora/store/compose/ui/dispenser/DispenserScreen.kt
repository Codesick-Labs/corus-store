/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.dispenser

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.extensions.copyToClipBoard
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusContextHeader
import com.aurora.store.compose.composable.DispenserListItem
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.ScrollHint
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.viewmodel.dispenser.DispenserViewModel

@Composable
fun DispenserScreen(viewModel: DispenserViewModel = hiltViewModel()) {
    val dispensers by viewModel.dispensers.collectAsStateWithLifecycle()

    var shouldShowInputDialog by rememberSaveable { mutableStateOf(false) }
    if (shouldShowInputDialog) {
        InputDispenserDialog(
            onAdd = { url ->
                viewModel.addDispenser(url)
                shouldShowInputDialog = false
            },
            onDismiss = { shouldShowInputDialog = false }
        )
    }

    var shouldRemoveDispenser: String? by rememberSaveable { mutableStateOf(null) }
    shouldRemoveDispenser?.let { url ->
        RemoveDispenserDialog(
            url = url,
            onRemove = {
                viewModel.removeDispenser(url)
                shouldRemoveDispenser = null
            },
            onDismiss = { shouldRemoveDispenser = null }
        )
    }

    ScreenContent(
        dispensers = dispensers,
        onAddDispenser = { shouldShowInputDialog = true },
        onRemoveDispenser = { url -> shouldRemoveDispenser = url }
    )
}

@Composable
private fun ScreenContent(
    dispensers: Set<String> = emptySet(),
    onAddDispenser: () -> Unit = {},
    onRemoveDispenser: (url: String) -> Unit = {}
) {
    val context = LocalContext.current
    val activity = LocalActivity.current as? ComponentActivity

    Scaffold(
        topBar = {
            CorusContextHeader(
                title = stringResource(R.string.pref_dispenser_title),
                actionLabel = if (dispensers.isNotEmpty()) {
                    stringResource(R.string.add_dispenser_title)
                } else {
                    null
                },
                onBack = { activity?.onBackPressedDispatcher?.onBackPressed() },
                onAction = onAddDispenser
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
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                Text(
                    text = stringResource(R.string.pref_dispenser_title),
                    style = CorusType.HeadlineLg,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.pref_dispenser_summary),
                    style = CorusType.BodyLg,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                if (dispensers.isEmpty()) {
                    Placeholder(
                        modifier = Modifier.fillMaxSize(),
                        painter = painterResource(R.drawable.ic_server),
                        message = stringResource(R.string.no_dispensers_available),
                        actionLabel = stringResource(R.string.add_dispenser_title),
                        onAction = onAddDispenser
                    )
                } else {
                    val listState = rememberLazyListState()
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
                        ) {
                            items(items = dispensers.toList(), key = { url -> url }) { url ->
                                DispenserListItem(
                                    url = url,
                                    onClick = { context.copyToClipBoard(url) },
                                    onClear = { onRemoveDispenser(url) }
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
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun DispenserScreenPreview() {
    val dispensers = List(10) { "https://example.com/corus-store/auth/$it" }
    ScreenContent(dispensers = dispensers.toSet())
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun DispenserScreenEmptyPreview() {
    ScreenContent()
}
