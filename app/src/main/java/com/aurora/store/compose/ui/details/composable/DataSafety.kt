/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.extensions.browse
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.datasafety.Entry
import com.aurora.gplayapi.data.models.datasafety.EntryType
import com.aurora.gplayapi.data.models.datasafety.Report
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusAttributeItem
import com.aurora.store.compose.composable.CorusTextAction
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

/** Corus data-safety section with a privacy-policy text action. */
@Composable
fun DataSafety(report: Report, privacyPolicyUrl: String) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CorusSpace.PageMargin),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.details_data_safety_title),
                style = CorusType.TitleLg,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            CorusTextAction(
                text = stringResource(R.string.privacy_policy_title),
                onClick = { context.browse(privacyPolicyUrl) }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CorusSpace.PageMargin)
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(CorusRadius.LG)
                )
                .padding(CorusSpace.GutterLG),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            Text(
                text = stringResource(R.string.details_data_safety_subtitle),
                style = CorusType.TitleLg,
                color = MaterialTheme.colorScheme.onSurface
            )

            report.entries.groupBy { it.type }.forEach { (type, entries) ->
                when (type) {
                    EntryType.DATA_COLLECTED -> {
                        CorusAttributeItem(
                            label = stringResource(R.string.details_data_safety_collect),
                            value = entries.first().subEntries.joinToString(", ") { it.name }
                                .ifBlank {
                                    stringResource(R.string.details_data_safety_collect_none)
                                }
                        )
                    }

                    EntryType.DATA_SHARED -> {
                        CorusAttributeItem(
                            label = stringResource(R.string.details_data_safety_shared),
                            value = entries.first().subEntries.joinToString(", ") { it.name }
                                .ifBlank {
                                    stringResource(R.string.details_data_safety_share_none)
                                }
                        )
                    }

                    else -> {}
                }
            }
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun DataSafetyPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        DataSafety(
            privacyPolicyUrl = app.privacyPolicyUrl,
            report = Report(
                packageName = app.packageName,
                entries = listOf(
                    Entry(
                        type = EntryType.DATA_COLLECTED,
                        name = String(),
                        description = String()
                    ),
                    Entry(
                        type = EntryType.DATA_SHARED,
                        name = String(),
                        description = String()
                    )
                )
            )
        )
    }
}
