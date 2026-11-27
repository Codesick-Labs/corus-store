/*
 * Corus Store TV carousel rows for on-device recommendation results.
 */

package com.aurora.store.compose.ui.recommendation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.aurora.gplayapi.data.models.App
import com.aurora.store.compose.composable.CorusTvAppGrid
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

@Composable
fun CorusRecommendationSection(
    title: String,
    apps: List<App>,
    onAppClick: (App) -> Unit,
    modifier: Modifier = Modifier
) {
    if (apps.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Text(
            text = title,
            style = CorusType.HeadlineMd,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = CorusSpace.PageMargin)
        )
        // CorusTvAppGrid already applies the standard page margin. Adding it here as well
        // made recommendation cards narrower and visually inset compared with every other row.
        CorusTvAppGrid(apps = apps, onAppClick = onAppClick)
    }
}
