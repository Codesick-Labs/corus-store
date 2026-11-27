/*
 * Corus Store TV frontend — notification feed from real local state.
 *
 * Read state stays local UI state; the feed itself is derived from the update
 * database, the download database, and install events emitted this session.
 */

package com.aurora.store.viewmodel.notifications

import android.content.Context
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.store.AuroraApp
import com.aurora.store.R
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.ui.notifications.CorusNotificationUi
import com.aurora.store.data.event.InstallerEvent
import com.aurora.store.data.room.download.DownloadDao
import com.aurora.store.data.room.update.UpdateDao
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val updateDao: UpdateDao,
    private val downloadDao: DownloadDao
) : ViewModel() {

    private val recentInstalls = MutableStateFlow<List<String>>(emptyList())

    val notifications = combine(
        updateDao.updates(),
        downloadDao.downloads(),
        recentInstalls
    ) { updates, downloads, installs ->
        buildList {
            if (updates.isNotEmpty()) {
                add(
                    CorusNotificationUi(
                        id = "updates:${updates.size}",
                        iconRes = R.drawable.ic_updates,
                        title = context.getString(
                            R.string.notifications_updates_ready,
                            updates.size
                        ),
                        message = context.getString(R.string.notifications_updates_message),
                        actionLabel = context.getString(R.string.notifications_review_updates),
                        destination = Destination.Main(initialTab = 2)
                    )
                )
            }

            installs.take(3).forEach { packageName ->
                val label = packageLabel(packageName)
                add(
                    CorusNotificationUi(
                        id = "installed:$packageName",
                        iconRes = R.drawable.ic_download,
                        title = context.getString(R.string.corus_app_installed),
                        message = label,
                        actionLabel = context.getString(R.string.notifications_open_details),
                        destination = Destination.AppDetails(packageName)
                    )
                )
            }

            downloads
                .filterNot { it.status.name in setOf("QUEUED", "DOWNLOADING") }
                .maxByOrNull { it.downloadedAt }
                ?.let { download ->
                    add(
                        CorusNotificationUi(
                            id = "download:${download.packageName}:${download.status}",
                            iconRes = R.drawable.ic_download_manager,
                            title = context.getString(download.status.localized),
                            message = download.displayName,
                            actionLabel = context.getString(R.string.notifications_open_downloads),
                            destination = Destination.Downloads
                        )
                    )
                }
        }
    }.stateIn(
        viewModelScope,
        kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    init {
        AuroraApp.events.installerEvent
            .onEach { event ->
                if (event is InstallerEvent.Installed) {
                    recentInstalls.update { (listOf(event.packageName) + it).distinct().take(3) }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun packageLabel(packageName: String): String = try {
        val pm = context.packageManager
        pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }
}
