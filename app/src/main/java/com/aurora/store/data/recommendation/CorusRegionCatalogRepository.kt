/*
 * Corus Store regional chart provider.
 *
 * Charts are fetched with the Play helpers already used elsewhere in Corus, so the region comes
 * from the active account/locale without requesting Android location permission.
 */

package com.aurora.store.data.recommendation

import android.util.Log
import com.aurora.extensions.TAG
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.exceptions.GooglePlayException
import com.aurora.gplayapi.helpers.TopChartsHelper
import com.aurora.gplayapi.helpers.contracts.TopChartsContract
import com.aurora.store.AuroraApp
import com.aurora.store.data.event.AuthEvent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class CorusRegionCatalogRepository @Inject constructor(
    private val topChartsHelper: TopChartsHelper
) {
    private val loadMutex = Mutex()
    private var cachedApps: List<App> = emptyList()
    private var loadedAtMs = 0L

    suspend fun candidates(): List<App> {
        val now = System.currentTimeMillis()
        if (cachedApps.isNotEmpty() && now - loadedAtMs < CACHE_TTL_MS) return cachedApps
        return loadMutex.withLock {
            val nowLocked = System.currentTimeMillis()
            if (cachedApps.isNotEmpty() && nowLocked - loadedAtMs < CACHE_TTL_MS) {
                cachedApps
            } else {
                try {
                    val appCluster = topChartsHelper.getCluster(
                        TopChartsContract.Type.APPLICATION.value,
                        TopChartsContract.Chart.TOP_SELLING_FREE.value
                    )
                    val gameCluster = topChartsHelper.getCluster(
                        TopChartsContract.Type.GAME.value,
                        TopChartsContract.Chart.TOP_SELLING_FREE.value
                    )
                    cachedApps = (appCluster.clusterAppList + gameCluster.clusterAppList)
                        .distinctBy { it.packageName }
                    loadedAtMs = System.currentTimeMillis()
                } catch (exception: GooglePlayException.AuthException) {
                    Log.w(TAG, "Recommendation charts returned ${exception.code}, redirecting to Splash")
                    AuroraApp.events.send(AuthEvent.SessionExpired())
                } catch (exception: Exception) {
                    Log.w(TAG, "Failed to load recommendation charts", exception)
                }
                cachedApps
            }
        }
    }

    fun popularity(apps: List<App>): Map<String, Int> = apps
        .distinctBy { it.packageName }
        .mapIndexed { index, app -> app.packageName to index }
        .toMap()

    companion object {
        private const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L
    }
}
