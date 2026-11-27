/*
 * Corus Store on-device recommendation signal store.
 *
 * All signals are coarse counters kept in SharedPreferences. Nothing here is uploaded.
 */

package com.aurora.store.data.recommendation

import android.content.Context
import com.aurora.gplayapi.data.models.App
import com.aurora.store.util.Preferences
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Singleton
class CorusUserSignalStore @Inject constructor(
    @ApplicationContext context: Context,
    private val json: Json
) {
    private val appContext = context.applicationContext

    fun isEnabled(): Boolean =
        Preferences.getBoolean(appContext, PREFERENCE_RECOMMENDATIONS_ENABLED, true)

    fun setEnabled(enabled: Boolean) =
        Preferences.putBoolean(appContext, PREFERENCE_RECOMMENDATIONS_ENABLED, enabled)

    fun regionOverride(): String = snapshot().regionOverride

    fun setRegionOverride(region: String) {
        val state = snapshot().copy(regionOverride = region.trim())
        save(state)
    }

    fun regionLabel(): String {
        val override = snapshot().regionOverride
        if (override.isNotBlank()) return override
        val locale = Locale.getDefault()
        return locale.displayCountry.takeIf { it.isNotBlank() }
            ?: locale.displayLanguage.takeIf { it.isNotBlank() }
            ?: DEFAULT_REGION
    }

    fun snapshot(): CorusSignalState {
        val stored = Preferences.getString(appContext, PREFERENCE_RECOMMENDATION_SIGNALS)
        if (stored.isBlank()) return CorusSignalState()
        return try {
            prune(json.decodeFromString<CorusSignalState>(stored))
        } catch (_: SerializationException) {
            CorusSignalState()
        } catch (_: IllegalArgumentException) {
            CorusSignalState()
        }
    }

    fun recordQuery(query: String) {
        if (!isEnabled()) return
        val now = System.currentTimeMillis()
        val tokens = query.lowercase(Locale.getDefault())
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 3 && it !in QUERY_STOPWORDS }
            .distinct()
            .take(MAX_QUERY_TOKENS)
        if (tokens.isEmpty()) return
        val state = snapshot()
        save(state.copy(queries = tokens.fold(state.queries) { counters, token ->
            increment(counters, token, now)
        }))
    }

    fun recordApp(app: App) {
        if (!isEnabled()) return
        val now = System.currentTimeMillis()
        val state = snapshot()
        val category = app.categoryName.orEmpty().trim().lowercase(Locale.getDefault())
        save(
            state.copy(
                packages = increment(state.packages, app.packageName, now),
                categories = if (category.isBlank()) {
                    state.categories
                } else {
                    increment(state.categories, category, now)
                }
            )
        )
    }

    fun recordPackages(packageNames: Collection<String>) {
        if (!isEnabled() || packageNames.isEmpty()) return
        val now = System.currentTimeMillis()
        val state = snapshot()
        save(state.copy(packages = packageNames.fold(state.packages) { counters, packageName ->
            increment(counters, packageName, now)
        }))
    }

    fun clear() {
        val regionOverride = snapshot().regionOverride
        if (regionOverride.isBlank()) {
            Preferences.remove(appContext, PREFERENCE_RECOMMENDATION_SIGNALS)
        } else {
            save(CorusSignalState(regionOverride = regionOverride))
        }
    }

    private fun save(state: CorusSignalState) =
        Preferences.putString(appContext, PREFERENCE_RECOMMENDATION_SIGNALS, json.encodeToString(state))

    private fun increment(
        counters: List<CorusSignalCounter>,
        key: String,
        now: Long
    ): List<CorusSignalCounter> {
        val normalized = key.trim().lowercase(Locale.getDefault())
        if (normalized.isBlank()) return counters
        val updated = counters.toMutableList()
        val index = updated.indexOfFirst { it.key == normalized }
        if (index >= 0) {
            val current = updated[index]
            updated[index] = current.copy(count = current.count + 1, lastSeenMs = now)
        } else {
            updated += CorusSignalCounter(normalized, 1, now)
        }
        return updated.sortedByDescending { it.count }
            .sortedByDescending { it.lastSeenMs }
            .take(MAX_COUNTERS)
    }

    private fun prune(state: CorusSignalState): CorusSignalState {
        val cutoff = System.currentTimeMillis() - SIGNAL_TTL_MS
        fun List<CorusSignalCounter>.fresh() = filter { it.lastSeenMs >= cutoff }
            .sortedByDescending { it.count }
            .take(MAX_COUNTERS)
        return state.copy(
            queries = state.queries.fresh(),
            categories = state.categories.fresh(),
            packages = state.packages.fresh()
        )
    }

    companion object {
        const val PREFERENCE_RECOMMENDATIONS_ENABLED = "PREFERENCE_CORUS_RECOMMENDATIONS_ENABLED"
        const val PREFERENCE_RECOMMENDATION_SIGNALS = "PREFERENCE_CORUS_RECOMMENDATION_SIGNALS"
        private const val DEFAULT_REGION = "your region"
        private const val MAX_QUERY_TOKENS = 3
        private const val MAX_COUNTERS = 32
        private const val SIGNAL_TTL_MS = 14L * 24L * 60L * 60L * 1000L
        private val QUERY_STOPWORDS = setOf(
            "app", "apps", "game", "games", "free", "best", "for", "the", "and", "with", "live", "tv"
        )
    }
}
