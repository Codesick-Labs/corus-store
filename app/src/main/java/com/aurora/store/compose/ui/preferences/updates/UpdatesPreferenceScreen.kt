/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.preferences.updates

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aurora.extensions.isIgnoringBatteryOptimizations
import com.aurora.extensions.isTAndAbove
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusActionRow
import com.aurora.store.compose.composable.CorusAlertDialog
import com.aurora.store.compose.composable.CorusScaffoldHeader
import com.aurora.store.compose.composable.CorusSectionTitle
import com.aurora.store.compose.composable.CorusSettingsPanel
import com.aurora.store.compose.composable.CorusSwitchRow
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.preferences.network.SingleChoiceDialog
import com.aurora.store.data.model.UpdateMode
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCES_UPDATES_RESTRICTIONS_BATTERY
import com.aurora.store.util.Preferences.PREFERENCES_UPDATES_RESTRICTIONS_IDLE
import com.aurora.store.util.Preferences.PREFERENCES_UPDATES_RESTRICTIONS_METERED
import com.aurora.store.util.Preferences.PREFERENCE_FILTER_AURORA_ONLY
import com.aurora.store.util.Preferences.PREFERENCE_FILTER_FDROID
import com.aurora.store.util.Preferences.PREFERENCE_FILTER_INSTALLERS
import com.aurora.store.util.Preferences.PREFERENCE_SELF_UPDATE_ENABLED
import com.aurora.store.util.Preferences.PREFERENCE_UPDATES_AUTO
import com.aurora.store.util.Preferences.PREFERENCE_UPDATES_CHECK_INTERVAL
import com.aurora.store.util.Preferences.PREFERENCE_UPDATES_EXTENDED
import com.aurora.store.util.Preferences.PREFERENCE_UPDATES_WARN_TRACKERS
import com.aurora.store.util.save
import com.aurora.store.viewmodel.all.UpdatesViewModel
import kotlin.math.abs

@Composable
fun UpdatesPreferenceScreen(
    viewModel: UpdatesViewModel = hiltViewModel(),
    onNavigateTo: (Destination) -> Unit = {}
) {
    ScreenContent(
        onCancelAutomatedCheck = { viewModel.updateHelper.cancelAutomatedCheck() },
        onScheduleAutomatedCheck = { viewModel.updateHelper.scheduleAutomatedCheck() },
        onUpdateAutomatedCheck = { viewModel.updateHelper.updateAutomatedCheck() },
        onCheckUpdatesNow = { viewModel.updateHelper.checkUpdatesNow() },
        onDeleteSelfUpdate = { viewModel.updateHelper.deleteSelfUpdate() },
        onNavigateTo = onNavigateTo
    )
}

@Composable
private fun ScreenContent(
    onCancelAutomatedCheck: () -> Unit = {},
    onScheduleAutomatedCheck: () -> Unit = {},
    onUpdateAutomatedCheck: () -> Unit = {},
    onCheckUpdatesNow: () -> Unit = {},
    onDeleteSelfUpdate: () -> Unit = {},
    onNavigateTo: (Destination) -> Unit = {}
) {
    val context = LocalContext.current
    val activity = LocalActivity.current as? ComponentActivity
    val autoEntries = stringArrayResource(R.array.pref_updates_auto)

    var autoMode by remember {
        mutableIntStateOf(Preferences.getInteger(context, PREFERENCE_UPDATES_AUTO, 2))
    }
    val autoEnabled = autoMode != UpdateMode.DISABLED.ordinal

    var checkInterval by remember {
        mutableIntStateOf(Preferences.getInteger(context, PREFERENCE_UPDATES_CHECK_INTERVAL, 3))
    }
    val frequencyEntries = stringArrayResource(R.array.pref_updates_check_frequency_options)
    var filterFDroid by remember {
        mutableStateOf(Preferences.getBoolean(context, PREFERENCE_FILTER_FDROID, true))
    }
    var updatesExtended by remember {
        mutableStateOf(Preferences.getBoolean(context, PREFERENCE_UPDATES_EXTENDED))
    }
    var warnTrackers by remember {
        mutableStateOf(Preferences.getBoolean(context, PREFERENCE_UPDATES_WARN_TRACKERS, false))
    }
    val selfUpdateSupported = remember { PackageUtil.isSelfUpdateSupported(context) }
    var selfUpdateEnabled by remember {
        mutableStateOf(Preferences.getBoolean(context, PREFERENCE_SELF_UPDATE_ENABLED, true))
    }

    // Re-read source-filter prefs after returning from SourceFiltersScreen.
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshKey by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshKey++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val filterAuroraOnly = remember(refreshKey) {
        Preferences.getBoolean(context, PREFERENCE_FILTER_AURORA_ONLY)
    }
    val installerCount = remember(refreshKey) {
        Preferences.getStringSet(context, PREFERENCE_FILTER_INSTALLERS).size
    }
    var showAutoDialog by remember { mutableStateOf(false) }
    var showFrequencyDialog by remember { mutableStateOf(false) }
    var showRestrictionsDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            context.save(PREFERENCE_UPDATES_AUTO, UpdateMode.CHECK_AND_NOTIFY.ordinal)
            autoMode = UpdateMode.CHECK_AND_NOTIFY.ordinal
            onScheduleAutomatedCheck()
        } else {
            autoMode = Preferences.getInteger(context, PREFERENCE_UPDATES_AUTO, 2)
        }
    }

    val batteryOptLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (context.isIgnoringBatteryOptimizations()) {
            context.save(PREFERENCE_UPDATES_AUTO, UpdateMode.CHECK_AND_INSTALL.ordinal)
            autoMode = UpdateMode.CHECK_AND_INSTALL.ordinal
            onScheduleAutomatedCheck()
        } else {
            autoMode = Preferences.getInteger(context, PREFERENCE_UPDATES_AUTO, 2)
        }
    }

    if (showAutoDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.pref_updates_auto),
            options = autoEntries.toList(),
            selected = autoMode,
            onSelect = { index ->
                showAutoDialog = false
                when (UpdateMode.entries[index]) {
                    UpdateMode.DISABLED -> {
                        context.save(PREFERENCE_UPDATES_AUTO, 0)
                        autoMode = 0
                        onCancelAutomatedCheck()
                    }

                    UpdateMode.CHECK_AND_NOTIFY -> {
                        if (!isTAndAbove ||
                            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                            android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) {
                            context.save(PREFERENCE_UPDATES_AUTO, 1)
                            autoMode = 1
                            onScheduleAutomatedCheck()
                        } else {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }

                    UpdateMode.CHECK_AND_INSTALL -> {
                        if (context.isIgnoringBatteryOptimizations()) {
                            context.save(PREFERENCE_UPDATES_AUTO, 2)
                            autoMode = 2
                            onScheduleAutomatedCheck()
                        } else {
                            batteryOptLauncher.launch(
                                Intent(
                                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    "package:${context.packageName}".toUri()
                                )
                            )
                        }
                    }

                    else -> {}
                }
            },
            onDismiss = { showAutoDialog = false }
        )
    }

    if (showFrequencyDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.pref_updates_check_frequency),
            options = frequencyEntries.toList(),
            selected = selectedFrequencyIndex(checkInterval),
            onSelect = { index ->
                showFrequencyDialog = false
                val hours = UPDATE_INTERVAL_HOURS[index]
                checkInterval = hours
                context.save(PREFERENCE_UPDATES_CHECK_INTERVAL, hours)
                onUpdateAutomatedCheck()
            },
            onDismiss = { showFrequencyDialog = false }
        )
    }

    if (showRestrictionsDialog) {
        UpdatesRestrictionsDialog(
            onUpdateAutomatedCheck = onUpdateAutomatedCheck,
            onDismiss = { showRestrictionsDialog = false }
        )
    }

    Scaffold(
        topBar = {
            CorusScaffoldHeader(
                title = stringResource(R.string.title_updates),
                subtitle = stringResource(R.string.pref_updates_auto_desc),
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
            item { CorusSectionTitle(text = stringResource(R.string.pref_updates_auto)) }
            item {
                CorusSettingsPanel {
                    CorusActionRow(
                        title = stringResource(R.string.pref_updates_auto),
                        subtitle = autoEntries.getOrElse(autoMode) { "" },
                        onClick = { showAutoDialog = true }
                    )
                    if (autoEnabled) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        CorusActionRow(
                            title = stringResource(R.string.pref_updates_check_frequency),
                            subtitle = frequencyEntries[selectedFrequencyIndex(checkInterval)],
                            onClick = { showFrequencyDialog = true }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        CorusActionRow(
                            title = stringResource(R.string.pref_updates_restrictions_title),
                            subtitle = stringResource(R.string.pref_updates_restrictions_desc),
                            onClick = { showRestrictionsDialog = true }
                        )
                    }
                }
            }

            item { CorusSectionTitle(text = stringResource(R.string.pref_updates_app_source)) }
            item {
                CorusSettingsPanel {
                    CorusActionRow(
                        title = stringResource(R.string.pref_source_filters_title),
                        subtitle = sourceFiltersSummary(filterAuroraOnly, installerCount),
                        onClick = { onNavigateTo(Destination.SourceFilters) }
                    )
                }
            }

            item { CorusSectionTitle(text = stringResource(R.string.pref_common_advanced)) }
            item {
                CorusSettingsPanel {
                    CorusSwitchRow(
                        title = stringResource(R.string.pref_filter_fdroid_title),
                        subtitle = stringResource(R.string.pref_filter_fdroid_summary),
                        checked = filterFDroid,
                        onCheckedChange = { checked ->
                            filterFDroid = checked
                            context.save(PREFERENCE_FILTER_FDROID, checked)
                            onCheckUpdatesNow()
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    CorusSwitchRow(
                        title = stringResource(R.string.pref_updates_incompatible),
                        subtitle = stringResource(R.string.pref_updates_incompatible_desc),
                        checked = updatesExtended,
                        onCheckedChange = { checked ->
                            updatesExtended = checked
                            context.save(PREFERENCE_UPDATES_EXTENDED, checked)
                            onCheckUpdatesNow()
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    CorusSwitchRow(
                        title = stringResource(R.string.pref_updates_warn_trackers),
                        subtitle = stringResource(R.string.pref_updates_warn_trackers_desc),
                        checked = warnTrackers,
                        onCheckedChange = { checked ->
                            warnTrackers = checked
                            context.save(PREFERENCE_UPDATES_WARN_TRACKERS, checked)
                        }
                    )
                    if (selfUpdateSupported) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        CorusSwitchRow(
                            title = stringResource(R.string.pref_self_update),
                            subtitle = stringResource(R.string.pref_self_update_desc),
                            checked = selfUpdateEnabled,
                            onCheckedChange = { enabled ->
                                selfUpdateEnabled = enabled
                                context.save(PREFERENCE_SELF_UPDATE_ENABLED, enabled)
                                if (enabled) onCheckUpdatesNow() else onDeleteSelfUpdate()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdatesRestrictionsDialog(onUpdateAutomatedCheck: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var metered by remember {
        mutableStateOf(
            Preferences.getBoolean(context, PREFERENCES_UPDATES_RESTRICTIONS_METERED, true)
        )
    }
    var idle by remember {
        mutableStateOf(Preferences.getBoolean(context, PREFERENCES_UPDATES_RESTRICTIONS_IDLE, true))
    }
    var battery by remember {
        mutableStateOf(
            Preferences.getBoolean(context, PREFERENCES_UPDATES_RESTRICTIONS_BATTERY, true)
        )
    }

    DisposableEffect(Unit) {
        onDispose { onUpdateAutomatedCheck() }
    }

    CorusAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.pref_updates_restrictions_title),
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)) {
                Text(
                    text = stringResource(R.string.pref_updates_restrictions_desc),
                    style = CorusType.BodyMd
                )
                CorusSwitchRow(
                    title = stringResource(R.string.pref_updates_restrictions_metered),
                    checked = metered,
                    onCheckedChange = { checked ->
                        metered = checked
                        Preferences.putBoolean(
                            context,
                            PREFERENCES_UPDATES_RESTRICTIONS_METERED,
                            checked
                        )
                    }
                )
                CorusSwitchRow(
                    title = stringResource(R.string.pref_updates_restrictions_idle),
                    checked = idle,
                    onCheckedChange = { checked ->
                        idle = checked
                        Preferences.putBoolean(
                            context,
                            PREFERENCES_UPDATES_RESTRICTIONS_IDLE,
                            checked
                        )
                    }
                )
                CorusSwitchRow(
                    title = stringResource(R.string.pref_updates_restrictions_battery),
                    checked = battery,
                    onCheckedChange = { checked ->
                        battery = checked
                        Preferences.putBoolean(
                            context,
                            PREFERENCES_UPDATES_RESTRICTIONS_BATTERY,
                            checked
                        )
                    }
                )
            }
        },
        confirmLabel = stringResource(android.R.string.ok),
        onConfirm = onDismiss
    )
}

/**
 * Discrete preset intervals (in hours) shown in the frequency chooser. Order matches
 * `R.array.pref_updates_check_frequency_options`.
 *
 * Storage stays as a free-form `Int` hour count for backward compatibility with the
 * old slider, which let users pick any value in 1..24. Existing values that don't
 * match a preset are mapped to the nearest one for display via [selectedFrequencyIndex],
 * but the stored value is left untouched until the user actively picks a new option.
 */
private val UPDATE_INTERVAL_HOURS = intArrayOf(3, 6, 12, 24, 72, 168, 360)

private fun selectedFrequencyIndex(storedHours: Int): Int {
    val exact = UPDATE_INTERVAL_HOURS.indexOf(storedHours)
    if (exact >= 0) return exact
    return UPDATE_INTERVAL_HOURS.indices.minBy { abs(UPDATE_INTERVAL_HOURS[it] - storedHours) }
}

@Composable
private fun sourceFiltersSummary(allEnabled: Boolean, count: Int): String = when {
    allEnabled -> stringResource(R.string.pref_source_filters_desc_all)
    count == 0 -> stringResource(R.string.pref_source_filters_desc_none)
    else -> stringResource(R.string.pref_source_filters_desc_count, count)
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun UpdatesPreferenceScreenPreview() {
    ScreenContent()
}
