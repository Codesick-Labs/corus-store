/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details.composable

import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.app.AnimatedAppIcon
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.model.AppState
import com.aurora.store.util.CommonUtil
import com.aurora.store.util.PackageUtil

/**
 * Corus identity row used inside the app-details hero: 80 dp icon,
 * display-lg title and a title-md primary developer/category line.
 */
@Composable
fun Details(
    app: App,
    state: AppState = AppState.Unavailable,
    onNavigateToDetailsDevProfile: ((developerName: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val versionName = if (state is AppState.Installed) state.versionName else app.versionName
    val versionCode = if (state is AppState.Installed) state.versionCode else app.versionCode
    val speed = if (state is AppState.Downloading) state.speed else 0
    val timeRemaining = if (state is AppState.Downloading) state.timeRemaining else 0
    var focused by remember { mutableStateOf(false) }

    val meta = buildString {
        append(app.developerName)
        app.categoryName?.takeIf { it.isNotBlank() }?.let { category ->
            append(" • ").append(category)
        }
    }

    @Composable
    fun UpdatableVersion() {
        val updateVersion = stringResource(R.string.version, versionName, versionCode)
        val localVersion = stringResource(
            R.string.version,
            PackageUtil.getInstalledVersionName(context, app.packageName),
            PackageUtil.getInstalledVersionCode(context, app.packageName)
        )

        Text(
            style = CorusType.BodyMd,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            text = buildAnnotatedString {
                when (LocalLayoutDirection.current) {
                    LayoutDirection.Ltr -> append(localVersion)
                    LayoutDirection.Rtl -> append(updateVersion)
                }

                append(" ")
                appendInlineContent("iconId", "[arrow]")
                append(" ")

                when (LocalLayoutDirection.current) {
                    LayoutDirection.Ltr -> append(updateVersion)
                    LayoutDirection.Rtl -> append(localVersion)
                }
            },
            inlineContent = mapOf(
                "iconId" to InlineTextContent(
                    Placeholder(
                        width = CorusType.BodyMd.fontSize,
                        height = CorusType.BodyMd.fontSize,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                    )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_forward),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            Text(
                text = app.displayName,
                style = CorusType.DisplayLg,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = CorusSpace.GutterSM, vertical = CorusSpace.GutterXS)
                    .then(
                        if (onNavigateToDetailsDevProfile != null) {
                            Modifier
                                .corusFocusSurface(
                                    focused = focused,
                                    shape = RoundedCornerShape(CorusRadius.SM),
                                    containerColor = androidx.compose.ui.graphics.Color.Transparent
                                )
                                .corusTvClickable {
                                    onNavigateToDetailsDevProfile(app.developerName)
                                }
                                .focusable()
                                .onFocusChanged { focused = it.isFocused }
                        } else {
                            Modifier
                        }
                    )
            ) {
                Text(
                    text = meta,
                    style = CorusType.TitleMd,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedContent(targetState = state::class, label = "DetailsState") { currentState ->
                if (currentState == AppState.Updatable::class) {
                    UpdatableVersion()
                    return@AnimatedContent
                }

                Text(
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = when (currentState) {
                        AppState.Downloading::class -> {
                            "${Formatter.formatShortFileSize(context, speed)}/s" +
                                ", " + CommonUtil.getETAString(context, timeRemaining)
                        }

                        AppState.Installing::class -> stringResource(R.string.action_installing)

                        AppState.Queued::class -> stringResource(R.string.status_queued)

                        AppState.Purchasing::class ->
                            stringResource(R.string.preparing_to_download)

                        AppState.Verifying::class ->
                            stringResource(R.string.verifying_downloads)

                        else -> {
                            stringResource(R.string.version, versionName, versionCode)
                        }
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        AnimatedAppIcon(
            modifier = Modifier.requiredSize(80.dp),
            iconUrl = app.iconArtwork.url,
            inProgress = state.inProgress(),
            progress = state.progress()
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun DetailsPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    Details(app = app)
}
