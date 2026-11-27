/*
 * Aurora Store
 *  Copyright (C) 2021, Rahul Kumar Patel <whyorean@gmail.com>
 *
 *  Aurora Store is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 2 of the License, or
 *  (at your option) any later version.
 *
 *  Aurora Store is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with Aurora Store.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.aurora.store.viewmodel.all

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.extensions.isValidApp
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Artwork
import com.aurora.store.compose.ui.commons.InstalledAppMeta
import com.aurora.store.compose.ui.commons.SortFilterPrefKeys
import com.aurora.store.compose.ui.commons.SortFilterState
import com.aurora.store.compose.ui.commons.applyFilter
import com.aurora.store.compose.ui.commons.applySort
import com.aurora.store.compose.ui.commons.loadSortFilterState
import com.aurora.store.compose.ui.commons.save
import com.aurora.store.data.providers.BlacklistProvider
import com.aurora.store.data.room.update.UpdateDao
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Local-first installed-app list. PackageManager data is cached on IO and rendered
 * immediately; no Play web lookup stands between the user and the library.
 */
@HiltViewModel
class InstalledViewModel @Inject constructor(
    blacklistProvider: BlacklistProvider,
    updateDao: UpdateDao,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _apps = MutableStateFlow<List<App>>(emptyList())
    val apps = _apps.asStateFlow()

    private val _state = MutableStateFlow(SortFilterState())
    val state = _state.asStateFlow()

    private val _installers = MutableStateFlow<Map<String, String>>(emptyMap())
    val installers = _installers.asStateFlow()

    private val _metadata = MutableStateFlow<Map<String, InstalledAppMeta>>(emptyMap())
    val metadata = _metadata.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    /** Read-only pending updates; Library never constructs the heavy UpdatesViewModel. */
    val pendingUpdates = updateDao.updates()
        .map { updates -> updates.sortedBy { it.displayName }.take(3) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val savedState = viewModelScope.async(
        context = Dispatchers.IO,
        start = CoroutineStart.LAZY
    ) {
        loadSortFilterState(context, PREF_KEYS)
    }

    private val enrichedPackages = viewModelScope.async(
        context = Dispatchers.IO,
        start = CoroutineStart.LAZY
    ) {
        val blacklisted = blacklistProvider.blacklist
        val pm = context.packageManager
        val packages = pm.getInstalledPackages(0)
            .filter { it.isValidApp(pm) }
            .filterNot { it.packageName in blacklisted }
            .map { info ->
                val appInfo = info.applicationInfo!!
                EnrichedPackage(
                    info = info,
                    label = appInfo.loadLabel(pm).toString(),
                    installer = PackageUtil.getInstallerPackageName(context, info.packageName),
                    sizeBytes = runCatching { File(appInfo.sourceDir).length() }.getOrDefault(0L),
                    isSystem = appInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0,
                    iconUrl = localIconUrl(info)
                )
            }

        _metadata.value = packages.associateBy { it.packageName }
        _installers.value = packages.mapNotNull { it.installer }
            .toSet()
            .associateWith { resolveInstallerLabel(it) }
        packages
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = savedState.await()
            val all = enrichedPackages.await()
            _state.collectLatest { state ->
                val apps = withContext(Dispatchers.IO) {
                    all.applyFilter(state).applySort(state).map { it.toApp() }
                }
                _apps.value = apps
                _isLoading.value = false
            }
        }
    }

    fun updateState(newState: SortFilterState) {
        if (newState == _state.value) return
        _state.value = newState
        viewModelScope.launch(Dispatchers.IO) { newState.save(context, PREF_KEYS) }
    }

    private fun localIconUrl(info: PackageInfo): String {
        val icon = info.applicationInfo?.icon ?: 0
        return if (icon != 0) "android.resource://${info.packageName}/$icon" else ""
    }

    private fun resolveInstallerLabel(packageName: String): String = try {
        val info = PackageUtil.getPackageInfo(context, packageName)
        info.applicationInfo?.loadLabel(context.packageManager)?.toString() ?: packageName
    } catch (_: Exception) {
        packageName
    }

    private fun EnrichedPackage.toApp(): App = App(
        packageName = packageName,
        displayName = label,
        versionName = info.versionName.orEmpty(),
        versionCode = info.versionCode.toLong(),
        iconArtwork = Artwork(url = iconUrl),
        isInstalled = true
    )

    private data class EnrichedPackage(
        val info: PackageInfo,
        val iconUrl: String,
        override val label: String,
        override val installer: String?,
        override val sizeBytes: Long,
        override val isSystem: Boolean
    ) : InstalledAppMeta {
        override val packageName: String get() = info.packageName
        override val firstInstallTime: Long get() = info.firstInstallTime
        override val lastUpdateTime: Long get() = info.lastUpdateTime
    }

    companion object {
        private val PREF_KEYS = SortFilterPrefKeys(
            sortBy = Preferences.PREFERENCE_INSTALLED_SORT_BY,
            sortOrder = Preferences.PREFERENCE_INSTALLED_SORT_ORDER,
            appTypes = Preferences.PREFERENCE_INSTALLED_APP_TYPES,
            installer = Preferences.PREFERENCE_INSTALLED_INSTALLER
        )
    }
}
