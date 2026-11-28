/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.AdaptStrategy
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.layout.SupportingPaneScaffoldDefaults
import androidx.compose.material3.adaptive.layout.SupportingPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.NavigableSupportingPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberSupportingPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.aurora.Constants
import com.aurora.extensions.appInfo
import com.aurora.extensions.requiresGMS
import com.aurora.extensions.requiresObbDir
import com.aurora.extensions.share
import com.aurora.extensions.toast
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Review
import com.aurora.gplayapi.data.models.StreamBundle
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.data.models.datasafety.Report as DataSafetyReport
import com.aurora.store.ComposeActivity
import com.aurora.store.R
import com.aurora.store.compose.composable.ContainedLoadingIndicator
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.CorusTvAppGrid
import com.aurora.store.compose.composable.CorusTvCatalog
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.ScrollHint
import com.aurora.store.compose.composable.ShimmerCarouselSection
import com.aurora.store.compose.composable.StreamCarousel
import com.aurora.store.compose.composable.TrackerUpdateWarningDialog
import com.aurora.store.compose.composable.app.AnimatedAppIcon
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.navigation.Screen
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.commons.ForceRestartDialog
import com.aurora.store.compose.ui.commons.PermissionRationaleScreen
import com.aurora.store.compose.ui.details.composable.Actions
import com.aurora.store.compose.ui.details.composable.DataSafety
import com.aurora.store.compose.ui.details.composable.DetailsHeader
import com.aurora.store.compose.ui.details.composable.DetailsSectionHeader
import com.aurora.store.compose.ui.details.composable.DeveloperDetails
import com.aurora.store.compose.ui.details.composable.GitHubSourceCard
import com.aurora.store.compose.ui.details.composable.PlayAboutCard
import com.aurora.store.compose.ui.details.composable.PlayAppInfoCard
import com.aurora.store.compose.ui.details.composable.PlayDetailsHero
import com.aurora.store.compose.ui.details.composable.PlayRatingsCard
import com.aurora.store.compose.ui.details.composable.PlayReadmeCard
import com.aurora.store.compose.ui.details.composable.PlaySectionTitle
import com.aurora.store.compose.ui.details.composable.PlayWhatsNewCard
import com.aurora.store.compose.ui.details.composable.Privacy
import com.aurora.store.compose.ui.details.composable.Screenshots
import com.aurora.store.compose.ui.details.composable.CorusBodyAttribute
import com.aurora.store.compose.ui.details.composable.CorusMonoAttribute
import com.aurora.store.compose.ui.details.composable.Testing
import com.aurora.store.compose.ui.details.composable.UserReview
import com.aurora.store.compose.ui.details.menu.AppDetailsMenu
import com.aurora.store.compose.ui.details.menu.MenuItem
import com.aurora.store.compose.ui.details.navigation.ExtraScreen
import com.aurora.store.compose.ui.dev.DevProfileScreen
import com.aurora.store.compose.ui.purchase.PurchasePinDialog as CorusPurchasePinDialog
import com.aurora.store.compose.ui.sheets.AccountPickerSheet
import com.aurora.store.compose.ui.sheets.InstallErrorSheet
import com.aurora.store.data.installer.AppInstaller
import com.aurora.store.data.model.AppKey
import com.aurora.store.data.model.AppSource
import com.aurora.store.data.model.AppState
import com.aurora.store.data.model.ExodusTracker
import com.aurora.store.data.model.PermissionType
import com.aurora.store.data.model.Report
import com.aurora.store.data.model.Scores
import com.aurora.store.data.providers.PermissionProvider.Companion.isGranted
import com.aurora.store.data.providers.PermissionProvider.Companion.isPermittedToInstall
import com.aurora.store.data.room.account.Account
import com.aurora.store.util.FlavouredUtil
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCE_UPDATES_WARN_TRACKERS
import com.aurora.store.util.ShortcutManagerUtil
import com.aurora.store.viewmodel.details.AppDetailsViewModel
import com.jakewharton.processphoenix.ProcessPhoenix
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun AppDetailsScreen(
    packageName: String,
    onNavigateTo: (Destination) -> Unit,
    source: AppSource = AppSource.PLAY,
    viewModel: AppDetailsViewModel = hiltViewModel(
        key = AppKey(packageName, source).value
    ),
    forceSinglePane: Boolean = false
) {
    val context = LocalContext.current

    val app by viewModel.app.collectAsStateWithLifecycle()
    val isFDroidSource by viewModel.isFDroidSource.collectAsStateWithLifecycle()
    val isGitHubSource by viewModel.isGitHubSource.collectAsStateWithLifecycle()
    val readmeHighlights by viewModel.readmeHighlights.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val featuredReviews by viewModel.featuredReviews.collectAsStateWithLifecycle()
    val userReview by viewModel.userReview.collectAsStateWithLifecycle()
    val favorite by viewModel.favourite.collectAsStateWithLifecycle()
    val exodusReport by viewModel.exodusReport.collectAsStateWithLifecycle()
    val dataSafetyReport by viewModel.dataSafetyReport.collectAsStateWithLifecycle()
    val plexusScores by viewModel.plexusScores.collectAsStateWithLifecycle()
    val installError by viewModel.installError.collectAsStateWithLifecycle()
    val suggestionsBundle by viewModel.suggestionsBundle.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()

    LaunchedEffect(key1 = AppKey(packageName, source).value) {
        viewModel.fetchAppDetails(packageName, source)
    }

    LaunchedEffect(Unit) {
        viewModel.reviewPosted.collect { success ->
            context.toast(
                if (success) R.string.toast_rated_success else R.string.toast_rated_failed
            )
        }
    }

    app?.let { loadedApp ->
        installError?.let { err ->
            InstallErrorSheet(
                app = loadedApp,
                error = err.error,
                extra = err.extra,
                isAnonymous = viewModel.authProvider.isAnonymous,
                onBuy = { openPlayStore(context, loadedApp.packageName) },
                onDismiss = viewModel::dismissInstallError
            )
        }
    }

    AnimatedContent(
        targetState = state,
        contentKey = { stateKey(it, app) },
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "AppDetailsState"
    ) { currentState ->
        when {
            currentState is AppState.Error ->
                ScreenContentError(
                    message = currentState.message,
                    onRetry = { viewModel.fetchAppDetails(packageName, source) }
                )

            currentState is AppState.Loading || app == null ->
                ScreenContentLoading()

            else -> {
                val loadedApp = app!!
                ScreenContentApp(
                    app = loadedApp,
                    isFDroidSource = isFDroidSource,
                    isGitHubSource = isGitHubSource,
                    readmeHighlights = readmeHighlights,
                    featuredReviews = featuredReviews,
                    userReview = userReview,
                    suggestionsBundle = suggestionsBundle,
                    isFavorite = favorite,
                    isAnonymous = viewModel.authProvider.isAnonymous,
                    state = currentState,
                    plexusScores = plexusScores,
                    dataSafetyReport = dataSafetyReport,
                    exodusReport = exodusReport,
                    onNavigateTo = onNavigateTo,
                    onLoadMoreCluster = { cluster -> viewModel.loadMoreCluster(cluster) },
                    accounts = accounts,
                    onDownload = { requestedApp -> viewModel.enqueueDownload(requestedApp) },
                    onDownloadWith = { requestedApp, accountId ->
                        viewModel.enqueueDownloadWith(requestedApp, accountId)
                    },
                    onFavorite = { viewModel.toggleFavourite(loadedApp) },
                    onCancelDownload = { viewModel.cancelDownload(loadedApp) },
                    onUninstall = { AppInstaller.uninstall(context, packageName) },
                    onOpen = {
                        try {
                            context.startActivity(
                                PackageUtil.getLaunchIntent(context, packageName)
                            )
                        } catch (_: ActivityNotFoundException) {
                            context.toast(R.string.unable_to_open)
                        }
                    },
                    onTestingSubscriptionChange = { subscribe ->
                        viewModel.updateTestingProgramStatus(packageName, subscribe)
                    },
                    onSubmitReview = { rating, title, comment ->
                        viewModel.postAppReview(
                            loadedApp.packageName,
                            Review(title = title, comment = comment, rating = rating),
                            loadedApp.testingProgram?.isSubscribed ?: false
                        )
                    },
                    onDeleteReview = { viewModel.deleteAppReview(loadedApp) },
                    forceSinglePane = forceSinglePane,
                    onCheckNewTrackers = { pkg, installedVc ->
                        viewModel.getNewTrackers(pkg, installedVc)
                    },
                    onForceRestart = {
                        val intent = Intent(context, ComposeActivity::class.java)
                            .putExtra("packageName", packageName)
                        ProcessPhoenix.triggerRebirth(context, intent)
                    }
                )
            }
        }
    }
}

/**
 * Opens the given app's Play Store listing, preferring the Play Store app when available and
 * falling back to whichever activity can handle the web listing (e.g. a browser).
 */
private fun openPlayStore(context: Context, packageName: String) {
    val uri = "${Constants.SHARE_URL}$packageName".toUri()
    val intent = Intent(Intent.ACTION_VIEW).apply { data = uri }

    if (intent.resolveActivity(context.packageManager) != null) {
        context.startActivity(intent.apply { setPackage(Constants.PACKAGE_NAME_PLAY_STORE) })
    } else {
        context.startActivity(intent)
    }
}

private fun stateKey(state: AppState, app: App?): String = when {
    state is AppState.Error -> "error"
    state is AppState.Loading || app == null -> "loading"
    else -> "content"
}

/**
 * Composable to show progress while fetching app details
 */
@Composable
private fun ScreenContentLoading() {
    Column(modifier = Modifier.fillMaxSize()) {
        DetailsHeader(
            title = stringResource(R.string.title_app_details),
            showBack = false,
            showAction = false
        )
        ContainedLoadingIndicator(modifier = Modifier.fillMaxSize())
    }
}

/**
 * Composable to display errors related to fetching app details
 */
@Composable
private fun ScreenContentError(message: String? = null, onRetry: (() -> Unit)? = null) {
    Column(modifier = Modifier.fillMaxSize()) {
        DetailsHeader(
            title = stringResource(R.string.title_app_details),
            showBack = false,
            showAction = false
        )
        Placeholder(
            modifier = Modifier.fillMaxSize(),
            painter = painterResource(R.drawable.ic_refresh),
            message = message ?: stringResource(R.string.toast_app_unavailable),
            actionLabel = onRetry?.let { stringResource(R.string.action_retry) },
            onAction = onRetry
        )
    }
}

/**
 * Composable to display app details and suggestions
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScreenContentApp(
    app: App,
    isFDroidSource: Boolean = false,
    isGitHubSource: Boolean = false,
    readmeHighlights: List<String> = emptyList(),
    featuredReviews: List<Review> = emptyList(),
    userReview: Review? = null,
    suggestionsBundle: StreamBundle? = StreamBundle.EMPTY,
    isFavorite: Boolean = false,
    isAnonymous: Boolean = true,
    state: AppState = AppState.Unavailable,
    plexusScores: Scores? = null,
    dataSafetyReport: DataSafetyReport? = null,
    exodusReport: Report? = null,
    onNavigateTo: (Destination) -> Unit = {},
    onLoadMoreCluster: (cluster: StreamCluster) -> Unit = {},
    accounts: List<Account> = emptyList(),
    onDownload: (requestedApp: App) -> Unit = {},
    onDownloadWith: (requestedApp: App, accountId: String) -> Unit = { _, _ -> },
    onFavorite: () -> Unit = {},
    onCancelDownload: () -> Unit = {},
    onUninstall: () -> Unit = {},
    onOpen: () -> Unit = {},
    onTestingSubscriptionChange: (subscribe: Boolean) -> Unit = {},
    onSubmitReview: (rating: Int, title: String, comment: String) -> Unit = { _, _, _ -> },
    onDeleteReview: () -> Unit = {},
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2(),
    forceSinglePane: Boolean = false,
    onCheckNewTrackers: suspend (
        packageName: String,
        installedVersionCode: Long
    ) -> List<ExodusTracker> =
        { _, _ -> emptyList() },
    onForceRestart: () -> Unit = {}
) {
    val context = LocalContext.current
    val isDirectSource = isFDroidSource || isGitHubSource
    val sourceLabel = when {
        isFDroidSource -> stringResource(R.string.corus_source_fdroid)
        isGitHubSource -> stringResource(R.string.corus_source_github)
        else -> ""
    }
    val appSource = when {
        isGitHubSource -> AppSource.GITHUB
        isFDroidSource -> AppSource.FDROID
        else -> AppSource.PLAY
    }

    // Anonymous accounts can't purchase, so a paid app can neither be installed nor manually
    // downloaded (any version) by them. Free apps are always acquirable.
    val canAcquire = app.isFree || !isAnonymous

    // Android TV uses one full-width details column. Recommendations are rendered at the
    // bottom of that column instead of a cramped side-by-side supporting pane.
    val scaffoldDirective = calculatePaneScaffoldDirective(windowAdaptiveInfo)
        .copy(maxHorizontalPartitions = 1)

    val scaffoldNavigator = rememberSupportingPaneScaffoldNavigator<NavKey>(
        scaffoldDirective = scaffoldDirective,
        adaptStrategies = SupportingPaneScaffoldDefaults.adaptStrategies(
            supportingPaneAdaptStrategy = AdaptStrategy.Hide
        )
    )
    val coroutineScope = rememberCoroutineScope()
    val shouldShowMenuOnMainPane = scaffoldNavigator
        .scaffoldValue[SupportingPaneScaffoldRole.Supporting] == PaneAdaptedValue.Hidden
    var showRestartDialog by remember { mutableStateOf(false) }
    var showAccountPicker by remember { mutableStateOf(false) }
    val warnTrackers = remember {
        Preferences.getBoolean(context, PREFERENCE_UPDATES_WARN_TRACKERS, false)
    }
    var trackerWarning by remember { mutableStateOf<List<ExodusTracker>?>(null) }
    var isChecking by remember { mutableStateOf(false) }
    var checkJob by remember { mutableStateOf<Job?>(null) }
    var showPurchasePin by remember { mutableStateOf(false) }

    // Keep the "checking" actions until the app leaves Updatable (i.e. the download it started has
    // taken over the state), so the button doesn't flash back to "Update" between the two.
    LaunchedEffect(state) {
        if (state !is AppState.Updatable) isChecking = false
    }

    if (showRestartDialog) {
        ForceRestartDialog(onConfirm = onForceRestart)
    }

    fun onNavigateBack() {
        coroutineScope.launch {
            scaffoldNavigator.navigateBack()
        }
    }

    fun showExtraPane(screen: NavKey) {
        coroutineScope.launch {
            scaffoldNavigator.navigateTo(SupportingPaneScaffoldRole.Extra, screen)
        }
    }

    fun startInstall(
        requestedApp: App = app,
        ignoreMicroG: Boolean = false,
        accountId: String? = null
    ) {
        if (isPermittedToInstall(context, app)) {
            val shouldPromptMicroGInstall = app.requiresGMS() &&
                FlavouredUtil.promptMicroGInstall(context)

            if (shouldPromptMicroGInstall && !ignoreMicroG) {
                isChecking = false
                showExtraPane(ExtraScreen.MicroG)
            } else {
                if (accountId != null) {
                    onDownloadWith(requestedApp, accountId)
                } else {
                    onDownload(requestedApp)
                }
                onNavigateBack()
            }
        } else {
            isChecking = false
            val requiredPermissions = setOfNotNull(
                PermissionType.INSTALL_UNKNOWN_APPS,
                if (app.fileList.requiresObbDir()) PermissionType.STORAGE_MANAGER else null,
                if (app.fileList.requiresObbDir()) PermissionType.EXTERNAL_STORAGE else null
            )
            showExtraPane(Screen.PermissionRationale(requiredPermissions = requiredPermissions))
        }
    }

    /**
     * Play-style install: one tap starts the download immediately. Permission,
     * tracker and microG gates live inside [startInstall], so no extra
     * size/permissions confirmation is needed here.
     */
    fun onInstall(
        requestedApp: App = app,
        ignoreMicroG: Boolean = false,
        accountId: String? = null
    ) = startInstall(requestedApp, ignoreMicroG, accountId)

    fun onCancelCheck() {
        checkJob?.cancel()
        checkJob = null
        isChecking = false
    }

    fun onUpdateClicked() {
        if (!warnTrackers) {
            onInstall()
            return
        }
        isChecking = true
        checkJob = coroutineScope.launch {
            val installedVc =
                PackageUtil.getInstalledVersionCode(context, app.packageName)
            val trackers = onCheckNewTrackers(app.packageName, installedVc)
            if (trackers.isEmpty()) {
                onInstall()
            } else {
                trackerWarning = trackers
            }
        }
    }

    trackerWarning?.let { trackers ->
        TrackerUpdateWarningDialog(
            trackers = trackers,
            onConfirm = {
                trackerWarning = null
                onInstall()
            },
            onDismiss = {
                trackerWarning = null
                isChecking = false
            }
        )
    }

    if (showPurchasePin) {
        CorusPurchasePinDialog(
            app = app,
            onDismiss = { showPurchasePin = false },
            onConfirm = {
                showPurchasePin = false
                startInstall(app)
            }
        )
    }

    if (showAccountPicker) {
        AccountPickerSheet(
            accounts = accounts,
            onSelect = { account ->
                showAccountPicker = false
                onInstall(accountId = account.id)
            },
            onDismiss = { showAccountPicker = false }
        )
    }

    @Composable
    fun SetupMenu() {
        AppDetailsMenu(
            isFavorite = isFavorite,
            state = state,
            canManualDownload = canAcquire && !isDirectSource,
            canUseOtherAccount = accounts.size > 1 && !isDirectSource
        ) { menuItem ->
            when (menuItem) {
                MenuItem.FAVORITE -> onFavorite()

                MenuItem.MANUAL_DOWNLOAD -> {
                    showExtraPane(ExtraScreen.ManualDownload)
                }

                MenuItem.INSTALL_OTHER_ACCOUNT -> {
                    showAccountPicker = true
                }

                MenuItem.SHARE -> context.share(app.displayName, app.packageName)

                MenuItem.APP_INFO -> context.appInfo(app.packageName)

                MenuItem.ADD_TO_HOME -> {
                    ShortcutManagerUtil.requestPinShortcut(context, app.packageName)
                }

                MenuItem.PLAY_STORE -> openPlayStore(context, app.packageName)
            }
        }
    }

    @Composable
    fun SetupActions() {
        if (isChecking) {
            Actions(
                primaryActionDisplayName = stringResource(R.string.action_open),
                secondaryActionDisplayName = stringResource(R.string.action_cancel),
                isPrimaryActionEnabled = false,
                onSecondaryAction = ::onCancelCheck
            )
            return
        }
        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "Actions"
        ) { currentState ->
            when (currentState) {
                is AppState.Queued,
                is AppState.Purchasing,
                is AppState.Downloading -> {
                    Actions(
                        primaryActionDisplayName = stringResource(R.string.action_open),
                        secondaryActionDisplayName = stringResource(R.string.action_cancel),
                        isPrimaryActionEnabled = false,
                        onSecondaryAction = onCancelDownload
                    )
                }

                is AppState.Verifying,
                is AppState.Installing -> {
                    Actions(
                        primaryActionDisplayName = stringResource(R.string.action_open),
                        secondaryActionDisplayName = stringResource(R.string.action_cancel),
                        isPrimaryActionEnabled = false,
                        isSecondaryActionEnabled = false
                    )
                }

                is AppState.Updatable -> {
                    Actions(
                        primaryActionDisplayName = stringResource(R.string.action_update),
                        secondaryActionDisplayName = stringResource(R.string.action_uninstall),
                        onPrimaryAction = ::onUpdateClicked,
                        onSecondaryAction = onUninstall
                    )
                }

                is AppState.Installed -> {
                    val canOpen = remember(app.packageName) {
                        PackageUtil.getLaunchIntent(context, app.packageName) != null
                    }
                    Actions(
                        primaryActionDisplayName = stringResource(R.string.action_open),
                        secondaryActionDisplayName = stringResource(R.string.action_uninstall),
                        onPrimaryAction = onOpen,
                        onSecondaryAction = onUninstall,
                        isPrimaryActionEnabled = canOpen
                    )
                }

                else -> {
                    val primaryActionName = if (currentState is AppState.Archived) {
                        stringResource(R.string.action_unarchive)
                    } else {
                        if (app.isFree) stringResource(R.string.action_install) else app.price
                    }

                    Actions(
                        primaryActionDisplayName = primaryActionName,
                        secondaryActionDisplayName = stringResource(
                            R.string.details_add_to_watchlist
                        ),
                        isPrimaryActionEnabled = canAcquire,
                        isSecondaryActionEnabled = true,
                        onPrimaryAction = {
                            if (!app.isFree && currentState !is AppState.Archived) {
                                showPurchasePin = true
                            } else {
                                onInstall()
                            }
                        },
                        onSecondaryAction = onFavorite
                    )
                }
            }
        }
    }

    @Composable
    fun MainPane() {
        val headerFocusRequester = remember { FocusRequester() }
        LaunchedEffect(headerFocusRequester) {
            runCatching { headerFocusRequester.requestFocus() }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            DetailsHeader(
                title = stringResource(R.string.title_app_details),
                backFocusRequester = headerFocusRequester,
                onBack = ::onNavigateBack,
                onAction = { context.share(app.displayName, app.packageName) }
            )

            val listState = rememberLazyListState()
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(
                        bottom = CorusSpace.PageMargin +
                            CorusSpace.GutterXL +
                            CorusSpace.NavbarClearance
                    ),
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.Section)
                ) {
                    item {
                        PlayDetailsHero(
                            app = app,
                            isFDroidSource = isDirectSource,
                            sourceLabel = sourceLabel,
                            state = state,
                            modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
                            onDeveloperClick = if (isDirectSource) {
                                null
                            } else {
                                { showExtraPane(Screen.DevProfile(app.developerName)) }
                            }
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                            ) {
                                SetupActions()
                                Row(
                                    modifier = Modifier.align(Alignment.End),
                                    horizontalArrangement = Arrangement.spacedBy(
                                        CorusSpace.GutterSM
                                    )
                                ) {
                                    SetupMenu()
                                }
                            }
                        }
                    }

                    if (app.screenshots.isNotEmpty()) {
                        item {
                            PlaySectionTitle(
                                title = stringResource(R.string.corus_screenshots),
                                actionLabel = stringResource(R.string.corus_open_details),
                                onAction = { showExtraPane(ExtraScreen.Screenshot(0)) }
                            )
                        }

                        item {
                            Screenshots(
                                screenshots = app.screenshots,
                                onNavigateToScreenshot = {
                                    showExtraPane(ExtraScreen.Screenshot(it))
                                }
                            )
                        }
                    }

                    if (isGitHubSource && readmeHighlights.isNotEmpty()) {
                        item {
                            PlayReadmeCard(highlights = readmeHighlights)
                        }
                    }

                    if (isGitHubSource) {
                        item {
                            GitHubSourceCard(app = app)
                        }
                    }

                    if (app.changes.isNotBlank()) {
                        item {
                            PlayWhatsNewCard(
                                changes = app.changes,
                                versionName = app.versionName
                            )
                        }
                    }

                    item {
                        PlayAboutCard(
                            description = app.shortDescription.ifBlank { app.description },
                            onReadMore = { showExtraPane(ExtraScreen.More) }
                        )
                    }

                    if (
                        !isDirectSource &&
                        (
                            app.rating.oneStar + app.rating.twoStar + app.rating.threeStar +
                                app.rating.fourStar + app.rating.fiveStar > 0 ||
                                featuredReviews.isNotEmpty()
                            )
                    ) {
                        item {
                            PlayRatingsCard(
                                rating = app.rating,
                                featuredReviews = featuredReviews,
                                onViewAll = { showExtraPane(ExtraScreen.Review) }
                            )
                        }
                    }

                    if (!isDirectSource && !isAnonymous && app.isInstalled) {
                        item {
                            // Reviews can only be submitted by personal accounts for installed apps.
                            UserReview(
                                review = userReview,
                                onSubmit = onSubmitReview,
                                onDelete = onDeleteReview
                            )
                        }
                    }

                    if (!isDirectSource &&
                        !isAnonymous &&
                        app.testingProgram?.isAvailable == true
                    ) {
                        item {
                            Testing(
                                isSubscribed = app.testingProgram!!.isSubscribed,
                                onTestingSubscriptionChange = onTestingSubscriptionChange
                            )
                        }
                    }

                    item {
                        PlayAppInfoCard(
                            app = app,
                            isFDroidSource = isDirectSource,
                            sourceLabel = sourceLabel,
                            onPermissions = if (app.permissions.isNotEmpty()) {
                                { showExtraPane(ExtraScreen.Permission) }
                            } else {
                                null
                            },
                            permissionSubtitle = stringResource(
                                R.string.permissions_requested,
                                app.permissions.size
                            )
                        )
                    }

                    if (!isDirectSource && dataSafetyReport != null) {
                        item {
                            DataSafety(
                                report = dataSafetyReport,
                                privacyPolicyUrl = app.privacyPolicyUrl
                            )
                        }
                    }

                    if (!isDirectSource) {
                        item {
                            Privacy(
                                report = exodusReport,
                                onNavigateToDetailsExodus = if (exodusReport != null &&
                                    exodusReport.id != -1
                                ) {
                                    { showExtraPane(ExtraScreen.Exodus) }
                                } else {
                                    null
                                }
                            )
                        }
                    }

                    if (app.developerAddress.isNotBlank() ||
                        app.developerWebsite.isNotBlank() ||
                        app.developerEmail.isNotBlank()
                    ) {
                        item {
                            DeveloperDetails(
                                address = app.developerAddress,
                                website = app.developerWebsite,
                                email = app.developerEmail
                            )
                        }
                    }

                    if (shouldShowMenuOnMainPane && !isDirectSource) {
                        suggestionClusterItems(
                            suggestionsBundle = suggestionsBundle,
                            onAppClick = { onNavigateTo(Destination.AppDetails(it.packageName)) },
                            onClusterScrolled = onLoadMoreCluster
                        )
                    }
                }
                ScrollHint(
                    listState = listState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = CorusSpace.GutterMD)
                )
            }
        }
    }

    @Composable
    fun SupportingPane() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            if (isDirectSource) {
                DetailsHeader(
                    title = sourceLabel,
                    showBack = false,
                    actions = if (!shouldShowMenuOnMainPane) {
                        { SetupMenu() }
                    } else {
                        null
                    }
                )
                Text(
                    text = stringResource(
                        if (isFDroidSource) {
                            R.string.pref_fdroid_summary
                        } else {
                            R.string.pref_github_summary
                        }
                    ),
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = CorusSpace.PageMargin)
                )
            } else {
                DetailsHeader(
                    title = stringResource(R.string.corus_recommended),
                    showBack = false,
                    actions = if (!shouldShowMenuOnMainPane) {
                        { SetupMenu() }
                    } else {
                        null
                    }
                )
                val hasContent = suggestionsBundle == null ||
                    suggestionsBundle.streamClusters.isNotEmpty()
                if (hasContent) {
                    StreamCarousel(
                        modifier = Modifier.fillMaxSize(),
                        streamBundle = suggestionsBundle,
                        onAppClick = { onNavigateTo(Destination.AppDetails(it.packageName)) },
                        onClusterScrolled = onLoadMoreCluster
                    )
                }
            }
        }
    }

    @Composable
    fun ExtraPane(screen: NavKey) = when (screen) {
        is ExtraScreen.Review -> ReviewScreen(
            packageName = app.packageName
        )

        is ExtraScreen.Exodus -> ExodusScreen(
            packageName = app.packageName
        )

        is ExtraScreen.More -> MoreScreen(
            packageName = app.packageName,
            source = appSource,
            onNavigateTo = onNavigateTo
        )

        is ExtraScreen.Permission -> PermissionScreen(
            packageName = app.packageName
        )

        is ExtraScreen.Screenshot -> ScreenshotScreen(
            packageName = app.packageName,
            source = appSource,
            index = screen.index
        )

        is ExtraScreen.ManualDownload -> ManualDownloadScreen(
            packageName = app.packageName,
            onRequestInstall = { requestedApp -> onInstall(requestedApp) }
        )

        is ExtraScreen.MicroG -> MicroGScreen(
            packageName = app.packageName,
            onProceed = { onInstall(ignoreMicroG = true) }
        )

        is Screen.DevProfile -> DevProfileScreen(
            publisherId = app.developerName,
            onNavigateTo = onNavigateTo
        )

        is Screen.PermissionRationale -> PermissionRationaleScreen(
            requiredPermissions = screen.requiredPermissions,
            onPermissionCallback = { type ->
                val isStoragePermission = type == PermissionType.EXTERNAL_STORAGE ||
                    type == PermissionType.STORAGE_MANAGER
                if (isStoragePermission && isGranted(context, type)) {
                    showRestartDialog = true
                } else {
                    onInstall()
                }
            }
        )

        else -> {}
    }

    NavigableSupportingPaneScaffold(
        navigator = scaffoldNavigator,
        mainPane = { AnimatedPane { MainPane() } },
        supportingPane = { AnimatedPane { SupportingPane() } },
        extraPane = {
            scaffoldNavigator.currentDestination?.contentKey?.let { screen ->
                AnimatedPane { ExtraPane(screen) }
            }
        }
    )
}

/**
 * Flattens all suggestions into one compact TV grid under a single recommendation header.
 */
private fun LazyListScope.suggestionClusterItems(
    suggestionsBundle: StreamBundle?,
    onAppClick: (App) -> Unit,
    onClusterScrolled: (StreamCluster) -> Unit
) {
    item(key = "recommended-header") {
        DetailsSectionHeader(title = stringResource(R.string.corus_recommended))
    }

    if (suggestionsBundle == null) {
        item(key = "suggestions-shimmer") { ShimmerCarouselSection() }
        return
    }

    val apps = suggestionsBundle.streamClusters.values
        .flatMap { cluster -> cluster.clusterAppList }
        .distinctBy { app -> app.packageName }
        .take(8)

    if (apps.isEmpty()) {
        val nextCluster = suggestionsBundle.streamClusters.values.firstOrNull { it.hasNext() }
        if (nextCluster != null) {
            item(key = "recommended-loading-${nextCluster.id}") {
                LaunchedEffect(nextCluster.clusterNextPageUrl) {
                    onClusterScrolled(nextCluster)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ContainedLoadingIndicator(modifier = Modifier.fillMaxSize())
                }
            }
        } else {
            item(key = "recommended-empty") {
                Text(
                    text = stringResource(R.string.corus_no_tv_apps),
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = CorusSpace.PageMargin)
                )
            }
        }
        return
    }

    item(key = "recommended-grid") {
        CorusTvAppGrid(
            apps = apps,
            onAppClick = onAppClick
        )
    }
}

/** Corus about copy alongside the elevated TV compatibility card. */
@Composable
private fun AboutAndCompatibility(
    app: App,
    needsGms: Boolean,
    plexusScores: Scores?,
    isFDroidSource: Boolean = false
) {
    val playMode = if (isFDroidSource) {
        stringResource(R.string.corus_tv_optimized)
    } else if (CorusTvCatalog.hasGamepadSupport(app)) {
        stringResource(R.string.corus_gamepad_supported)
    } else {
        stringResource(R.string.corus_tv_optimized)
    }
    val compatibilityLabel = if (isFDroidSource) {
        stringResource(R.string.corus_source_fdroid)
    } else {
        stringResource(
            if (needsGms) {
                R.string.details_compatibility_gms_required_title
            } else {
                R.string.details_compatibility_gms_not_required_title
            }
        )
    }
    val tvEligibility = CorusTvCatalog.eligibility(app)
    val tvSupportLabel = if (isFDroidSource) {
        stringResource(R.string.corus_tv_optimized)
    } else {
        stringResource(
            when {
                tvEligibility.reason ==
                    com.aurora.store.data.tv.CorusTvEligibility.LIKELY_TV_CATEGORY ->
                    R.string.corus_tv_signals_likely
                tvEligibility.supported -> R.string.corus_tv_signals_found
                else -> R.string.corus_tv_signals_missing
            }
        )
    }
    val subtitle = listOf(
        tvSupportLabel,
        compatibilityLabel
    ).joinToString(" • ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
        ) {
            Text(
                text = stringResource(R.string.details_about_app),
                style = CorusType.HeadlineMd,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = app.shortDescription.ifBlank { app.description },
                style = CorusType.BodyLg,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(CorusRadius.LG)
                )
                .padding(CorusSpace.GutterLG),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)) {
                Text(
                    text = stringResource(R.string.details_tv_compatibility),
                    style = CorusType.TitleLg,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                if (isFDroidSource) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                    ) {
                        CorusMonoAttribute(
                            label = stringResource(R.string.corus_version_label),
                            value = app.versionName.ifBlank {
                                stringResource(R.string.status_unavailable)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CorusMonoAttribute(
                            label = stringResource(R.string.corus_source_fdroid),
                            value = stringResource(R.string.corus_tv_optimized),
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                    ) {
                        CorusMonoAttribute(
                            label = stringResource(R.string.corus_version_label),
                            value = app.versionName.ifBlank {
                                stringResource(R.string.status_unavailable)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CorusMonoAttribute(
                            label = stringResource(R.string.details_resolution),
                            value = stringResource(R.string.details_resolution_value),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                    ) {
                        CorusBodyAttribute(
                            label = stringResource(R.string.details_requires_os),
                            value = stringResource(R.string.details_requires_os_value),
                            modifier = Modifier.weight(1f)
                        )
                        CorusBodyAttribute(
                            label = stringResource(R.string.details_play_modes),
                            value = playMode,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (needsGms) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                    ) {
                        CorusBodyAttribute(
                            label = stringResource(R.string.details_compatibility_no_gms),
                            value = stringResource(
                                plexusScores?.aosp?.status
                                    ?: R.string.details_compatibility_status_unknown
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        CorusBodyAttribute(
                            label = stringResource(R.string.details_compatibility_microg),
                            value = stringResource(
                                plexusScores?.microG?.status
                                    ?: R.string.details_compatibility_status_unknown
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/** Local-only purchase PIN gate. No payment backend is contacted. */
@Composable
private fun PurchasePinDialog(app: App, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    val clearLabel = stringResource(R.string.action_clear)

    Dialog(onDismissRequest = onDismiss) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(CorusRadius.LG)
                )
                .padding(CorusSpace.GutterXL),
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterXL)
        ) {
            Column(
                modifier = Modifier.weight(6f),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_lock),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.requiredSize(22.dp)
                    )
                    Text(
                        text = stringResource(R.string.purchase_confirm_title),
                        style = CorusType.LabelLg,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedAppIcon(
                        modifier = Modifier.requiredSize(80.dp),
                        iconUrl = app.iconArtwork.url
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)) {
                        Text(
                            text = app.displayName,
                            style = CorusType.HeadlineMd,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = listOfNotNull(
                                app.developerName.takeIf { it.isNotBlank() },
                                stringResource(R.string.details_paid)
                            ).joinToString(" • "),
                            style = CorusType.BodyMd,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(CorusRadius.MD)
                        )
                        .padding(CorusSpace.GutterMD),
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
                ) {
                    PurchaseSummaryRow(
                        label = stringResource(R.string.purchase_account),
                        value = stringResource(R.string.account_google),
                        valueStyle = CorusType.LabelLg
                    )
                    PurchaseSummaryRow(
                        label = stringResource(R.string.purchase_payment),
                        value = stringResource(R.string.corus_tv_optimized),
                        valueStyle = CorusType.MonoMd
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = CorusSpace.GutterSM),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.purchase_total),
                            style = CorusType.TitleMd,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = app.price.ifBlank { stringResource(R.string.details_free) },
                            style = CorusType.HeadlineMd,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)) {
                    Text(
                        text = stringResource(
                            if (showError) {
                                R.string.purchase_pin_invalid
                            } else {
                                R.string.purchase_enter_pin
                            }
                        ),
                        style = CorusType.BodyMd,
                        color = if (showError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                    ) {
                        repeat(4) { index ->
                            Box(
                                modifier = Modifier
                                    .requiredSize(48.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(CorusRadius.MD)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (index < pin.length) "•" else "-",
                                    style = CorusType.TitleLg,
                                    color = if (index < pin.length) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(6f),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
                ) {
                    listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf(clearLabel, "0", "<")
                    ).forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
                        ) {
                            rowKeys.forEach { key ->
                                PinKey(
                                    label = key,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        showError = false
                                        pin = when (key) {
                                            clearLabel -> ""
                                            "<" -> pin.dropLast(1)
                                            else -> if (pin.length < 4) pin + key else pin
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        CorusSpace.GutterMD,
                        Alignment.End
                    )
                ) {
                    CorusPillButton(
                        text = stringResource(R.string.action_cancel),
                        primary = false,
                        onClick = onDismiss
                    )
                    CorusPillButton(
                        text = stringResource(R.string.purchase_pay, app.price),
                        onClick = {
                            if (pin.length == 4) onConfirm() else showError = true
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PurchaseSummaryRow(label: String, value: String, valueStyle: TextStyle) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = CorusType.BodyMd,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = valueStyle,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PinKey(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(CorusRadius.MD)
    val container = if (label == stringResource(R.string.action_clear) || label == "<") {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Box(
        modifier = modifier
            .height(56.dp)
            .corusFocusSurface(
                focused = focused,
                shape = shape,
                containerColor = container
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = CorusType.TitleLg,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@PreviewScreenSizes
@Composable
private fun AppDetailsScreenPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    ScreenContentApp(
        app = app,
        isAnonymous = false,
        suggestionsBundle = StreamBundle(
            id = 1,
            streamClusters = mapOf(
                1 to StreamCluster(
                    id = 1,
                    clusterTitle = "Similar apps",
                    clusterAppList = List(8) { app.copy(id = it) }
                ),
                2 to StreamCluster(
                    id = 2,
                    clusterTitle = "More by ${app.developerName}",
                    clusterAppList = List(5) { app.copy(id = 100 + it) }
                )
            )
        )
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun AppDetailsScreenPreviewLoading() {
    ScreenContentLoading()
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun AppDetailsScreenPreviewError() {
    ScreenContentError()
}
