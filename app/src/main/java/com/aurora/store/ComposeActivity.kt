/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.extensions.getPackageName
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusInstalledToast
import com.aurora.store.compose.composition.LocalNetworkStatus
import com.aurora.store.compose.composition.LocalTopBarVisibility
import com.aurora.store.compose.composition.LocalUI
import com.aurora.store.compose.composition.UI
import com.aurora.store.compose.composition.rememberCorusTopBarVisibility
import com.aurora.store.compose.navigation.NavDisplay
import com.aurora.store.compose.navigation.Screen
import com.aurora.store.compose.theme.AuroraTheme
import com.aurora.store.compose.ui.lock.AppLockScreen
import com.aurora.store.data.AppLockManager
import com.aurora.store.data.event.InstallerEvent
import com.aurora.store.data.model.NetworkStatus
import com.aurora.store.data.providers.NetworkProvider
import com.aurora.store.data.receiver.MigrationReceiver
import com.aurora.store.util.AppLockAuthenticator
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.delay

@AndroidEntryPoint
class ComposeActivity : FragmentActivity() {

    @Inject lateinit var networkProvider: NetworkProvider

    @Inject lateinit var appLockManager: AppLockManager

    override fun onCreate(savedInstanceState: Bundle?) {
        MigrationReceiver.runMigrationsIfRequired(this)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        intent.setExtrasClassLoader(Screen::class.java.classLoader)

        val startDestination = resolveStartDestination()

        val isTv = PackageUtil.isTv(this)
        val localUI = if (isTv) UI.TV else UI.DEFAULT

        // No grey system bar under the TV chrome. On TV it is hidden outright;
        // elsewhere it stays functional but transparent with no contrast scrim.
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        if (isTv) {
            WindowCompat.getInsetsController(window, window.decorView)
                ?.hide(WindowInsetsCompat.Type.navigationBars())
        }

        setContent {
            val networkStatus by networkProvider.status.collectAsStateWithLifecycle(
                initialValue = NetworkStatus.AVAILABLE
            )
            AuroraTheme {
                var installedPackage by remember { mutableStateOf<String?>(null) }
                val topBarVisibility = rememberCorusTopBarVisibility()

                // One global install confirmation for every install path: details,
                // updates, downloads and bulk actions all emit the same event.
                LaunchedEffect(Unit) {
                    AuroraApp.events.installerEvent.collect { event ->
                        if (event is InstallerEvent.Installed) {
                            installedPackage = event.packageName
                        }
                    }
                }

                LaunchedEffect(installedPackage) {
                    if (installedPackage != null) {
                        delay(2600)
                        installedPackage = null
                    }
                }

                var lockState by remember {
                    mutableStateOf(
                        if (appLockManager.shouldLock(this@ComposeActivity)) {
                            LockState.AUTHENTICATING
                        } else {
                            LockState.UNLOCKED
                        }
                    )
                }

                // Keep FLAG_SECURE on until unlocked; auto-prompt while authenticating
                LaunchedEffect(lockState) {
                    when (lockState) {
                        LockState.AUTHENTICATING -> {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            promptUnlock(
                                onSuccess = { lockState = LockState.UNLOCKED },
                                onError = { lockState = LockState.LOCKED }
                            )
                        }

                        LockState.LOCKED -> window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        LockState.UNLOCKED ->
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                // Re-lock when returning from the background past the grace timeout
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_STOP -> appLockManager.onBackgrounded()
                            Lifecycle.Event.ON_START ->
                                if (lockState == LockState.UNLOCKED &&
                                    appLockManager.shouldLock(this@ComposeActivity)
                                ) {
                                    lockState = LockState.AUTHENTICATING
                                }

                            else -> {}
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                        .nestedScroll(topBarVisibility.nestedScrollConnection)
                ) {
                    // Keep only the real system-bar inset. The old extra 16 dp bottom
                    // clearance showed as an overlapping dark line on TV.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                    ) {
                        when (lockState) {
                            LockState.UNLOCKED -> CompositionLocalProvider(
                                LocalUI provides localUI,
                                LocalNetworkStatus provides networkStatus,
                                LocalTopBarVisibility provides topBarVisibility
                            ) {
                                NavDisplay(startDestination = startDestination)
                            }

                            // Plain surface behind the prompt so dismissing it doesn't flash the lock card
                            LockState.AUTHENTICATING ->
                                Surface(modifier = Modifier.fillMaxSize()) {}

                            LockState.LOCKED -> AppLockScreen(
                                onUnlock = { lockState = LockState.AUTHENTICATING }
                            )
                        }
                    }

                    installedPackage?.let { packageName ->
                        CorusInstalledToast(
                            packageName = packageName,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 32.dp, end = 96.dp)
                        )
                    }
                }
            }
        }
    }

    private fun promptUnlock(onSuccess: () -> Unit, onError: () -> Unit) {
        AppLockAuthenticator.authenticate(
            activity = this,
            title = getString(R.string.app_lock_prompt_title),
            subtitle = getString(R.string.app_lock_prompt_subtitle),
            onSuccess = {
                appLockManager.markUnlocked()
                onSuccess()
            },
            onError = { onError() }
        )
    }

    private fun resolveStartDestination(): Screen {
        // Parcel-based navigation (e.g. from NotificationUtil or DeepLinkConfirmActivity, which
        // owns the external ACTION_VIEW market:// and play.google.com deep links)
        IntentCompat.getParcelableExtra(intent, Screen.PARCEL_KEY, Screen::class.java)
            ?.let { return it }

        // SEND / SHOW_APP_INFO — getPackageName() handles both
        intent.getPackageName()?.let { return Screen.AppDetails(it) }

        return defaultStart()
    }

    private fun defaultStart(): Screen = when {
        !Preferences.getBoolean(this, Preferences.PREFERENCE_INTRO) -> Screen.Onboarding
        // Home is the TV landing screen. The legacy default-tab preference still
        // describes Apps/Games/Updates for the in-app setting, but cold start always
        // opens Home so favourites and discovery are visible immediately.
        else -> Screen.Main(initialTab = -1)
    }

    private enum class LockState { AUTHENTICATING, LOCKED, UNLOCKED }
}
