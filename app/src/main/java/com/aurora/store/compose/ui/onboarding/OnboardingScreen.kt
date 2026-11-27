/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.onboarding

import android.accounts.AccountManager
import android.app.Activity
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.gplayapi.helpers.AuthHelper
import com.aurora.store.AuroraApp
import com.aurora.store.BuildConfig
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusBrandLockup
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composition.LocalNetworkStatus
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.ui.setup.SetupInterestLabels
import com.aurora.store.compose.ui.setup.SetupInterestsPanel
import com.aurora.store.compose.ui.setup.SetupPermissionsPanel
import com.aurora.store.compose.ui.setup.SetupProgressPills
import com.aurora.store.compose.ui.setup.SetupReadyPanel
import com.aurora.store.compose.ui.setup.SetupSignInPanel
import com.aurora.store.data.event.AuthEvent
import com.aurora.store.data.model.AccountType
import com.aurora.store.data.model.AuthState
import com.aurora.store.data.model.NetworkStatus
import com.aurora.store.data.model.Permission
import com.aurora.store.data.model.PermissionType
import com.aurora.store.data.providers.AccountProvider
import com.aurora.store.util.MicroGAuth
import com.aurora.store.util.MicroGTokenTask
import com.aurora.store.util.SignInError
import com.aurora.store.viewmodel.auth.AuthViewModel
import com.aurora.store.viewmodel.commons.PermissionRationaleViewModel
import com.aurora.store.viewmodel.onboarding.OnboardingViewModel
import kotlinx.coroutines.launch

private enum class SetupStep { SIGN_IN, INTERESTS, PERMISSIONS, READY }
private enum class AuthAttempt { NONE, MICROG, ANONYMOUS }

/** Reads the actual saved session so the final step can never show a stale local label. */
private fun currentAccountLabel(context: Context): String {
    val email = AccountProvider.getLoginEmail(context)
    return when (AccountProvider.getAccountType(context)) {
        AccountType.GOOGLE if !email.isNullOrBlank() -> email
        else -> context.getString(R.string.account_anonymous)
    }
}

/** The Ready step reflects this TV, not a design-time placeholder. */
private fun currentDeviceSummary(context: Context): String = context.getString(
    R.string.setup_footer_device,
    Build.MODEL,
    BuildConfig.VERSION_NAME,
    BuildConfig.VERSION_CODE
)

/** Android ID is the stable per-device identifier available to a normal TV app on Android 11. */
private fun currentDeviceId(context: Context): String =
    runCatching {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    }.getOrNull().orEmpty().ifBlank { context.getString(R.string.status_unavailable) }

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
    permissionViewModel: PermissionRationaleViewModel = hiltViewModel(),
    onNavigateTo: (Destination) -> Unit = {}
) {
    val context = LocalContext.current
    val activity = LocalActivity.current as? ComponentActivity
    val finishOnboarding = viewModel::finishOnboarding
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val permissions by permissionViewModel.permissions.collectAsStateWithLifecycle()
    val isOnline = LocalNetworkStatus.current == NetworkStatus.AVAILABLE

    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var authAttempt by remember { mutableStateOf(AuthAttempt.NONE) }
    var accountLabel by remember { mutableStateOf(currentAccountLabel(context)) }
    var signInGeneration by remember { mutableIntStateOf(0) }

    val nativeProviderInstalled = MicroGAuth.isInstalled(context)
    val nativeSignInEnabled = MicroGAuth.isEnabled(context)
    val preferNativeMicroG = MicroGAuth.usesMicroG(context)
    val showWebSignIn = isOnline && !authLoading && (!preferNativeMicroG || !nativeSignInEnabled)
    val installPermissionGranted = permissions
        .firstOrNull { it.type == PermissionType.INSTALL_UNKNOWN_APPS }
        ?.isGranted == true

    fun requestToken(accountName: String, oldToken: String?) {
        authLoading = true
        authAttempt = AuthAttempt.MICROG
        authError = null
        MicroGTokenTask.mintAuthToken(
            context = context,
            accountName = accountName,
            oldToken = oldToken,
            activity = activity,
            onResult = { result ->
                result.onSuccess { token ->
                    accountLabel = accountName
                    authViewModel.buildGoogleAuthData(
                        email = accountName,
                        token = token,
                        tokenType = AuthHelper.Token.AUTH
                    )
                }.onFailure { error ->
                    authLoading = false
                    authError = context.getString(
                        if (SignInError.isUnregisteredOnApiConsole(error)) {
                            R.string.setup_sign_in_failed_unregistered
                        } else {
                            R.string.setup_sign_in_failed
                        }
                    )
                }
            }
        )
    }

    fun startAnonymous() {
        authLoading = true
        authAttempt = AuthAttempt.ANONYMOUS
        authError = null
        authViewModel.buildAnonymousAuthData()
    }

    val accountLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val accountName = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        if (!accountName.isNullOrBlank()) {
            requestToken(accountName = accountName, oldToken = null)
        } else {
            authLoading = false
            if (result.resultCode == Activity.RESULT_OK) {
                authAttempt = AuthAttempt.MICROG
                authError = context.getString(R.string.setup_sign_in_failed)
            }
        }
    }

    LaunchedEffect(Unit) {
        AuroraApp.events.authEvent.collect { event ->
            if (event is AuthEvent.GoogleLogin) {
                authLoading = false
                authAttempt = AuthAttempt.NONE
                if (event.success) {
                    authError = null
                    accountLabel = event.email
                    signInGeneration++
                } else {
                    authError = context.getString(R.string.setup_sign_in_failed)
                }
            }
        }
    }

    LaunchedEffect(authState) {
        when (val state = authState) {
            AuthState.Valid, AuthState.SignedIn -> {
                authLoading = false
                authAttempt = AuthAttempt.NONE
                authError = null
                accountLabel = currentAccountLabel(context)
                signInGeneration++
            }

            is AuthState.PendingAccountManager -> {
                requestToken(accountName = state.email, oldToken = state.token)
            }

            is AuthState.Failed -> {
                authLoading = false
                authError = context.getString(
                    if (authAttempt == AuthAttempt.ANONYMOUS) {
                        R.string.setup_anonymous_failed
                    } else {
                        R.string.setup_sign_in_failed
                    }
                )
            }

            else -> Unit
        }
    }

    val status = when {
        !isOnline -> stringResource(R.string.title_no_network) to true
        authError != null -> authError.orEmpty() to true
        authState is AuthState.Valid || authState is AuthState.SignedIn || signInGeneration > 0 -> {
            if (accountLabel == context.getString(R.string.account_anonymous)) {
                stringResource(R.string.setup_anonymous_ready) to false
            } else {
                stringResource(R.string.setup_sign_in_success, accountLabel) to false
            }
        }

        !nativeProviderInstalled -> stringResource(R.string.account_native_missing_status) to true
        !nativeSignInEnabled -> stringResource(R.string.account_native_disabled_status) to true
        else -> stringResource(R.string.setup_device_sign_in_hint) to false
    }

    ScreenContent(
        authState = authState,
        accountLabel = accountLabel,
        deviceSummary = currentDeviceSummary(context),
        deviceId = currentDeviceId(context),
        statusMessage = status.first,
        statusIsError = status.second,
        canSignIn = isOnline && nativeProviderInstalled && nativeSignInEnabled && !authLoading,
        canWebSignIn = showWebSignIn,
        canAnonymous = isOnline && !authLoading,
        showSettingsAction = nativeProviderInstalled && !nativeSignInEnabled,
        loading = authLoading,
        onSignIn = {
            authLoading = true
            authAttempt = AuthAttempt.MICROG
            authError = null
            runCatching { MicroGAuth.accountChooserIntent() }
                .onSuccess { intent -> accountLauncher.launch(intent) }
                .onFailure {
                    authLoading = false
                    authError = context.getString(R.string.setup_sign_in_failed)
                }
        },
        onWebSignIn = { onNavigateTo(Destination.GoogleSignIn(makeDefault = true)) },
        onAnonymous = ::startAnonymous,
        onOpenSettings = { onNavigateTo(Destination.NetworkPreference) },
        permissions = permissions,
        installPermissionGranted = installPermissionGranted,
        onPermissionRefresh = { _: PermissionType -> permissionViewModel.refreshPermissionsList() },
        signInGeneration = signInGeneration,
        onFinishOnboarding = finishOnboarding
    )
}

@Composable
private fun ScreenContent(
    authState: AuthState,
    accountLabel: String,
    deviceSummary: String,
    deviceId: String,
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
    onOpenSettings: () -> Unit,
    permissions: List<Permission> = emptyList(),
    installPermissionGranted: Boolean = true,
    onPermissionRefresh: (PermissionType) -> Unit = {},
    signInGeneration: Int = 0,
    onFinishOnboarding: () -> Unit = {}
) {
    val setupSteps = SetupStep.entries
    val pagerState = rememberPagerState { setupSteps.size }
    val coroutineScope = rememberCoroutineScope()

    // Plain remember keeps each onboarding run fresh; a previous aborted run must not leak
    // stale interests or a stale "Ready" summary into a new sign-in session.
    var interestMask by remember { mutableIntStateOf(0) }

    val selectedInterests = remember(interestMask) {
        SetupInterestLabels.indices.filter { index ->
            interestMask and (1 shl index) != 0
        }.toSet()
    }

    fun isFinalPage(): Boolean = pagerState.currentPage == setupSteps.lastIndex

    fun goToNextPage() {
        coroutineScope.launch {
            pagerState.animateScrollToPage(pagerState.currentPage + 1)
        }
    }

    LaunchedEffect(signInGeneration) {
        if (signInGeneration > 0 && pagerState.currentPage == SetupStep.SIGN_IN.ordinal) {
            goToNextPage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(
                horizontal = CorusSpace.PageMargin,
                vertical = CorusSpace.GutterXL
            ),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CorusBrandLockup()
            SetupProgressPills(currentStep = pagerState.currentPage)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = CorusSpace.GutterXL)
        ) {
            HorizontalPager(
                modifier = Modifier.fillMaxSize(),
                state = pagerState,
                verticalAlignment = Alignment.Top
            ) { page ->
                when (setupSteps[page]) {
                    SetupStep.SIGN_IN -> SetupSignInPanel(
                        statusMessage = statusMessage,
                        statusIsError = statusIsError,
                        canSignIn = canSignIn,
                        canWebSignIn = canWebSignIn,
                        canAnonymous = canAnonymous,
                        showSettingsAction = showSettingsAction,
                        loading = loading,
                        onSignIn = onSignIn,
                        onWebSignIn = onWebSignIn,
                        onAnonymous = onAnonymous,
                        onGuest = ::goToNextPage,
                        onOpenSettings = onOpenSettings
                    )

                    SetupStep.INTERESTS -> SetupInterestsPanel(
                        selected = selectedInterests,
                        onToggle = { index ->
                            interestMask = interestMask xor (1 shl index)
                        }
                    )

                    SetupStep.PERMISSIONS -> SetupPermissionsPanel(
                        permissions = permissions,
                        installPermissionGranted = installPermissionGranted,
                        onPermissionCallback = onPermissionRefresh
                    )

                    SetupStep.READY -> SetupReadyPanel(
                        accountLabel = accountLabel,
                        deviceSummary = deviceSummary,
                        deviceId = deviceId
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(
                CorusSpace.GutterMD,
                Alignment.End
            )
        ) {
            val buttonModifier = Modifier.widthIn(min = CorusSpace.PageMargin * 4f)

            CorusPillButton(
                text = stringResource(
                    if (pagerState.currentPage == 0) {
                        R.string.action_skip
                    } else {
                        R.string.action_back
                    }
                ),
                modifier = buttonModifier,
                primary = false,
                onClick = {
                    if (pagerState.currentPage == 0) {
                        onFinishOnboarding()
                    } else {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    }
                }
            )

            CorusPillButton(
                text = stringResource(
                    if (isFinalPage()) R.string.setup_open_store else R.string.action_next
                ),
                modifier = buttonModifier,
                primary = true,
                enabled = authState !is AuthState.Fetching &&
                    authState !is AuthState.Verifying &&
                    !loading &&
                    (setupSteps[pagerState.currentPage] != SetupStep.PERMISSIONS ||
                        installPermissionGranted),
                onClick = {
                    if (isFinalPage()) {
                        onFinishOnboarding()
                    } else {
                        goToNextPage()
                    }
                }
            )
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun OnboardingScreenPreview() {
    ScreenContent(
        authState = AuthState.Unavailable,
        accountLabel = stringResource(R.string.account_anonymous),
        deviceSummary = "JHSC200 · Corus Store 1.0.3 (80)",
        deviceId = "preview-device-id",
        statusMessage = stringResource(R.string.setup_device_sign_in_hint),
        statusIsError = false,
        canSignIn = true,
        canWebSignIn = true,
        canAnonymous = true,
        showSettingsAction = false,
        loading = false,
        onSignIn = {},
        onWebSignIn = {},
        onAnonymous = {},
        onOpenSettings = {}
    )
}
