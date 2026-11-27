/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.preferences

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.aurora.extensions.isSAndAbove
import com.aurora.extensions.isTAndAbove
import com.aurora.extensions.setAppTheme
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusActionRow
import com.aurora.store.compose.composable.CorusScaffoldHeader
import com.aurora.store.compose.composable.CorusSectionTitle
import com.aurora.store.compose.composable.CorusSettingsPanel
import com.aurora.store.compose.composable.CorusSwitchRow
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.ui.preferences.network.SingleChoiceDialog
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCE_DEFAULT_SELECTED_TAB
import com.aurora.store.util.Preferences.PREFERENCE_DYNAMIC_COLORS
import com.aurora.store.util.Preferences.PREFERENCE_FOR_YOU
import com.aurora.store.util.Preferences.PREFERENCE_THEME_STYLE
import com.aurora.store.util.save

@Composable
fun UIPreferenceScreen() {
    ScreenContent()
}

@Composable
private fun ScreenContent() {
    val context = LocalContext.current
    val activity = LocalActivity.current as? ComponentActivity

    val themeEntries = stringArrayResource(R.array.pref_theme_style)
    var themeStyle by remember {
        mutableIntStateOf(Preferences.getInteger(context, PREFERENCE_THEME_STYLE))
    }
    val tabEntries = stringArrayResource(R.array.pref_default_tab)
    var selectedTab by remember {
        mutableIntStateOf(Preferences.getInteger(context, PREFERENCE_DEFAULT_SELECTED_TAB))
    }
    var forYou by remember {
        mutableStateOf(Preferences.getBoolean(context, PREFERENCE_FOR_YOU, true))
    }
    var dynamicColors by remember {
        mutableStateOf(
            Preferences.getBoolean(
                context,
                PREFERENCE_DYNAMIC_COLORS,
                Preferences.dynamicColorsDefault
            )
        )
    }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showTabDialog by remember { mutableStateOf(false) }

    if (showThemeDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.pref_ui_theme),
            options = themeEntries.toList(),
            selected = themeStyle,
            onSelect = { index ->
                themeStyle = index
                context.save(PREFERENCE_THEME_STYLE, index)
                setAppTheme(index)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showTabDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.pref_ui_layout_tab),
            options = tabEntries.toList(),
            selected = selectedTab,
            onSelect = { index ->
                selectedTab = index
                context.save(PREFERENCE_DEFAULT_SELECTED_TAB, index)
                showTabDialog = false
            },
            onDismiss = { showTabDialog = false }
        )
    }

    Scaffold(
        topBar = {
            CorusScaffoldHeader(
                title = stringResource(R.string.pref_ui_title),
                subtitle = stringResource(R.string.corus_tagline),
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
            if (isTAndAbove) {
                item {
                    CorusSettingsPanel {
                        CorusActionRow(
                            title = stringResource(R.string.app_language),
                            subtitle = LocalLocale.current.platformLocale.displayName,
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                                        data = ("package:" + context.packageName).toUri()
                                    }
                                )
                            }
                        )
                    }
                }
            }

            item { CorusSectionTitle(text = stringResource(R.string.pref_ui_theme)) }
            item {
                CorusSettingsPanel {
                    CorusActionRow(
                        title = stringResource(R.string.pref_ui_theme),
                        subtitle = themeEntries.getOrElse(themeStyle) { "" },
                        onClick = { showThemeDialog = true }
                    )
                    if (isSAndAbove) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        CorusSwitchRow(
                            title = stringResource(R.string.pref_ui_dynamic_color),
                            subtitle = stringResource(R.string.pref_ui_dynamic_color_desc),
                            checked = dynamicColors,
                            onCheckedChange = { checked ->
                                dynamicColors = checked
                                context.save(PREFERENCE_DYNAMIC_COLORS, checked)
                            }
                        )
                    }
                }
            }

            item { CorusSectionTitle(text = stringResource(R.string.pref_ui_layout)) }
            item {
                CorusSettingsPanel {
                    CorusActionRow(
                        title = stringResource(R.string.pref_ui_layout_tab),
                        subtitle = tabEntries.getOrElse(selectedTab) { "" },
                        onClick = { showTabDialog = true }
                    )
                }
            }

            item { CorusSectionTitle(text = stringResource(R.string.pref_common_extra)) }
            item {
                CorusSettingsPanel {
                    CorusSwitchRow(
                        title = stringResource(R.string.pref_ui_no_for_you),
                        subtitle = stringResource(R.string.pref_ui_no_for_you_desc),
                        checked = forYou,
                        onCheckedChange = { checked ->
                            forYou = checked
                            context.save(PREFERENCE_FOR_YOU, checked)
                        }
                    )
                }
            }
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun UIPreferenceScreenPreview() {
    ScreenContent()
}
