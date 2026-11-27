/*
 * Corus Store recommendation repository.
 *
 * Combines cached regional charts with coarse on-device signals and local catalog state. Every
 * expensive read runs on IO, and the same singleton cache is shared by Home, Apps, Games, and
 * Search.
 */

package com.aurora.store.data.recommendation

import android.content.Context
import com.aurora.gplayapi.data.models.App
import com.aurora.store.data.room.download.DownloadDao
import com.aurora.store.data.room.favourite.FavouriteDao
import com.aurora.store.data.room.update.UpdateDao
import com.aurora.store.data.tv.CorusTvMode
import com.aurora.store.util.PackageUtil
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Singleton
class CorusRecommendationRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val regionCatalog: CorusRegionCatalogRepository,
    private val signalStore: CorusUserSignalStore,
    private val downloadDao: DownloadDao,
    private val updateDao: UpdateDao,
    private val favouriteDao: FavouriteDao
) {
    suspend fun rows(
        mode: CorusTvMode = CorusTvMode.APPS,
        query: String = ""
    ): CorusRecommendationRows = withContext(Dispatchers.IO) {
            val candidates = regionCatalog.candidates()
            if (candidates.isEmpty()) return@withContext CorusRecommendationRows()
            val byPackage = candidates.associateBy { it.packageName }
            val popularity = regionCatalog.popularity(candidates)
            val installed = PackageUtil.getAllValidPackages(context)
                .map { it.packageName }
                .toSet()
            val base = signalStore.snapshot()
            val signals = if (signalStore.isEnabled()) {
                base.copy(packages = mergeCounters(base.packages, transientPackages(installed)))
            } else {
                CorusSignalState(regionOverride = base.regionOverride)
            }
            val regionLabel = signalStore.regionLabel()

            val recommended = CorusRecommendationEngine.rank(
                candidates = candidates,
                signals = signals,
                regionPopularity = popularity,
                installedPackages = installed,
                regionLabel = regionLabel,
                mode = mode,
                limit = HOME_LIMIT
            ).mapNotNull { byPackage[it.packageName] }

            val searchTerm = query.trim().ifBlank {
                signals.queries.maxByOrNull { it.count }?.key.orEmpty()
            }
            val searchedCandidates = if (searchTerm.isBlank()) {
                emptyList()
            } else {
                candidates.filter { CorusRecommendationEngine.matchesQuery(it, searchTerm) }
            }
            val searched = CorusRecommendationEngine.rank(
                candidates = searchedCandidates,
                signals = signals,
                regionPopularity = popularity,
                installedPackages = installed,
                regionLabel = regionLabel,
                mode = mode,
                limit = ROW_LIMIT
            ).mapNotNull { byPackage[it.packageName] }

            val popular = CorusRecommendationEngine.rank(
                candidates = candidates,
                signals = CorusSignalState(regionOverride = signals.regionOverride),
                regionPopularity = popularity,
                installedPackages = installed,
                regionLabel = regionLabel,
                mode = mode,
                limit = ROW_LIMIT
            ).mapNotNull { byPackage[it.packageName] }

            CorusRecommendationRows(
                recommended = recommended,
                searched = searched,
                popular = popular,
                searchTerm = searchTerm,
                regionLabel = regionLabel
            )
        }

    private suspend fun transientPackages(installed: Set<String>): List<CorusSignalCounter> {
        val now = System.currentTimeMillis()
        val downloads = downloadDao.downloads().first().map { it.packageName }
        val updates = updateDao.updates().first().map { it.packageName }
        val favourites = favouriteDao.favourites().first().map { it.packageName }
        return (installed + downloads + updates + favourites)
            .distinct()
            .map { CorusSignalCounter(it, TRANSIENT_COUNT, now) }
    }

    private fun mergeCounters(
        persisted: List<CorusSignalCounter>,
        transient: List<CorusSignalCounter>
    ): List<CorusSignalCounter> = (persisted + transient)
        .groupBy { it.key }
        .map { (key, counters) ->
            CorusSignalCounter(
                key = key,
                count = counters.sumOf { it.count },
                lastSeenMs = counters.maxOf { it.lastSeenMs }
            )
        }
        .sortedByDescending { it.count }
        .take(MAX_COUNTERS)

    companion object {
        private const val HOME_LIMIT = 8
        private const val ROW_LIMIT = 6
        private const val TRANSIENT_COUNT = 2
        private const val MAX_COUNTERS = 32
    }
}
