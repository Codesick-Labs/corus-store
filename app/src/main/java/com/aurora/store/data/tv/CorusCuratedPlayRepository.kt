/*
 * Corus Store Android TV curated Play catalog.
 *
 * This repository is intentionally package-neutral. Corus does not permanently highlight any
 * publisher or app; TV eligibility comes from CorusTvCatalogPolicy and ordering comes from the
 * device-profile-scoped Play charts. The hooks below remain for a future on-device ranking layer
 * described in RECOMMENDATIONS.md, but no app is hardcoded here.
 */

package com.aurora.store.data.tv

import android.util.Log
import com.aurora.extensions.TAG
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.exceptions.GooglePlayException
import com.aurora.gplayapi.helpers.AppDetailsHelper
import com.aurora.store.AuroraApp
import com.aurora.store.data.event.AuthEvent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class CorusCuratedPlayRepository @Inject constructor(
    private val appDetailsHelper: AppDetailsHelper
) {

    private data class Entry(val packageName: String, val aliases: List<String>)

    private val _apps = MutableStateFlow<List<App>>(emptyList())
    val apps: StateFlow<List<App>> = _apps.asStateFlow()

    private val loadMutex = Mutex()
    private var lastAttemptMs = 0L

    suspend fun load() {
        if (CURATED_ENTRIES.isEmpty()) {
            _apps.value = emptyList()
            return
        }
        if (_apps.value.isNotEmpty()) return
        loadMutex.withLock {
            if (_apps.value.isNotEmpty()) return
            val now = System.currentTimeMillis()
            if (now - lastAttemptMs < RETRY_INTERVAL_MS) return
            lastAttemptMs = now
            try {
                _apps.value = appDetailsHelper
                    .getAppByPackageName(CURATED_ENTRIES.map { it.packageName })
                    .filter { app -> CorusTvCatalogPolicy.isSupported(app, CorusTvMode.ANY) }
                    .distinctBy { it.packageName }
            } catch (exception: GooglePlayException.AuthException) {
                Log.w(TAG, "Curated Play catalog returned ${exception.code}, redirecting to Splash")
                AuroraApp.events.send(AuthEvent.SessionExpired())
            } catch (exception: Exception) {
                Log.w(TAG, "Failed to load curated Play catalog", exception)
            }
        }
    }

    fun matching(query: String): List<App> {
        val normalized = query.trim().lowercase()
        if (normalized.isBlank()) return emptyList()
        val tokens = normalized.split(Regex("\\s+")).filter { it.length >= 2 }
        if (tokens.isEmpty()) return emptyList()

        return _apps.value.filter { app ->
            val aliases = CURATED_ENTRIES
                .firstOrNull { it.packageName == app.packageName }
                ?.aliases
                .orEmpty()
            val haystack = buildList {
                add(app.displayName.orEmpty())
                add(app.packageName)
                addAll(aliases)
            }.joinToString(" ").lowercase()
            tokens.all { token -> haystack.contains(token) }
        }
    }

    companion object {
        private const val RETRY_INTERVAL_MS = 10 * 60 * 1000L

        // Package-specific curation was removed. Keep this list empty so no app is pinned
        // to the first card in Home, Apps, or Search. A future ranking layer will populate
        // candidates dynamically instead of hardcoding a package here.
        private val CURATED_ENTRIES: List<Entry> = emptyList()
    }
}
