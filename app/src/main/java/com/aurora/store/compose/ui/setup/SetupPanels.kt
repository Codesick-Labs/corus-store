/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusFilterChip
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.CorusTextAction
import com.aurora.store.compose.composable.PermissionList
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.model.Permission
import com.aurora.store.data.model.PermissionType

private val PillShape = RoundedCornerShape(CorusRadius.Full)
private val CardShape = RoundedCornerShape(CorusRadius.LG)

/** Interest chips are local setup state only; order defines the saved bit mask. */
val SetupInterestLabels = listOf(
    R.string.corus_interest_4k_cinema,
    R.string.corus_interest_controller_games,
    R.string.corus_interest_music_hifi,
    R.string.corus_interest_coop_racing,
    R.string.corus_interest_ambient_relax,
    R.string.setup_interest_puzzle_trivia,
    R.string.setup_interest_action_adventure,
    R.string.setup_interest_sports,
    R.string.setup_interest_kids_family,
    R.string.setup_interest_education,
    R.string.setup_interest_news_lifestyle,
    R.string.setup_interest_tools_utilities
)

/**
 * Corus step pills for the setup header. The active pill uses the secondary
 * container fill; completed/upcoming pills stay on the plain surface container.
 */
@Composable
fun SetupProgressPills(currentStep: Int, modifier: Modifier = Modifier) {
    val labels = listOf(
        R.string.setup_step_sign_in,
        R.string.setup_step_interests,
        R.string.setup_step_permissions,
        R.string.setup_step_ready
    )
    val active = currentStep.coerceIn(labels.indices)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        labels.forEachIndexed { index, labelRes ->
            val selected = index == active
            Box(
                modifier = Modifier
                    .background(
                        color = if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        shape = PillShape
                    )
                    .padding(horizontal = CorusSpace.GutterMD, vertical = 4.dp)
            ) {
                Text(
                    text = "${index + 1}. ${stringResource(labelRes)}",
                    style = CorusType.LabelSm,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Sign-in panel. Native device accounts come from the system AccountManager, with microG as the
 * first priority. Devices without microG can use the WebView Google sign-in fallback; there is no
 * QR code or password field in the storefront chrome.
 */
@Composable
fun SetupSignInPanel(
    statusMessage: String,
    statusIsError: Boolean,
    canSignIn: Boolean,
    canWebSignIn: Boolean,
    canAnonymous: Boolean,
    showSettingsAction: Boolean,
    loading: Boolean,
    onSignIn: () -> Unit,
    onWebSignIn: () -> Unit,
    onAnonymous: () -> Unit,
    onGuest: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterXL)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                Text(
                    text = stringResource(R.string.setup_sign_in_title),
                    style = CorusType.DisplayLg,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.setup_sign_in_subtitle),
                    style = CorusType.BodyLg,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(CorusSpace.GutterSM))

                CorusTextAction(
                    text = stringResource(R.string.setup_guest),
                    onClick = onGuest
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = CardShape
                        )
                        .padding(CorusSpace.GutterXL),
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                    ) {
                        Box(
                            modifier = Modifier
                                .requiredSize(48.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = PillShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_account_manager),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.requiredSize(24.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)) {
                            Text(
                                text = stringResource(R.string.setup_device_sign_in_title),
                                style = CorusType.HeadlineMd,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.setup_device_sign_in_body),
                                style = CorusType.BodyMd,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                    )

                    if (statusMessage.isNotBlank()) {
                        Text(
                            text = statusMessage,
                            style = CorusType.BodyMd,
                            color = if (statusIsError) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM),
                        horizontalAlignment = Alignment.End
                    ) {
                        if (showSettingsAction) {
                            CorusPillButton(
                                text = stringResource(R.string.account_native_settings),
                                modifier = Modifier.fillMaxWidth(),
                                primary = false,
                                onClick = onOpenSettings
                            )
                        }
                        CorusPillButton(
                            text = stringResource(R.string.setup_sign_in_microg),
                            modifier = Modifier.fillMaxWidth(),
                            primary = true,
                            enabled = canSignIn && !loading,
                            onClick = onSignIn
                        )
                        if (canWebSignIn) {
                            CorusPillButton(
                                text = stringResource(R.string.setup_sign_in_web),
                                modifier = Modifier.fillMaxWidth(),
                                primary = false,
                                enabled = !loading,
                                onClick = onWebSignIn
                            )
                        }
                        CorusPillButton(
                            text = stringResource(R.string.setup_anonymous),
                            modifier = Modifier.fillMaxWidth(),
                            primary = false,
                            enabled = canAnonymous && !loading,
                            onClick = onAnonymous
                        )
                    }

                    if (loading) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.requiredSize(28.dp),
                                strokeWidth = 4.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.padding(horizontal = CorusSpace.GutterSM))
                            Text(
                                text = stringResource(R.string.session_verifying),
                                style = CorusType.BodyMd,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Corus interest selection panel. Selection stays entirely with [onToggle]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupInterestsPanel(selected: Set<Int>, onToggle: (Int) -> Unit) {
    val interests = SetupInterestLabels.map { stringResource(it) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
    ) {
        Text(
            text = stringResource(R.string.setup_interests_title),
            style = CorusType.DisplayLg,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.setup_interests_subtitle),
            style = CorusType.BodyLg,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = CardShape
                )
                .padding(CorusSpace.GutterXL),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                interests.forEachIndexed { index, label ->
                    CorusFilterChip(
                        label = label,
                        selected = index in selected,
                        onClick = { onToggle(index) }
                    )
                }
            }
        }
    }
}

/**
 * Permission step. JIO STB and other custom TV firmwares often deny installer access at first
 * run even though the manifest declares it, so the user must explicitly allow Corus here.
 */
@Composable
fun SetupPermissionsPanel(
    permissions: List<Permission>,
    installPermissionGranted: Boolean,
    onPermissionCallback: (PermissionType) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)) {
            Text(
                text = stringResource(R.string.setup_permissions_title),
                style = CorusType.DisplayLg,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.setup_permissions_subtitle),
                style = CorusType.BodyLg,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!installPermissionGranted) {
                Text(
                    text = stringResource(R.string.setup_permissions_install_required),
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        PermissionList(
            modifier = Modifier.weight(1f),
            permissions = permissions,
            onPermissionCallback = onPermissionCallback
        )
    }
}

/** Corus ready panel. The bottom navigation owns the Open Store action. */
@Composable
fun SetupReadyPanel(accountLabel: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = CardShape
                )
                .padding(CorusSpace.GutterXL),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                Box(
                    modifier = Modifier
                        .requiredSize(48.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = PillShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.requiredSize(24.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)) {
                    Text(
                        text = stringResource(R.string.setup_ready_title, accountLabel),
                        style = CorusType.HeadlineMd,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.setup_ready_subtitle),
                        style = CorusType.BodyMd,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.setup_footer_device),
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(
                        R.string.setup_device_id,
                        stringResource(R.string.corus_setup_device_id)
                    ),
                    style = CorusType.MonoMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
