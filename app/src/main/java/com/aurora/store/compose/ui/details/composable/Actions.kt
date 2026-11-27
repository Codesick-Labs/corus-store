/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace

/**
 * Primary and secondary details actions as Corus pills.
 *
 * The adaptive-info parameter is retained for API compatibility; the TV layout
 * always gives the two actions equal width inside the identity hero.
 */
@Composable
fun Actions(
    primaryActionDisplayName: String,
    secondaryActionDisplayName: String,
    isPrimaryActionEnabled: Boolean = true,
    isSecondaryActionEnabled: Boolean = true,
    onPrimaryAction: () -> Unit = {},
    onSecondaryAction: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER")
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2()
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        CorusPillButton(
            text = primaryActionDisplayName,
            modifier = Modifier.weight(1f),
            primary = true,
            enabled = isPrimaryActionEnabled,
            onClick = onPrimaryAction
        )
        CorusPillButton(
            text = secondaryActionDisplayName,
            modifier = Modifier.weight(1f),
            primary = false,
            enabled = isSecondaryActionEnabled,
            onClick = onSecondaryAction
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun ActionsPreview() {
    Column(
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Actions(
            primaryActionDisplayName = stringResource(R.string.action_install),
            secondaryActionDisplayName = stringResource(R.string.details_add_to_watchlist)
        )
    }
}
