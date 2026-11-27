/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.commons

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusFilterChip
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.sheets.CorusOverlayDialog
import com.aurora.store.compose.ui.sheets.CorusOverlayDivider
import com.aurora.store.compose.ui.sheets.CorusOverlayTitleRow

/**
 * Sheet that lets the user choose how a list of installed apps is sorted and
 * filtered. Edits propagate immediately via [onStateChange]; the sheet itself is
 * stateless.
 *
 * @param installers Map of installer package name to human-readable label, used
 *  to populate the installer filter chips. When empty the installer row is
 *  hidden.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SortFilterSheet(
    state: SortFilterState,
    installers: Map<String, String>,
    onStateChange: (SortFilterState) -> Unit,
    onDismiss: () -> Unit
) {
    CorusOverlayDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
        ) {
            CorusOverlayTitleRow(
                title = stringResource(R.string.installed_sort_filter),
                iconRes = R.drawable.ic_filter,
                trailing = {
                    CorusPillButton(
                        text = stringResource(R.string.action_close),
                        primary = false,
                        onClick = onDismiss
                    )
                }
            )

            SortSection(state = state, onStateChange = onStateChange)

            CorusOverlayDivider()

            FilterSection(
                state = state,
                installers = installers,
                onStateChange = onStateChange
            )
        }
    }
}

@Composable
private fun SortSection(state: SortFilterState, onStateChange: (SortFilterState) -> Unit) {
    CorusOverlayTitleRow(
        title = stringResource(R.string.installed_sort_by),
        iconRes = R.drawable.ic_tune
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
    ) {
        SortBy.entries.forEach { option ->
            SelectableRow(
                label = stringResource(option.labelRes()),
                selected = state.sortBy == option,
                onClick = { onStateChange(state.copy(sortBy = option)) }
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        SortOrder.entries.forEach { order ->
            CorusFilterChip(
                label = stringResource(order.labelRes()),
                selected = state.sortOrder == order,
                onClick = { onStateChange(state.copy(sortOrder = order)) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSection(
    state: SortFilterState,
    installers: Map<String, String>,
    onStateChange: (SortFilterState) -> Unit
) {
    CorusOverlayTitleRow(
        title = stringResource(R.string.installed_filter),
        iconRes = R.drawable.ic_filter
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
    ) {
        AppType.entries.forEach { type ->
            CheckableRow(
                label = stringResource(type.labelRes()),
                checked = type in state.appTypes,
                onCheckedChange = { checked ->
                    val next = if (checked) state.appTypes + type else state.appTypes - type
                    // Always keep at least one type selected to avoid an empty list.
                    if (next.isNotEmpty()) onStateChange(state.copy(appTypes = next))
                }
            )
        }
    }

    if (installers.isNotEmpty()) {
        Text(
            text = stringResource(R.string.installed_filter_installer),
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = CorusSpace.GutterSM)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
        ) {
            CorusFilterChip(
                label = stringResource(R.string.installed_filter_all),
                selected = state.installer == null,
                onClick = { onStateChange(state.copy(installer = null)) }
            )
            installers.entries.sortedBy { it.value.lowercase() }.forEach { (pkg, label) ->
                CorusFilterChip(
                    label = label,
                    selected = state.installer == pkg,
                    onClick = {
                        onStateChange(
                            state.copy(installer = if (state.installer == pkg) null else pkg)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SelectableRow(label: String, selected: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(CorusRadius.MD)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = shape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = CorusSpace.GutterMD, vertical = CorusSpace.GutterSM),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Box(
            modifier = Modifier
                .requiredSize(20.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .requiredSize(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
        Text(
            text = label,
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CheckableRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(CorusRadius.MD)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = shape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
            .corusTvClickable { onCheckedChange(!checked) }
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = CorusSpace.GutterMD, vertical = CorusSpace.GutterSM),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Box(
            modifier = Modifier
                .requiredSize(20.dp)
                .clip(RoundedCornerShape(CorusRadius.SM))
                .background(
                    color = if (checked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                )
                .border(
                    width = 2.dp,
                    color = if (checked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                    shape = RoundedCornerShape(CorusRadius.SM)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.requiredSize(16.dp)
                )
            }
        }
        Text(
            text = label,
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun SortFilterSheetPreview() {
    SortFilterSheet(
        state = SortFilterState(),
        installers = mapOf(
            "com.android.vending" to "App catalog",
            "com.aurora.store" to "Corus Store",
            "org.fdroid.fdroid" to "F-Droid"
        ),
        onStateChange = {},
        onDismiss = {}
    )
}
