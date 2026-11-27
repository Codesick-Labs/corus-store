/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.preferences.security

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.aurora.extensions.toast
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusScaffoldHeader
import com.aurora.store.compose.composable.CorusSettingsPanel
import com.aurora.store.compose.composable.CorusSwitchRow
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.util.AppLockAuthenticator
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCE_APP_LOCK_ENABLED
import com.aurora.store.util.Preferences.PREFERENCE_CONFIRM_EXTERNAL_DEEPLINK
import com.aurora.store.util.save

@Composable
fun SecurityPreferenceScreen() {
    ScreenContent()
}

@Composable
private fun ScreenContent() {
    val context = LocalContext.current
    val activity = LocalActivity.current as? ComponentActivity
    var appLockEnabled by remember {
        mutableStateOf(Preferences.getBoolean(context, PREFERENCE_APP_LOCK_ENABLED, false))
    }
    var confirmDeepLink by remember {
        mutableStateOf(
            Preferences.getBoolean(context, PREFERENCE_CONFIRM_EXTERNAL_DEEPLINK, true)
        )
    }

    fun setAppLock(enabled: Boolean) {
        // Refuse to enable the lock when the device has no biometric or screen-lock to fall back on
        if (enabled && !AppLockAuthenticator.canAuthenticate(context)) {
            context.toast(R.string.app_lock_no_credential)
            return
        }
        appLockEnabled = enabled
        context.save(PREFERENCE_APP_LOCK_ENABLED, enabled)
    }

    fun setConfirmDeepLink(enabled: Boolean) {
        confirmDeepLink = enabled
        context.save(PREFERENCE_CONFIRM_EXTERNAL_DEEPLINK, enabled)
    }

    Scaffold(
        topBar = {
            CorusScaffoldHeader(
                title = stringResource(R.string.title_security),
                subtitle = stringResource(R.string.app_lock_summary),
                backLabel = stringResource(R.string.notifications_back_home),
                onBack = { activity?.onBackPressedDispatcher?.onBackPressed() }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .widthIn(max = 1024.dp)
                .padding(horizontal = CorusSpace.PageMargin)
                .padding(bottom = CorusSpace.PageMargin),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.Section)
        ) {
            item {
                CorusSettingsPanel {
                    CorusSwitchRow(
                        title = stringResource(R.string.app_lock_title),
                        subtitle = stringResource(R.string.app_lock_summary),
                        checked = appLockEnabled,
                        onCheckedChange = { setAppLock(it) }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    CorusSwitchRow(
                        title = stringResource(R.string.confirm_deeplink_title),
                        subtitle = stringResource(R.string.confirm_deeplink_summary),
                        checked = confirmDeepLink,
                        onCheckedChange = { setConfirmDeepLink(it) }
                    )
                }
            }
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun SecurityPreferenceScreenPreview() {
    ScreenContent()
}
