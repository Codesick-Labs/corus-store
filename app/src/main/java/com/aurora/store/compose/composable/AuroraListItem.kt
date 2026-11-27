/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

/**
 * Shared Corus TV list row: surface-container card with rounded-lg corners and
 * 24 dp panel padding, a leading slot, stacked text and an optional trailing slot.
 * Focus is the shared 2 dp primary ring plus 1.05 scale; no shadow or fill change.
 */
@Composable
fun AuroraListItem(
    modifier: Modifier = Modifier,
    headline: String,
    supporting: String? = null,
    tertiary: String? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    headlineStyle: TextStyle = CorusType.TitleMd
) {
    var focused by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(CorusRadius.LG)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = cardShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            .then(
                if (onClick != null) {
                    Modifier
                        .corusTvClickable(enabled = enabled, onClick = onClick)
                        .focusable(enabled = enabled)
                        .onFocusChanged { focused = it.isFocused }
                } else {
                    Modifier
                }
            )
            .padding(CorusSpace.GutterLG),
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) leading()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = headline,
                style = headlineStyle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!supporting.isNullOrBlank()) {
                Text(
                    text = supporting,
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!tertiary.isNullOrBlank()) {
                Text(
                    text = tertiary,
                    style = CorusType.MonoMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) trailing()
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun AuroraListItemPreview() {
    AuroraListItem(
        headline = "Example app",
        supporting = "com.example.app",
        tertiary = "v1.0.0 (100)"
    )
}
