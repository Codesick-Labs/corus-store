/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.preferences

import android.text.format.DateUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.store.BuildConfig
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusAccountIdentity
import com.aurora.store.compose.composable.CorusContextHeader
import com.aurora.store.compose.composable.CorusInfoPanel
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.CorusSettingsRow
import com.aurora.store.compose.composable.CorusSettingsPanel
import com.aurora.store.compose.composable.CorusSettingsRow
import com.aurora.store.compose.composable.CorusSwitchRow
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.sheets.CorusOverlayDivider
import com.aurora.store.data.FDroidRepository
import com.aurora.store.data.model.Installer
import com.aurora.store.data.model.PermissionType
import com.aurora.store.viewmodel.commons.MoreViewModel
import com.aurora.store.viewmodel.preferences.CorusRecommendationSettingsViewModel
import com.aurora.store.viewmodel.preferences.FDroidSettingsViewModel
import com.aurora.store.viewmodel.preferences.GitHubSettingsViewModel

@Composable
fun SettingsScreen(
    onNavigateTo: (Destination) -> Unit,
    viewModel: MoreViewModel = hiltViewModel(),
    fdroidViewModel: FDroidSettingsViewModel = hiltViewModel(),
    githubViewModel: GitHubSettingsViewModel = hiltViewModel(),
    recommendationViewModel: CorusRecommendationSettingsViewModel = hiltViewModel()
) {
    val account by viewModel.accountPresentation.collectAsStateWithLifecycle()
    val setup by viewModel.setupPresentation.collectAsStateWithLifecycle()
    val fdroidState by fdroidViewModel.state.collectAsStateWithLifecycle()
    val githubState by githubViewModel.state.collectAsStateWithLifecycle()
    val recommendationsEnabled by recommendationViewModel.enabled.collectAsStateWithLifecycle()
    val sessionLabel = if (account.isAnonymous) {
        stringResource(R.string.account_anonymous)
    } else {
        account.displayName?.takeIf { it.isNotBlank() }
            ?: account.email.ifBlank { stringResource(R.string.account_google) }
    }
    val sessionSubtitle = if (account.isAnonymous) {
        stringResource(R.string.manage_account)
    } else {
        account.email.ifBlank { stringResource(R.string.status_unavailable) }
    }
    val versionLabel = stringResource(
        R.string.version,
        BuildConfig.VERSION_NAME,
        BuildConfig.VERSION_CODE
    )
    val fdroidIndexLabel = when {
        fdroidState.reloadFailed -> stringResource(R.string.pref_fdroid_reload_failed)
        fdroidState.isRefreshing -> stringResource(R.string.pref_fdroid_reloading)
        fdroidState.updatedAt <= 0L -> stringResource(R.string.pref_fdroid_index_never)
        else -> formatCatalogTime(fdroidState.updatedAt)
    }
    val fdroidReloadLabel = if (fdroidState.isRefreshing) {
        stringResource(R.string.pref_fdroid_reloading)
    } else {
        stringResource(R.string.pref_fdroid_reload)
    }
    val githubIndexLabel = when {
        githubState.reloadFailed -> stringResource(R.string.pref_github_reload_failed)
        githubState.isRefreshing -> stringResource(R.string.pref_github_reloading)
        githubState.updatedAt <= 0L -> stringResource(R.string.pref_github_catalog_never)
        else -> formatCatalogTime(githubState.updatedAt)
    }
    val githubReloadLabel = if (githubState.isRefreshing) {
        stringResource(R.string.pref_github_reloading)
    } else {
        stringResource(R.string.pref_github_reload)
    }
    val githubCatalogLabel = githubState.catalogUrl.ifBlank {
        stringResource(R.string.pref_github_catalog_url_value)
    }

    ScreenContent(
        onNavigateTo = onNavigateTo,
        sessionLabel = sessionLabel,
        sessionSubtitle = sessionSubtitle,
        avatarUrl = account.avatarUrl,
        installerLabel = stringResource(installerLabelRes(setup.installer)),
        networkLabel = stringResource(
            if (setup.networkAvailable) {
                R.string.settings_status_connected
            } else {
                R.string.settings_status_offline
            }
        ),
        themeLabel = stringResource(themeLabelRes(setup.themeStyle)),
        versionLabel = versionLabel,
        fdroidEnabled = fdroidState.enabled,
        fdroidRepoUrl = fdroidState.repoUrl,
        fdroidIndexLabel = fdroidIndexLabel,
        fdroidReloadLabel = fdroidReloadLabel,
        fdroidCanReload = fdroidState.enabled && !fdroidState.isRefreshing,
        onFdroidEnabledChange = fdroidViewModel::setEnabled,
        onFdroidReload = fdroidViewModel::reload,
        githubEnabled = githubState.enabled,
        githubCatalogUrl = githubCatalogLabel,
        githubIndexLabel = githubIndexLabel,
        githubReloadLabel = githubReloadLabel,
        githubCanReload = githubState.enabled && !githubState.isRefreshing,
        onGithubEnabledChange = githubViewModel::setEnabled,
        onGithubReload = githubViewModel::reload,
        recommendationsEnabled = recommendationsEnabled,
        onRecommendationsEnabledChange = recommendationViewModel::setEnabled,
        onClearRecommendationSignals = recommendationViewModel::clearSignals
    )
}

@Composable
private fun ScreenContent(
    onNavigateTo: (Destination) -> Unit = {},
    sessionLabel: String = stringResource(R.string.account_anonymous),
    sessionSubtitle: String = stringResource(R.string.manage_account),
    avatarUrl: String? = null,
    installerLabel: String = "",
    networkLabel: String = "",
    themeLabel: String = "",
    versionLabel: String = "",
    fdroidEnabled: Boolean = false,
    fdroidRepoUrl: String = FDroidRepository.DEFAULT_REPO_URL,
    fdroidIndexLabel: String = "",
    fdroidReloadLabel: String = "",
    fdroidCanReload: Boolean = false,
    onFdroidEnabledChange: (Boolean) -> Unit = {},
    onFdroidReload: () -> Unit = {},
    githubEnabled: Boolean = false,
    githubCatalogUrl: String = stringResource(R.string.pref_github_catalog_url_value),
    githubIndexLabel: String = "",
    githubReloadLabel: String = "",
    githubCanReload: Boolean = false,
    onGithubEnabledChange: (Boolean) -> Unit = {},
    onGithubReload: () -> Unit = {},
    recommendationsEnabled: Boolean = true,
    onRecommendationsEnabledChange: (Boolean) -> Unit = {},
    onClearRecommendationSignals: () -> Unit = {}
) {
    val activity = LocalActivity.current as? ComponentActivity

    Scaffold(
        topBar = {
            CorusContextHeader(
                title = stringResource(R.string.account_settings_title),
                backLabel = stringResource(R.string.notifications_back_home),
                onBack = { activity?.onBackPressedDispatcher?.onBackPressed() }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(
                        horizontal = CorusSpace.PageMargin,
                        vertical = CorusSpace.GutterSM
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = CorusType.LabelSm,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = versionLabel,
                        style = CorusType.MonoMd,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CorusPillButton(
                    text = stringResource(R.string.manage_account),
                    primary = false,
                    onClick = { onNavigateTo(Destination.Accounts) }
                )
            }
        }
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            // STB is 960 dp wide (1920 px @ 2x); keep the TV two-column cards here.
            val twoColumns = maxWidth >= 720.dp
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = CorusSize.ContentMaxWidth)
                    .fillMaxSize()
                    .padding(horizontal = CorusSpace.PageMargin),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                item {
                    CorusAccountIdentity(
                        label = sessionLabel,
                        subtitle = sessionSubtitle,
                        avatarUrl = avatarUrl,
                        onClick = { onNavigateTo(Destination.Accounts) }
                    )
                }

                item {
                    CorusInfoPanel(
                        title = stringResource(R.string.corus_current_setup),
                        rows = listOf(
                            stringResource(R.string.corus_session) to sessionLabel,
                            stringResource(R.string.settings_status_installer) to installerLabel,
                            stringResource(R.string.settings_status_connection) to networkLabel,
                            stringResource(R.string.settings_status_theme) to themeLabel,
                            stringResource(R.string.about_built_by_codesick) to
                                stringResource(R.string.about_codesick_org),
                            stringResource(R.string.about_backend_aurora) to
                                stringResource(R.string.corus_independent),
                            stringResource(R.string.corus_version_label) to versionLabel
                        )
                    )
                }

                item { SectionHeading(titleRes = R.string.account_group_general) }
                item {
                    SettingsCardGrid(
                        entries = listOf(
                            SettingsEntry(
                                titleRes = R.string.onboarding_title_permissions,
                                subtitle = stringResource(
                                    R.string.onboarding_permission_notifications_desc
                                ),
                                iconRes = R.drawable.ic_lock,
                                onClick = {
                                    onNavigateTo(
                                        Destination.PermissionRationale(
                                            PermissionType.entries.toSet()
                                        )
                                    )
                                }
                            )
                        ),
                        twoColumns = twoColumns
                    )
                }

                item { SectionHeading(titleRes = R.string.pref_fdroid_title) }
                item {
                    CorusSettingsPanel {
                        CorusSwitchRow(
                            title = stringResource(R.string.pref_fdroid_title),
                            subtitle = stringResource(R.string.pref_fdroid_summary),
                            checked = fdroidEnabled,
                            onCheckedChange = onFdroidEnabledChange
                        )
                        CorusOverlayDivider()
                        CorusSettingsRow(
                            title = stringResource(R.string.pref_fdroid_repo_url),
                            subtitle = fdroidRepoUrl
                        )
                        CorusOverlayDivider()
                        CorusSettingsRow(
                            title = stringResource(R.string.pref_fdroid_index_updated),
                            subtitle = fdroidIndexLabel,
                            trailing = {
                                CorusPillButton(
                                    text = fdroidReloadLabel,
                                    primary = false,
                                    enabled = fdroidCanReload,
                                    onClick = onFdroidReload
                                )
                            }
                        )
                    }
                }

                item { SectionHeading(titleRes = R.string.pref_github_title) }
                item {
                    CorusSettingsPanel {
                        CorusSwitchRow(
                            title = stringResource(R.string.pref_github_title),
                            subtitle = stringResource(R.string.pref_github_summary),
                            checked = githubEnabled,
                            onCheckedChange = onGithubEnabledChange
                        )
                        CorusOverlayDivider()
                        CorusSettingsRow(
                            title = stringResource(R.string.pref_github_catalog_url),
                            subtitle = githubCatalogUrl
                        )
                        CorusOverlayDivider()
                        CorusSettingsRow(
                            title = stringResource(R.string.pref_github_catalog_updated),
                            subtitle = githubIndexLabel,
                            trailing = {
                                CorusPillButton(
                                    text = githubReloadLabel,
                                    primary = false,
                                    enabled = githubCanReload,
                                    onClick = onGithubReload
                                )
                            }
                        )
                    }
                }

                item { SectionHeading(titleRes = R.string.corus_recommendations_title) }
                item {
                    CorusSettingsPanel {
                        CorusSwitchRow(
                            title = stringResource(R.string.corus_recommendations_title),
                            subtitle = stringResource(R.string.corus_recommendations_summary),
                            checked = recommendationsEnabled,
                            onCheckedChange = onRecommendationsEnabledChange
                        )
                        CorusOverlayDivider()
                        CorusSettingsRow(
                            title = stringResource(R.string.corus_clear_recommendation_signals),
                            subtitle = stringResource(R.string.corus_recommendations_summary),
                            trailing = {
                                CorusPillButton(
                                    text = stringResource(R.string.action_clear),
                                    primary = false,
                                    onClick = onClearRecommendationSignals
                                )
                            }
                        )
                    }
                }

                item { SectionHeading(titleRes = R.string.account_group_updates_downloads) }
                item {
                    SettingsCardGrid(
                        entries = listOf(
                            SettingsEntry(
                                titleRes = R.string.title_installation,
                                subtitle = stringResource(R.string.session_installer_desc),
                                iconRes = R.drawable.ic_install,
                                onClick = { onNavigateTo(Destination.InstallationPreference) }
                            ),
                            SettingsEntry(
                                titleRes = R.string.pref_ui_title,
                                subtitle = themeLabel,
                                iconRes = R.drawable.ic_menu_settings,
                                onClick = { onNavigateTo(Destination.UIPreference) }
                            ),
                            SettingsEntry(
                                titleRes = R.string.title_notifications,
                                subtitle = stringResource(
                                    R.string.pref_notification_categories_desc
                                ),
                                iconRes = R.drawable.ic_updates,
                                onClick = { onNavigateTo(Destination.NotificationPreference) }
                            ),
                            SettingsEntry(
                                titleRes = R.string.pref_network_title,
                                subtitle = networkLabel,
                                iconRes = R.drawable.ic_network,
                                onClick = { onNavigateTo(Destination.NetworkPreference) }
                            ),
                            SettingsEntry(
                                titleRes = R.string.title_updates,
                                subtitle = stringResource(R.string.pref_updates_auto_desc),
                                iconRes = R.drawable.ic_updates,
                                onClick = { onNavigateTo(Destination.UpdatesPreference) }
                            )
                        ),
                        twoColumns = twoColumns
                    )
                }

                item { SectionHeading(titleRes = R.string.account_group_parental) }
                item {
                    SettingsCardGrid(
                        entries = listOf(
                            SettingsEntry(
                                titleRes = R.string.title_security,
                                subtitle = stringResource(R.string.account_require_pin_desc),
                                iconRes = R.drawable.ic_lock,
                                onClick = { onNavigateTo(Destination.SecurityPreference) }
                            )
                        ),
                        twoColumns = twoColumns
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(@StringRes titleRes: Int) {
    Text(
        text = stringResource(titleRes),
        style = CorusType.TitleLg,
        color = MaterialTheme.colorScheme.onSurface
    )
}

private data class SettingsEntry(
    @StringRes val titleRes: Int,
    val subtitle: String,
    @DrawableRes val iconRes: Int,
    val onClick: () -> Unit
)

@Composable
private fun SettingsCardGrid(entries: List<SettingsEntry>, twoColumns: Boolean) {
    val chunkSize = if (twoColumns && entries.size > 1) 2 else 1
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        entries.chunked(chunkSize).forEach { chunk ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                chunk.forEach { entry ->
                    SettingsCard(
                        entries = listOf(entry),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(entries: List<SettingsEntry>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(CorusRadius.XL)
            )
            .padding(vertical = CorusSpace.GutterXS)
    ) {
        entries.forEachIndexed { index, entry ->
            if (index > 0) {
                CorusOverlayDivider()
            }
            SettingsCardRow(entry = entry)
        }
    }
}

@Composable
private fun SettingsCardRow(entry: SettingsEntry) {
    var focused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.LG),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
            .corusTvClickable(onClick = entry.onClick)
            .onFocusChanged { focused = it.isFocused }
    ) {
        CorusSettingsRow(
            title = stringResource(entry.titleRes),
            subtitle = entry.subtitle,
            iconRes = entry.iconRes,
            trailing = {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = CorusSpace.GutterSM)
                )
            }
        )
    }
}

private fun formatCatalogTime(updatedAt: Long): String = DateUtils.getRelativeTimeSpanString(
    updatedAt,
    System.currentTimeMillis(),
    DateUtils.MINUTE_IN_MILLIS
).toString()

@StringRes
private fun installerLabelRes(installer: Installer): Int = when (installer) {
    Installer.SESSION -> R.string.settings_installer_session
    Installer.NATIVE -> R.string.settings_installer_native
    Installer.ROOT -> R.string.settings_installer_root
    Installer.SERVICE -> R.string.settings_installer_service
    Installer.AM -> R.string.settings_installer_am
    Installer.SHIZUKU -> R.string.settings_installer_shizuku
    Installer.MICROG -> R.string.settings_installer_microg
}

@StringRes
private fun themeLabelRes(themeStyle: Int): Int = when (themeStyle) {
    1 -> R.string.pref_theme_style_light
    2 -> R.string.pref_theme_style_dark
    else -> R.string.pref_theme_style_system
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun SettingsScreenPreview() {
    ScreenContent()
}
