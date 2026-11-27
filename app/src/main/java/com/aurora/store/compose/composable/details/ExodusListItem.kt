/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable.details

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.extensions.browse
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.model.ExodusTracker

/**
 * Composable to display details about a tracker reported by Exodus Privacy
 * @param modifier The modifier to be applied to the composable
 * @param tracker Tracker to display details about
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExodusListItem(modifier: Modifier = Modifier, tracker: ExodusTracker) {
    val context = LocalContext.current
    var focused by remember { mutableStateOf(false) }
    val hasUrl = tracker.url.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.LG),
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            .then(
                if (hasUrl) {
                    Modifier
                        .corusTvClickable { context.browse(tracker.url) }
                        .focusable()
                        .onFocusChanged { focused = it.isFocused }
                } else {
                    Modifier
                }
            )
            .padding(CorusSpace.GutterLG),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        Text(
            text = tracker.name,
            style = CorusType.TitleMd,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (tracker.categories.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
            ) {
                tracker.categories.forEach { category -> CategoryChip(category) }
            }
        }
        Text(
            text = tracker.signature,
            style = CorusType.BodyMd,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CategoryChip(category: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(CorusRadius.Full))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(
                horizontal = CorusSpace.GutterMD,
                vertical = CorusSpace.GutterXS
            )
    ) {
        Text(
            text = category,
            style = CorusType.LabelSm,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun ExodusListItemPreview() {
    ExodusListItem(
        tracker = ExodusTracker(
            name = "Sample Analytics",
            signature = "com.example.analytics.|com.example.sample.",
            date = "2026-03-17",
            url = "https://example.com/corus-store/analytics",
            categories = listOf("Analytics", "Advertisement")
        )
    )
}
