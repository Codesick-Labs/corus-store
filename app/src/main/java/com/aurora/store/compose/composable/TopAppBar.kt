/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

/**
 * Corus context header used by every screen that lives under a Scaffold.
 *
 * The public signature is unchanged; only the presentation now follows the
 * approved TV header: 48 dp side margins, 32 dp top and 24 dp bottom padding,
 * headline-lg title and semantic surface/on-surface colours.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun TopAppBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    navigationIcon: Painter = painterResource(R.drawable.ic_arrow_back),
    showNavigationIcon: Boolean = true,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    actions: @Composable (RowScope.() -> Unit) = {}
) {
    val activity = LocalActivity.current as? ComponentActivity
    CorusScaffoldHeader(
        modifier = modifier,
        title = title,
        navigationIcon = navigationIcon,
        showNavigationIcon = showNavigationIcon,
        onBack = { activity?.onBackPressedDispatcher?.onBackPressed() },
        actions = actions
    )
}

/**
 * Context header with the optional body-lg subtitle used by settings and about.
 * When no [navigationIcon] is supplied a Corus pill back control is shown.
 */
@Composable
internal fun CorusScaffoldHeader(
    title: String? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    backLabel: String = stringResource(R.string.action_back),
    navigationIcon: Painter? = null,
    showNavigationIcon: Boolean = true,
    onBack: () -> Unit = {},
    actions: @Composable (RowScope.() -> Unit) = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(
                start = CorusSpace.PageMargin,
                end = CorusSpace.PageMargin,
                top = CorusSpace.GutterXL,
                bottom = CorusSpace.GutterLG
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        if (showNavigationIcon) {
            if (navigationIcon != null) {
                CorusIconAction(
                    icon = navigationIcon,
                    label = backLabel,
                    onClick = onBack
                )
            } else {
                CorusPillButton(text = backLabel, primary = false, onClick = onBack)
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = CorusType.HeadlineLg,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = CorusType.BodyLg,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
        ) {
            actions()
        }
    }
}

/**
 * Surface-container panel with rounded-lg corners. Each row carries the Corus
 * 24 dp inner padding, so the panel itself stays flush with the section grid.
 */
@Composable
internal fun CorusSettingsPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(CorusRadius.LG)
            ),
        content = content
    )
}

/** Headline-md section label used above Corus settings panels. */
@Composable
internal fun CorusSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = CorusType.HeadlineMd,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    )
}

/** CorusSettingsRow wrapped in the shared Corus focus surface. */
@Composable
internal fun CorusSettingsRow(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.LG),
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            .then(
                if (onClick != null) {
                    Modifier
                        .corusTvClickable(onClick = onClick)
                        .onFocusChanged { focused = it.isFocused }
                } else {
                    Modifier
                }
            )
    ) {
        CorusSettingsRow(
            title = title,
            subtitle = subtitle.orEmpty(),
            trailing = { if (trailing != null) trailing() }
        )
    }
}

/** 48x28 switch using the Corus primary/on-primary semantic roles. */
@Composable
internal fun CorusSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.requiredSize(48.dp, 28.dp)
    )
}

/** Settings row whose only action is the Corus detail pill. */
@Composable
internal fun CorusActionRow(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    actionLabel: String = stringResource(R.string.corus_open_details),
    onClick: () -> Unit
) {
    CorusSettingsRow(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        trailing = {
            CorusPillButton(
                text = actionLabel,
                primary = false,
                onClick = onClick
            )
        }
    )
}

/** Settings row whose only action is a Corus switch. */
@Composable
internal fun CorusSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    CorusSettingsRow(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        trailing = {
            CorusSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    )
}

/** Alert dialog using the Corus container fill, headline-md title and pill buttons. */
@Composable
internal fun CorusAlertDialog(
    onDismissRequest: () -> Unit,
    title: String,
    text: @Composable () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    dismissLabel: String? = null,
    onDismiss: () -> Unit = onDismissRequest
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text(text = title, style = CorusType.HeadlineMd) },
        text = text,
        confirmButton = {
            CorusPillButton(
                text = confirmLabel,
                enabled = confirmEnabled,
                onClick = onConfirm
            )
        },
        dismissButton = if (dismissLabel != null) {
            {
                CorusPillButton(
                    text = dismissLabel,
                    primary = false,
                    onClick = onDismiss
                )
            }
        } else {
            null
        }
    )
}

@Composable
private fun CorusIconAction(icon: Painter, label: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .requiredSize(CorusSize.IconButton)
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.Full),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clip(RoundedCornerShape(CorusRadius.Full)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.requiredSize(20.dp)
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun TopAppBarPreview() {
    TopAppBar(
        title = stringResource(R.string.title_about)
    )
}
