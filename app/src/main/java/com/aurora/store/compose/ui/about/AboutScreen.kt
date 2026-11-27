/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.about

import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.extensions.browse
import com.aurora.extensions.copyToClipBoard
import com.aurora.extensions.viewExternal
import com.aurora.store.BuildConfig.VERSION_CODE
import com.aurora.store.BuildConfig.VERSION_NAME
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusBrandLockup
import com.aurora.store.compose.composable.CorusContextHeader
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.CorusSettingsPanel
import com.aurora.store.compose.composable.CorusSettingsRow
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.model.Link

@Composable
fun AboutScreen() {
    var shouldShowAboutDialog by rememberSaveable { mutableStateOf(false) }

    if (shouldShowAboutDialog) {
        AboutDialog(onDismiss = { shouldShowAboutDialog = false })
    }

    ScreenContent(
        onAboutCorus = { shouldShowAboutDialog = true }
    )
}

@Composable
private fun ScreenContent(onAboutCorus: () -> Unit = {}) {
    val context = LocalContext.current
    val activity = LocalActivity.current as? ComponentActivity

    val linkURLS = stringArrayResource(R.array.link_urls)
    val linkTitles = stringArrayResource(R.array.link_titles)
    val linkSummary = stringArrayResource(R.array.link_subtitle)
    val linkIcons = intArrayOf(
        R.drawable.ic_about,
        R.drawable.ic_help,
        R.drawable.ic_code,
        R.drawable.ic_license,
        R.drawable.ic_privacy,
        R.drawable.ic_disclaimer
    )

    val links = linkURLS.mapIndexed { index, url ->
        Link(
            id = index,
            title = linkTitles[index],
            subtitle = linkSummary[index],
            url = url,
            icon = linkIcons[index]
        )
    }

    Scaffold(
        topBar = {
            CorusContextHeader(
                title = stringResource(R.string.title_about),
                backLabel = stringResource(R.string.notifications_back_home),
                onBack = { activity?.onBackPressedDispatcher?.onBackPressed() }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .widthIn(max = CorusSize.ContentMaxWidth)
                .padding(horizontal = CorusSpace.PageMargin)
                .padding(bottom = CorusSpace.PageMargin),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
        ) {
            item {
                CorusSettingsPanel {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CorusSpace.GutterXL),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
                    ) {
                        CorusBrandLockup()
                        Text(
                            text = stringResource(R.string.app_name),
                            style = CorusType.HeadlineLg,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.about_built_by_codesick),
                            style = CorusType.LabelLg,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.version, VERSION_NAME, VERSION_CODE),
                            style = CorusType.BodyMd,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.about_backend_aurora),
                            style = CorusType.BodyMd,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.corus_disclosure_short),
                            style = CorusType.BodyMd,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            itemsIndexed(items = links, key = { _, link -> link.id }) { index, link ->
                val onLinkClick = {
                    when {
                        link.id == 0 -> onAboutCorus()
                        link.url.startsWith("http") -> context.browse(link.url)
                        // upi:// opens a payment app; if none is installed (or for crypto
                        // addresses, which have no handler) copy the value to the clipboard.
                        link.url.startsWith("upi") && context.viewExternal(link.url) -> Unit
                        else -> {
                            context.copyToClipBoard(link.url)
                            Toast.makeText(
                                context,
                                R.string.toast_clipboard_copied,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                Column {
                    CorusSettingsRow(
                        title = link.title,
                        subtitle = link.subtitle,
                        trailing = {
                            CorusPillButton(
                                text = stringResource(R.string.corus_open_details),
                                primary = false,
                                onClick = onLinkClick
                            )
                        }
                    )
                    if (index < links.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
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
private fun AboutScreenPreview() {
    ScreenContent()
}
