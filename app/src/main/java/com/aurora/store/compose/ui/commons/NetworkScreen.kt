/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.commons

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.aurora.extensions.isQAndAbove
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

private const val TAG = "NetworkScreen"

/**
 * Full-screen "no network" placeholder shown while NetworkStatus is UNAVAILABLE.
 * Uses the Corus centered elevated-card grammar and keeps the original settings intent flow.
 */
@Composable
fun NetworkScreen() {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(CorusSpace.PageMargin),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 896.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(CorusRadius.LG))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(CorusSpace.GutterXL),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_network),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.requiredSize(48.dp)
            )
            Text(
                text = stringResource(R.string.title_no_network),
                style = CorusType.HeadlineLg,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.check_connectivity),
                style = CorusType.BodyLg,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            CorusPillButton(
                text = stringResource(R.string.action_check),
                onClick = {
                    try {
                        if (isQAndAbove) {
                            context.startActivity(
                                Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                            )
                        } else {
                            context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                        }
                    } catch (_: ActivityNotFoundException) {
                        Log.i(TAG, "Unable to launch network settings")
                        try {
                            context.startActivity(Intent(Settings.ACTION_SETTINGS))
                        } catch (_: Exception) { }
                    }
                }
            )
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun NetworkScreenPreview() {
    NetworkScreen()
}
