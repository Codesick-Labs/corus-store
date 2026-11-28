/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.main

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.extensions.requiresObbDir
import com.aurora.store.MainViewModel
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusMainTopBar
import com.aurora.store.compose.composable.TrackerUpdateWarningDialog
import com.aurora.store.compose.composition.LocalNetworkStatus
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.ui.apps.AppsGamesScreen
import com.aurora.store.compose.ui.apps.HomeDiscoverContent
import com.aurora.store.compose.ui.commons.MoreSheet
import com.aurora.store.compose.ui.commons.NetworkScreen
import com.aurora.store.compose.ui.sheets.AppUpdateSheet
import com.aurora.store.compose.ui.updates.UpdatesScreen
import com.aurora.store.data.model.AppKey
import com.aurora.store.data.model.ExodusTracker
import com.aurora.store.data.model.NetworkStatus
import com.aurora.store.data.model.PermissionType
import com.aurora.store.data.model.appSource
import com.aurora.store.data.model.key
import com.aurora.store.data.providers.PermissionProvider.Companion.isGranted
import com.aurora.store.data.room.update.Update
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCE_UPDATES_WARN_TRACKERS
import com.aurora.store.viewmodel.all.UpdatesViewModel
import com.aurora.store.viewmodel.category.CategoryViewModel
import com.aurora.store.viewmodel.commons.MoreViewModel
import com.aurora.store.viewmodel.home.HomeFavouritesViewModel
import com.aurora.store.viewmodel.homestream.StreamViewModel
import com.aurora.store.viewmodel.notifications.NotificationsViewModel
import com.aurora.store.viewmodel.topchart.TopChartViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private enum class MainTab(@StringRes val labelRes: Int) {
    HOME(R.string.title_home),
    APPS(R.string.title_apps),
    GAMES(R.string.title_games),
    UPDATES(R.string.title_updates)
}

/**
 * The stored default-tab preference predates the Home page: 0=Apps, 1=Games, 2=Updates.
 * Keep that meaning and map it onto the new Corus-ordered pager.
 */
private fun initialPageForPreference(tab: Int): Int = when (tab) {
    0 -> 1
    1 -> 2
    2 -> 3
    else -> 0
}

@Composable
fun MainScreen(
    initialTab: Int = -1,
    mainViewModel: MainViewModel = hiltViewModel(),
    updatesViewModel: UpdatesViewModel = hiltViewModel(),
    moreViewModel: MoreViewModel = hiltViewModel(),
    notificationsViewModel: NotificationsViewModel = hiltViewModel(),
    homeStreamViewModel: StreamViewModel = hiltViewModel(key = "stream_home"),
    homeCategoryViewModel: CategoryViewModel = hiltViewModel(key = "category_home"),
    homeAppChartViewModel: TopChartViewModel = hiltViewModel(key = "topChart_home_apps"),
    homeGameChartViewModel: TopChartViewModel = hiltViewModel(key = "topChart_home_games"),
    homeFavouritesViewModel: HomeFavouritesViewModel = hiltViewModel(key = "favourites_home"),
    onNavigateTo: (Destination) -> Unit = {}
) {
    val context = LocalContext.current
    val networkStatus = LocalNetworkStatus.current
    val updates by mainViewModel.updateHelper.updates.collectAsStateWithLifecycle(
        initialValue = null
    )
    val updateCount = updates?.size ?: 0
    val notificationCount by notificationsViewModel.unreadCount.collectAsStateWithLifecycle(
        initialValue = 0
    )
    val downloads by updatesViewModel.downloadsList.collectAsStateWithLifecycle()
    val accountPresentation by moreViewModel.accountPresentation.collectAsStateWithLifecycle()
    val favouriteApps by homeFavouritesViewModel.favourites.collectAsStateWithLifecycle()
    val accountLabel = if (accountPresentation.isAnonymous) {
        stringResource(R.string.account_anonymous)
    } else {
        accountPresentation.displayName?.takeIf { it.isNotBlank() }
            ?: accountPresentation.email.ifBlank { stringResource(R.string.account_google) }
    }

    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = initialPageForPreference(initialTab).coerceIn(
            0,
            MainTab.entries.size - 1
        )
    ) {
        MainTab.entries.size
    }

    var showMoreSheet by remember { mutableStateOf(false) }
    var appUpdateTarget by remember { mutableStateOf<Update?>(null) }
    var trackerWarning by remember {
        mutableStateOf<Pair<Update, List<ExodusTracker>>?>(null)
    }
    val checkingJobs = remember { mutableStateMapOf<String, Job>() }

    // Once the download a check kicked off actually appears, drop the "checking" marker so the
    // item's in-progress state is driven purely by the download (no flash back to "Update").
    LaunchedEffect(downloads) {
        checkingJobs.keys.toList().forEach { pkg ->
            if (downloads.any { it.key == pkg && !it.isFinished }) {
                checkingJobs.remove(pkg)
            }
        }
    }

    fun handleNavigation(destination: Destination) {
        when (destination) {
            is Destination.AppUpdate -> appUpdateTarget = destination.update
            else -> onNavigateTo(destination)
        }
    }

    if (networkStatus == NetworkStatus.UNAVAILABLE) {
        NetworkScreen()
        return
    }

    if (showMoreSheet) {
        MoreSheet(
            onDismiss = { showMoreSheet = false },
            viewModel = moreViewModel,
            onNavigateTo = { destination ->
                showMoreSheet = false
                onNavigateTo(destination)
            }
        )
    }

    appUpdateTarget?.let { app ->
        AppUpdateSheet(
            update = app,
            onDismiss = { appUpdateTarget = null },
            onNavigateTo = { destination ->
                appUpdateTarget = null
                onNavigateTo(destination)
            }
        )
    }

    // The navbar belongs to the page, not the screen: each tab renders this as the
    // first item of its own scrollable content. It keeps its space, scrolls away with
    // the page, and has no dark fill behind the controls.
    val mainTopBar: @Composable () -> Unit = {
        CorusMainTopBar(
            labels = MainTab.entries.map { stringResource(it.labelRes) },
            selectedTabIndex = pagerState.currentPage,
            updateCount = updateCount,
            notificationCount = notificationCount,
            accountLabel = accountLabel,
            accountAvatarUrl = accountPresentation.avatarUrl,
            onSearch = { onNavigateTo(Destination.Search()) },
            onDownloads = { onNavigateTo(Destination.Downloads) },
            onLibrary = { onNavigateTo(Destination.Installed) },
            onNotifications = { onNavigateTo(Destination.Notifications) },
            onMore = { showMoreSheet = true },
            onTabClick = { index ->
                coroutineScope.launch { pagerState.animateScrollToPage(index) }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            beyondViewportPageCount = 0,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            // Off-screen pages would keep their focusable controls alive and fire
            // catalog requests during launch. Compose only the selected TV tab.
            if (page == pagerState.currentPage) {
                when (MainTab.entries[page]) {
                    MainTab.HOME -> HomeDiscoverContent(
                        header = mainTopBar,
                        streamViewModel = homeStreamViewModel,
                        categoryViewModel = homeCategoryViewModel,
                        appChartViewModel = homeAppChartViewModel,
                        gameChartViewModel = homeGameChartViewModel,
                        favourites = favouriteApps,
                        onAppClick = { app ->
                            onNavigateTo(
                                Destination.AppDetails(app.packageName, app.appSource())
                            )
                        },
                        onHeaderClick = { cluster ->
                            onNavigateTo(Destination.StreamBrowse(cluster))
                        },
                        onCategoryClick = { category ->
                            val playCategory = category.category
                            if (playCategory != null && playCategory.browseUrl.isNotBlank()) {
                                onNavigateTo(
                                    Destination.CategoryBrowse(
                                        category = playCategory,
                                        title = category.title,
                                        key = category.key
                                    )
                                )
                            } else {
                                onNavigateTo(Destination.Search(category.title))
                            }
                        },
                        onFavouritesClick = { onNavigateTo(Destination.Favourite) }
                    )

                    MainTab.APPS -> AppsGamesScreen(
                        pageType = 0,
                        header = mainTopBar,
                        onNavigateTo = ::handleNavigation
                    )
                    MainTab.GAMES -> AppsGamesScreen(
                        pageType = 1,
                        header = mainTopBar,
                        onNavigateTo = ::handleNavigation
                    )
                    MainTab.UPDATES -> {
                        fun performUpdate(update: Update) {
                            if (update.fileList.requiresObbDir() &&
                                !isGranted(context, PermissionType.STORAGE_MANAGER)
                            ) {
                                checkingJobs.remove(update.key)
                                onNavigateTo(
                                    Destination.PermissionRationale(
                                        setOf(PermissionType.STORAGE_MANAGER)
                                    )
                                )
                            } else {
                                updatesViewModel.download(update)
                            }
                        }

                        UpdatesScreen(
                            viewModel = updatesViewModel,
                            header = mainTopBar,
                            onNavigateTo = ::handleNavigation,
                            onRequestUpdate = { update ->
                                if (!Preferences.getBoolean(
                                        context,
                                        PREFERENCE_UPDATES_WARN_TRACKERS,
                                        false
                                    )
                                ) {
                                    performUpdate(update)
                                } else {
                                    val job = coroutineScope.launch {
                                        val installedVc = PackageUtil.getInstalledVersionCode(
                                            context,
                                            update.packageName
                                        )
                                        val trackers = updatesViewModel.getNewTrackers(
                                            update.packageName,
                                            installedVc
                                        )
                                        if (trackers.isEmpty()) {
                                            performUpdate(update)
                                        } else {
                                            trackerWarning = update to trackers
                                        }
                                    }
                                    checkingJobs[update.key] = job
                                }
                            },
                            onRequestUpdateAll = { selectedUpdates ->
                                val needsObb = selectedUpdates.any {
                                    it.fileList.requiresObbDir()
                                }
                                if (needsObb &&
                                    !isGranted(context, PermissionType.STORAGE_MANAGER)
                                ) {
                                    onNavigateTo(
                                        Destination.PermissionRationale(
                                            setOf(PermissionType.STORAGE_MANAGER)
                                        )
                                    )
                                } else {
                                    updatesViewModel.downloadAll(selectedUpdates)
                                }
                            },
                            onCancelUpdate = { packageName, source ->
                                val key = AppKey(packageName, source).value
                                if (downloads.any { it.key == key && !it.isFinished }) {
                                    checkingJobs.remove(key)
                                    updatesViewModel.cancelDownload(packageName, source)
                                } else {
                                    checkingJobs.remove(key)?.cancel()
                                }
                            },
                            onCancelAll = { updatesViewModel.cancelAll() },
                            checkingPackages = checkingJobs.keys
                        )
                    }
                }
            }
        }
    }

    trackerWarning?.let { (update, trackers) ->
        TrackerUpdateWarningDialog(
            trackers = trackers,
            onConfirm = {
                val pending = update
                trackerWarning = null
                if (pending.fileList.requiresObbDir() &&
                    !isGranted(context, PermissionType.STORAGE_MANAGER)
                ) {
                    checkingJobs.remove(pending.key)
                    onNavigateTo(
                        Destination.PermissionRationale(
                            setOf(PermissionType.STORAGE_MANAGER)
                        )
                    )
                } else {
                    updatesViewModel.download(pending)
                }
            },
            onDismiss = {
                trackerWarning = null
                checkingJobs.remove(update.key)
            }
        )
    }
}
