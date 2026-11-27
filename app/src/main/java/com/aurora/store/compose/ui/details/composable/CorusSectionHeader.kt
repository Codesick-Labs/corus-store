/*
 * Corus Store TV frontend — Corus section heading used by detail surfaces.
 */

package com.aurora.store.compose.ui.details.composable

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

/** Corus section heading: headline-md with the standard page gutters. */
@Composable
fun DetailsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val focusShape = RoundedCornerShape(CorusRadius.MD)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CorusSpace.PageMargin)
            .then(
                if (onClick != null) {
                    Modifier
                        .corusFocusSurface(
                            focused = focused,
                            shape = focusShape,
                            containerColor = Color.Transparent
                        )
                        .corusTvClickable(onClick = onClick)
                        .focusable()
                        .onFocusChanged { focused = it.isFocused }
                        .padding(CorusSpace.GutterSM)
                } else {
                    Modifier
                }
            ),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
    ) {
        Text(
            text = title,
            style = CorusType.HeadlineMd,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
