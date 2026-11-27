/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.Constants.EXODUS_REPORT_URL
import com.aurora.Constants.EXODUS_SUBMIT_PAGE
import com.aurora.extensions.browse
import com.aurora.extensions.isWindowCompact
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.ScrollHint
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.composable.details.ExodusListItem
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.details.composable.DetailsHeader
import com.aurora.store.compose.ui.details.composable.DetailsSectionHeader
import com.aurora.store.data.model.ExodusTracker
import com.aurora.store.data.model.Report
import com.aurora.store.data.model.formatExodusDate
import com.aurora.store.viewmodel.details.AppDetailsViewModel
import com.aurora.store.viewmodel.details.ExodusViewModel

@Composable
fun ExodusScreen(
    packageName: String,
    appDetailsViewModel: AppDetailsViewModel = hiltViewModel(key = packageName),
    exodusViewModel: ExodusViewModel = hiltViewModel(key = "$packageName/exodus"),
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2()
) {
    val context = LocalContext.current

    val app by appDetailsViewModel.app.collectAsStateWithLifecycle()
    val report by appDetailsViewModel.exodusReport.collectAsStateWithLifecycle()
    val reports by appDetailsViewModel.exodusReports.collectAsStateWithLifecycle()

    val headerTitle = when {
        windowAdaptiveInfo.isWindowCompact -> app!!.displayName
        else -> stringResource(R.string.details_privacy)
    }

    when (report) {
        null -> ScreenContentError(
            headerTitle = headerTitle,
            onRequestAnalysis = { context.browse("${EXODUS_SUBMIT_PAGE}${app!!.packageName}") }
        )

        else -> ScreenContentReport(
            headerTitle = headerTitle,
            reports = reports,
            onResolveTrackers = { selected -> exodusViewModel.resolveTrackers(selected) },
            onViewReport = { selected -> context.browse(EXODUS_REPORT_URL + selected.id) },
            onRequestAnalysis = { context.browse("${EXODUS_SUBMIT_PAGE}${app!!.packageName}") }
        )
    }
}

@Composable
private fun ScreenContentReport(
    headerTitle: String? = null,
    reports: List<Report> = emptyList(),
    onResolveTrackers: suspend (Report) -> List<ExodusTracker> = { emptyList() },
    onViewReport: (Report) -> Unit = {},
    onRequestAnalysis: () -> Unit = {}
) {
    var selectedReport by remember { mutableStateOf<Report?>(null) }

    selectedReport?.let { selected ->
        ExodusReportDialog(
            report = selected,
            onResolveTrackers = onResolveTrackers,
            onViewReport = { onViewReport(selected) },
            onDismiss = { selectedReport = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        DetailsHeader(
            title = headerTitle.orEmpty(),
            showBack = false,
            actionIconRes = R.drawable.ic_scan,
            actionLabelRes = R.string.action_request_analysis,
            onAction = onRequestAnalysis
        )

        val listState = rememberLazyListState()
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(bottom = CorusSpace.PageMargin),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                item(key = "history_header") {
                    DetailsSectionHeader(title = stringResource(R.string.exodus_report_history))
                }
                itemsIndexed(
                    items = reports,
                    key = { _, item -> "report-${item.id}" }
                ) { index, historyReport ->
                    VersionRow(
                        report = historyReport,
                        isLatest = index == 0,
                        onClick = { selectedReport = historyReport }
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

@Composable
private fun VersionRow(report: Report, isLatest: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(CorusRadius.MD)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CorusSpace.PageMargin)
            .corusFocusSurface(
                focused = focused,
                shape = shape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(CorusSpace.GutterMD),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
        ) {
            Text(
                text = stringResource(
                    R.string.exodus_history_version,
                    report.version,
                    report.versionCode
                ),
                style = CorusType.TitleMd,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (isLatest) {
                Text(
                    text = stringResource(R.string.exodus_latest),
                    style = CorusType.LabelSm,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(CorusRadius.SM)
                        )
                        .padding(
                            horizontal = CorusSpace.GutterSM,
                            vertical = CorusSpace.GutterXS
                        )
                )
            }
        }
        Text(
            text = stringResource(
                R.string.exodus_history_subtitle,
                formatExodusDate(report.creationDate),
                report.trackers.size
            ),
            style = CorusType.BodyMd,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExodusReportDialog(
    report: Report,
    onResolveTrackers: suspend (Report) -> List<ExodusTracker>,
    onViewReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val trackers by produceState<List<ExodusTracker>?>(initialValue = null, report) {
        value = onResolveTrackers(report)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text(text = report.version, style = CorusType.HeadlineMd)
        },
        text = {
            val resolved = trackers
            when {
                resolved == null -> {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                resolved.isEmpty() -> Text(
                    text = stringResource(R.string.exodus_no_tracker),
                    style = CorusType.BodyMd
                )

                else -> Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
                ) {
                    resolved.forEach { tracker -> ExodusListItem(tracker = tracker) }
                }
            }
        },
        confirmButton = {
            CorusPillButton(
                text = stringResource(R.string.action_close),
                onClick = onDismiss
            )
        },
        dismissButton = {
            CorusPillButton(
                text = stringResource(R.string.exodus_view_report),
                primary = false,
                onClick = onViewReport
            )
        }
    )
}

/** Composable to display errors related to fetching app details. */
@Composable
private fun ScreenContentError(headerTitle: String? = null, onRequestAnalysis: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        DetailsHeader(
            title = headerTitle.orEmpty(),
            showBack = false,
            actionIconRes = R.drawable.ic_scan,
            actionLabelRes = R.string.action_request_analysis,
            onAction = onRequestAnalysis
        )
        Placeholder(
            modifier = Modifier.fillMaxSize(),
            painter = painterResource(R.drawable.ic_disclaimer),
            message = stringResource(R.string.failed_to_fetch_report),
            actionLabel = stringResource(R.string.action_request_analysis),
            onAction = onRequestAnalysis
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun ExodusScreenPreviewReport(@PreviewParameter(AppPreviewProvider::class) app: App) {
    ScreenContentReport(
        headerTitle = app.displayName,
        reports = listOf(
            Report(id = 2, version = "5.2.0", creationDate = "2024-03-11", trackers = listOf(1, 2)),
            Report(id = 1, version = "5.1.0", creationDate = "2023-11-02", trackers = listOf(1))
        )
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun ExodusScreenPreviewError(@PreviewParameter(AppPreviewProvider::class) app: App) {
    ScreenContentError(headerTitle = app.displayName)
}
