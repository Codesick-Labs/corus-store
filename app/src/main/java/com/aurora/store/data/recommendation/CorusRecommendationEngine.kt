/*
 * Corus Store deterministic on-device ranking engine.
 *
 * No network calls and no user identity are involved here. Candidates are already fetched from
 * Play; this object only reorders TV-safe apps using coarse local signals.
 */

package com.aurora.store.data.recommendation

import com.aurora.gplayapi.data.models.App
import com.aurora.store.data.tv.CorusTvCatalogPolicy
import com.aurora.store.data.tv.CorusTvMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min

object CorusRecommendationEngine {

    fun rank(
        candidates: List<App>,
        signals: CorusSignalState,
        regionPopularity: Map<String, Int> = emptyMap(),
        installedPackages: Set<String> = emptySet(),
        regionLabel: String = "your region",
        mode: CorusTvMode = CorusTvMode.APPS,
        limit: Int = 8,
        allowInstalled: Boolean = false
    ): List<CorusRankedApp> {
        val dayBucket = System.currentTimeMillis() / DAY_MS
        val categoryCounts = mutableMapOf<String, Int>()

        return candidates.asSequence()
            .distinctBy { it.packageName }
            .filter { allowInstalled || it.packageName !in installedPackages }
            // Home already uses this broader metadata/chart gate to avoid an empty TV feed when
            // simple Play chart entries lack Leanback manifest evidence. It still rejects
            // unmistakably mobile-only apps, so no mobile-only card can reach a Corus row.
            .filter {
                CorusTvCatalogPolicy.isSupported(it, mode) ||
                    CorusTvCatalogPolicy.isCatalogFallback(it, mode)
            }
            .mapNotNull { app ->
                val metadata = metadata(app)
                val query = firstMatching(signals.queries) { key -> metadata.contains(key) }
                val appCategory = app.categoryName.orEmpty()
                val category = if (appCategory.isBlank()) {
                    null
                } else {
                    firstMatching(signals.categories) { key ->
                        appCategory.contains(key, ignoreCase = true) ||
                            key.contains(appCategory, ignoreCase = true)
                    }
                }
                val packageHit = signals.packages.firstOrNull { it.key == app.packageName }
                val regionRank = regionPopularity[app.packageName]
                val score = score(
                    app = app,
                    queryCount = query?.count ?: 0,
                    categoryCount = category?.count ?: 0,
                    packageCount = packageHit?.count ?: 0,
                    regionRank = regionRank,
                    regionSize = regionPopularity.size,
                    dayBucket = dayBucket
                )
                val reason = when {
                    query != null -> "Because you searched \"${query.key}\""
                    category != null -> "Because you use ${category.key}"
                    packageHit != null -> "Because you use this app"
                    regionRank != null -> "Popular in $regionLabel"
                    else -> "Recommended for you"
                }
                app to CorusRankedApp(app.packageName, score, reason)
            }
            .sortedByDescending { it.second.score }
            .mapNotNull { (app, ranked) ->
                val categoryKey = app.categoryName.orEmpty().lowercase(Locale.getDefault())
                val used = categoryCounts[categoryKey] ?: 0
                if (used >= MAX_PER_CATEGORY) {
                    null
                } else {
                    categoryCounts[categoryKey] = used + 1
                    ranked
                }
            }
            .take(limit)
            .toList()
    }

    private fun score(
        app: App,
        queryCount: Int,
        categoryCount: Int,
        packageCount: Int,
        regionRank: Int?,
        regionSize: Int,
        dayBucket: Long
    ): Float {
        val searchAffinity = min(queryCount, 5) / 5f
        val categoryAffinity = min(categoryCount, 5) / 5f
        val packageAffinity = min(packageCount, 5) / 5f
        val regional = if (regionRank == null || regionSize == 0) {
            0f
        } else {
            1f - min(regionRank, regionSize - 1).toFloat() / regionSize
        }
        val installs = if (app.installs <= 0) 0f else {
            min(log10(app.installs.toDouble()).toFloat() / 8f, 1f)
        }
        val rating = min(app.rating.average / 5f, 1f)
        val freshness = if (app.updatedOn.isNullOrBlank()) 0f else 0.05f
        val rotation = abs((app.packageName.hashCode() + dayBucket) % 100L) / 100f * 0.05f

        val total = 0.30f * searchAffinity +
            0.25f * categoryAffinity +
            0.20f * packageAffinity +
            0.15f * regional +
            0.05f * installs +
            0.05f * rating +
            freshness + rotation
        return max(0f, min(1f, total))
    }

    fun matchesQuery(app: App, query: String): Boolean {
        val normalized = query.trim().lowercase(Locale.getDefault())
        return normalized.isNotBlank() && metadata(app).contains(normalized)
    }

    private fun metadata(app: App): String = buildList {
        add(app.displayName.orEmpty())
        add(app.packageName)
        add(app.categoryName.orEmpty())
        add(app.developerName.orEmpty())
        add(app.shortDescription.orEmpty())
        add(app.description.orEmpty())
        app.tags.forEach { add(it.name.orEmpty()) }
    }.joinToString(" ").lowercase(Locale.getDefault())

    private fun firstMatching(
        counters: List<CorusSignalCounter>,
        predicate: (String) -> Boolean
    ): CorusSignalCounter? = counters
        .sortedByDescending { it.count }
        .firstOrNull { predicate(it.key) }

    private const val MAX_PER_CATEGORY = 3
    private const val DAY_MS = 24L * 60L * 60L * 1000L
}
