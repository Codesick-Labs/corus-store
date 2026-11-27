/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.extensions.browse
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusActionRow
import com.aurora.store.compose.composable.CorusSettingsPanel
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.about.AboutDialog
import com.aurora.store.data.model.Link

@Composable
fun WelcomePage() {
    var shouldShowAboutDialog by rememberSaveable { mutableStateOf(false) }

    if (shouldShowAboutDialog) {
        AboutDialog(onDismiss = { shouldShowAboutDialog = false })
    }

    PageContent(onAboutCorus = { shouldShowAboutDialog = true })
}

@Composable
private fun PageContent(onAboutCorus: () -> Unit = {}) {
    val context = LocalContext.current

    val links = listOf(
        Link(
            id = 0,
            title = stringResource(R.string.title_about),
            subtitle = stringResource(R.string.corus_about_subtitle),
            icon = R.drawable.ic_menu_about,
            url = "https://github.com/Codesick-Labs/corus-store#readme"
        ),
        Link(
            id = 1,
            title = stringResource(R.string.faqs_title),
            subtitle = stringResource(R.string.corus_guide_subtitle),
            icon = R.drawable.ic_faq,
            url = "https://github.com/Codesick-Labs/corus-store/blob/main/DISTRIBUTION.md"
        ),
        Link(
            id = 2,
            title = stringResource(R.string.source_code_title),
            subtitle = stringResource(R.string.corus_source_subtitle),
            icon = R.drawable.ic_code,
            url = "https://github.com/Codesick-Labs/corus-store"
        ),
        Link(
            id = 3,
            title = stringResource(R.string.menu_license),
            subtitle = stringResource(R.string.license_subtitle),
            icon = R.drawable.ic_license,
            url = "https://github.com/Codesick-Labs/corus-store/blob/main/LICENSE"
        ),
        Link(
            id = 4,
            title = stringResource(R.string.privacy_policy_title),
            subtitle = stringResource(R.string.corus_privacy_subtitle),
            icon = R.drawable.ic_privacy,
            url = "https://github.com/Codesick-Labs/corus-store/blob/main/POLICY.md"
        ),
        Link(
            id = 5,
            title = stringResource(R.string.menu_disclaimer),
            subtitle = stringResource(R.string.corus_disclaimer_subtitle),
            icon = R.drawable.ic_disclaimer,
            url = "https://github.com/Codesick-Labs/corus-store/blob/main/DISCLAIMER.md"
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = CorusSpace.GutterLG),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.Section)
    ) {
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
            ) {
                Text(
                    text = stringResource(R.string.onboarding_title_welcome),
                    style = CorusType.HeadlineLg,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.onboarding_welcome_select),
                    style = CorusType.BodyLg,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        item {
            CorusSettingsPanel {
                links.forEachIndexed { index, link ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    }
                    CorusActionRow(
                        title = link.title,
                        subtitle = link.subtitle,
                        onClick = {
                            when (link.id) {
                                0 -> onAboutCorus()
                                else -> context.browse(link.url)
                            }
                        }
                    )
                }
            }
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun WelcomePagePreview() {
    PageContent()
}
