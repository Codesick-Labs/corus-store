/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.compose.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.model.Report
import com.aurora.store.data.model.formatExodusDate

/**
 * Corus elevated-card version picker. Selecting a version hands its code back
 * to the manual download screen; the list scrolls internally.
 */
@Composable
fun VersionPickerSheet(
    reports: List<Report>,
    loading: Boolean,
    onSelect: (Report) -> Unit,
    onDismiss: () -> Unit
) {
    CorusOverlayDialog(onDismiss = onDismiss) {
        CorusOverlayTitleRow(
            title = stringResource(R.string.manual_download_select_version),
            iconRes = R.drawable.ic_help,
            trailing = {
                CorusPillButton(
                    text = stringResource(R.string.action_back),
                    primary = false,
                    onClick = onDismiss
                )
            }
        )

        AvailabilityWarning()

        when {
            loading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(CorusSpace.GutterXL),
                contentAlignment = Alignment.Center
            ) {
                ContainedLoadingIndicator()
            }

            reports.isEmpty() -> Text(
                text = stringResource(R.string.manual_download_no_versions),
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = CorusSpace.GutterSM)
            )

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(CorusRadius.MD)
                    ),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
            ) {
                itemsIndexed(
                    items = reports,
                    key = { _, report -> "report-${report.id}" }
                ) { index, report ->
                    if (index > 0) CorusOverlayDivider()
                    VersionRow(report = report, onClick = { onSelect(report) })
                }
            }
        }
    }
}

@Composable
private fun AvailabilityWarning() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(CorusRadius.MD)
            )
            .padding(CorusSpace.GutterMD),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_help),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.requiredSize(24.dp)
            )
            Text(
                text = stringResource(R.string.manual_download_availability_warning),
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun VersionRow(report: Report, onClick: () -> Unit) {
    val title = if (report.version.isBlank()) {
        report.versionCode
    } else {
        "${report.version} (${report.versionCode})"
    }
    val date = report.updatedAt.ifBlank { report.creationDate }
    var focused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.MD),
                containerColor = Color.Transparent
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = CorusSpace.GutterMD, vertical = CorusSpace.GutterSM),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (date.isNotBlank()) {
            Text(
                text = formatExodusDate(date),
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
