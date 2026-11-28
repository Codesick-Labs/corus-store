/*
 * Corus Store TV frontend — notification feed from real local state.
 *
 * The feed deliberately uses UpdateHelper, the same filtered source as the Updates
 * tab and the navbar badge. Raw update-table rows can include ignored or invalid-cert
 * entries, which previously made Notifications and Updates disagree.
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
import com.aurora.store.data.helper.CorusNotificationReadStore
import com.aurora.store.data.helper.UpdateHelper
import com.aurora.store.data.model.DownloadStatus
import com.aurora.store.data.room.download.DownloadDao
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    updateHelper: UpdateHelper,
    private val downloadDao: DownloadDao,
    private val readStore: CorusNotificationReadStore
) : ViewModel() {

    private val recentInstalls = MutableStateFlow<List<String>>(emptyList())

    val readIds = readStore.readIds

    val notifications = combine(
        updateHelper.updates,
        downloadDao.downloads(),
        recentInstalls
    ) { updates, downloads, installs ->
        val visibleUpdates = updates.orEmpty()
        buildList {
            if (visibleUpdates.isNotEmpty()) {
                add(
                    CorusNotificationUi(
                        id = "updates:${visibleUpdates.size}",
                        iconRes = R.drawable.ic_updates,
                        title = context.getString(
                            R.string.notifications_updates_ready,
                            visibleUpdates.size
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
                .filter {
                    it.status in DownloadStatus.finished ||
                        it.status == DownloadStatus.UNAVAILABLE
                }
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
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val unreadCount = combine(notifications, readIds) { feed, read ->
        feed.count { notification -> notification.id !in read }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        0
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

    fun markRead(id: String) = readStore.markRead(id)

    fun markAllRead(ids: Collection<String>) = readStore.markAllRead(ids)

    private fun packageLabel(packageName: String): String = try {
        val pm = context.packageManager
        pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }
}
