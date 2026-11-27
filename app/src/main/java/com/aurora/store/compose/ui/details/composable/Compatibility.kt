/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusInfoPanel
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.data.model.Scores

/**
 * Plexus compatibility result rendered as a Corus read-only info panel.
 * @param needsGms Whether this app needs Google Play Services to work properly
 * @param plexusScores Scores from the Plexus
 */
@Composable
fun Compatibility(needsGms: Boolean, plexusScores: Scores? = null) {
    val rows = buildList {
        if (!needsGms) {
            add(
                stringResource(R.string.details_compatibility_gms_not_required_title) to
                    stringResource(R.string.details_compatibility_gms_not_required_subtitle)
            )
        } else {
            add(
                stringResource(R.string.details_compatibility_gms_required_title) to
                    stringResource(R.string.details_compatibility_gms_required_subtitle)
            )
            add(
                stringResource(R.string.details_compatibility_no_gms) to
                    stringResource(
                        plexusScores?.aosp?.status ?: R.string.details_compatibility_status_unknown
                    )
            )
            add(
                stringResource(R.string.details_compatibility_microg) to
                    stringResource(
                        plexusScores?.microG?.status
                            ?: R.string.details_compatibility_status_unknown
                    )
            )
        }
    }

    CorusInfoPanel(
        title = stringResource(R.string.details_compatibility_title),
        rows = rows,
        modifier = Modifier.padding(horizontal = CorusSpace.PageMargin)
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun CompatibilityPreview() {
    Column(
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Compatibility(needsGms = true)
    }
}
