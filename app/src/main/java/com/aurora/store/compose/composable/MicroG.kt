/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.util.fastForEach
import com.aurora.extensions.browse
import com.aurora.store.R
import com.aurora.store.compose.composable.app.AnimatedAppIcon
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.model.ExternalItem
import com.aurora.store.data.model.InstallStatus
import com.aurora.store.data.model.Link
import com.aurora.store.util.CommonUtil.getETAString
import com.aurora.store.viewmodel.onboarding.MicroGUIState

/**
 * Composable to display suggestion to install microG
 * @param modifier Modifier for the composable
 * @param onInstall Callback when user requests installing microG bundle
 * @param onRetry Callback when user retries after a failed download
 * @param onTOSChecked Callback when user toggles the TOS checkbox
 */
@Composable
fun MicroG(
    modifier: Modifier = Modifier,
    uiState: MicroGUIState,
    onInstall: () -> Unit = {},
    onRetry: () -> Unit = {},
    onTOSChecked: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var isChecked by rememberSaveable { mutableStateOf(false) }
    val links = listOf(
        Link(
            id = 2,
            title = stringResource(R.string.details_dev_website),
            subtitle = stringResource(R.string.microg_website),
            icon = R.drawable.ic_network,
            url = "https://microG.org"
        ),
        Link(
            id = 4,
            title = stringResource(R.string.privacy_policy_title),
            subtitle = stringResource(R.string.microg_privacy_policy),
            icon = R.drawable.ic_privacy,
            url = "https://microg.org/privacy.html"
        ),
        Link(
            id = 5,
            title = stringResource(R.string.menu_disclaimer),
            subtitle = stringResource(R.string.microg_license_agreement),
            icon = R.drawable.ic_disclaimer,
            url = "https://raw.githubusercontent.com/microg/GmsCore/refs/heads/master/LICENSE"
        )
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = CorusSpace.GutterMD,
                vertical = CorusSpace.GutterSM
            ),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)) {
            Text(
                text = stringResource(R.string.onboarding_gms_microg),
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            links.fastForEach { link ->
                LinkListItem(
                    link = link,
                    onClick = { context.browse(link.url) },
                    iconTint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            uiState.items.fastForEach { item ->
                MicroGItemRow(item = item)
            }

            if (!uiState.isInProgress && !uiState.isInstalled && !uiState.hasFailed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(CorusRadius.LG)
                        )
                        .padding(CorusSpace.GutterLG),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = {
                            isChecked = it
                            onTOSChecked(it)
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = MaterialTheme.colorScheme.primary,
                            uncheckedColor = MaterialTheme.colorScheme.outline,
                            checkmarkColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    Text(
                        text = stringResource(R.string.onboarding_gms_agreement),
                        style = CorusType.BodyMd,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!uiState.isInProgress && !uiState.isInstalled && !uiState.isOnline) {
                Text(
                    text = stringResource(R.string.check_connectivity),
                    style = CorusType.LabelSm,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (!uiState.isInProgress && !uiState.isInstalled) {
                val isRetry = uiState.hasFailed
                MicroGActionButton(
                    label = stringResource(
                        if (isRetry) R.string.action_retry else R.string.action_install_microG
                    ),
                    enabled = uiState.isOnline && (isRetry || isChecked),
                    destructive = isRetry,
                    onClick = if (isRetry) onRetry else onInstall
                )
            }
        }
    }
}

/** Corus status card for one microG component. */
@Composable
private fun MicroGItemRow(item: ExternalItem) {
    val context = LocalContext.current
    val inProgress = item.status == InstallStatus.DOWNLOADING ||
        item.status == InstallStatus.INSTALLING

    val statusText = stringResource(item.status.localized)
    val statusColor = when (item.status) {
        InstallStatus.FAILED -> MaterialTheme.colorScheme.error
        InstallStatus.INSTALLED -> MaterialTheme.colorScheme.primary
        else -> Color.Unspecified
    }
    val detailText = when (item.status) {
        InstallStatus.DOWNLOADING -> {
            val downloaded = Formatter.formatShortFileSize(
                context,
                (item.size * item.progress / 100L).coerceAtLeast(0L)
            )
            val total = Formatter.formatShortFileSize(context, item.size)
            val speed = Formatter.formatShortFileSize(context, item.speed)
            val eta = getETAString(context, item.timeRemaining)
            "$downloaded / $total • $speed/s • $eta"
        }

        else -> Formatter.formatShortFileSize(context, item.size)
    }
    val trailingIcon = when (item.status) {
        InstallStatus.INSTALLED -> R.drawable.ic_check
        InstallStatus.FAILED -> R.drawable.ic_menu_about
        else -> null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(CorusRadius.LG)
            )
            .padding(CorusSpace.GutterLG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Box(
            modifier = Modifier
                .requiredSize(CorusSpace.GutterLG * 2f)
                .clip(RoundedCornerShape(CorusRadius.MD))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            AnimatedAppIcon(
                modifier = Modifier.requiredSize(CorusSpace.GutterLG * 2f),
                iconUrl = item.iconURL,
                inProgress = inProgress,
                progress = item.progress.toFloat()
            )
        }
        Column(
            modifier = Modifier.weight(1F),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            Text(
                text = item.displayName,
                style = CorusType.TitleMd,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = statusText,
                style = CorusType.LabelSm,
                color = statusColor
            )
            Text(
                text = detailText,
                style = CorusType.MonoMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailingIcon != null) {
            Box(
                modifier = Modifier
                    .requiredSize(CorusSize.IconButton)
                    .clip(RoundedCornerShape(CorusRadius.Full))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(trailingIcon),
                    contentDescription = statusText,
                    tint = statusColor,
                    modifier = Modifier.requiredSize(CorusSpace.GutterLG)
                )
            }
        }
    }
}

/** Corus pill action whose retry variant uses the destructive container role. */
@Composable
private fun MicroGActionButton(
    label: String,
    enabled: Boolean,
    destructive: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val container = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainer
        destructive -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.primary
    }
    val content = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        destructive -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onPrimary
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(CorusSize.ButtonHeight)
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.Full),
                containerColor = container
            )
            .corusTvClickable(enabled = enabled, onClick = onClick)
            .focusable(enabled = enabled)
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = CorusSpace.GutterLG),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = CorusType.LabelLg,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun previewItems(
    companionState: InstallStatus = InstallStatus.PENDING,
    companionProgress: Int = 0
): List<ExternalItem> = listOf(
    ExternalItem(
        packageName = "",
        displayName = "microG Services",
        iconURL = "",
        size = 98_765_432L,
        status = companionState,
        progress = companionProgress
    ),
    ExternalItem(
        packageName = "",
        displayName = "microG Companion",
        iconURL = "",
        size = 1_234_567L,
        status = companionState,
        progress = companionProgress
    )
)

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun MicroGReadyPreview() {
    MicroG(uiState = MicroGUIState(items = previewItems()))
}
