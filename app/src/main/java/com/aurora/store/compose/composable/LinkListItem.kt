/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.aurora.store.R
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.data.model.Link

@Composable
fun LinkListItem(
    modifier: Modifier = Modifier,
    link: Link,
    onClick: () -> Unit = {},
    iconTint: Color? = null
) {
    AuroraListItem(
        modifier = modifier,
        headline = link.title,
        supporting = link.subtitle,
        onClick = onClick,
        leading = {
            Box(
                modifier = Modifier
                    .requiredSize(CorusSize.IconButton)
                    .clip(RoundedCornerShape(CorusRadius.MD))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(link.icon)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.requiredSize(CorusSize.IconButton),
                    colorFilter = if (iconTint != null) ColorFilter.tint(color = iconTint) else null
                )
            }
        }
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun LinkListItemPreview() {
    LinkListItem(
        link = Link(
            id = 0,
            title = stringResource(R.string.title_about),
            subtitle = stringResource(R.string.corus_about_subtitle),
            url = "https://github.com/Codesick-Labs/corus-store#readme",
            icon = R.drawable.ic_menu_about
        )
    )
}
