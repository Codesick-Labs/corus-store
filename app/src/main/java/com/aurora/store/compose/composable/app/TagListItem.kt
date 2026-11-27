/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable.app

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.store.R
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

/**
 * Composable to show a tag related to an app as a Corus selected chip.
 * @param modifier The modifier to be applied to the composable
 * @param label Label of the tag
 * @param painter Painter to draw the icon
 * @param onClick Callback when this composable is clicked
 */
@Composable
fun TagListItem(
    modifier: Modifier = Modifier,
    label: String,
    painter: Painter,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.Full),
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(
                horizontal = CorusSpace.GutterMD,
                vertical = CorusSpace.GutterXS
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
    ) {
        Icon(
            painter = painter,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.requiredSize(CorusSpace.GutterMD)
        )
        Text(
            text = label,
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun TagListItemPreview() {
    TagListItem(
        label = stringResource(R.string.details_free),
        painter = painterResource(R.drawable.ic_paid)
    )
}
