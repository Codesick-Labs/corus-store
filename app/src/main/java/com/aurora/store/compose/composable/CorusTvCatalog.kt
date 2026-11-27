/*
 * Corus Store TV catalog compatibility facade.
 *
 * The authoritative eligibility and artwork policy lives in the data layer so
 * stream, search and details view models can filter before Compose sees the apps.
 * This facade keeps the existing UI call sites source-compatible.
 */

package com.aurora.store.compose.composable

import com.aurora.gplayapi.data.models.App
import com.aurora.store.data.tv.CorusTvCatalogPolicy
import com.aurora.store.data.tv.CorusTvEligibility
import com.aurora.store.data.tv.CorusTvMode

object CorusTvCatalog {

    enum class Mode { APPS, GAMES }

    fun isTvSuitable(app: App, mode: Mode = Mode.APPS): Boolean =
        CorusTvCatalogPolicy.isSupported(app, mode.toPolicyMode())

    fun isTvSupported(app: App): Boolean = CorusTvCatalogPolicy.isSupported(app, CorusTvMode.ANY)

    fun eligibility(app: App): CorusTvEligibility = CorusTvCatalogPolicy.evaluate(app)

    fun hasGamepadSupport(app: App): Boolean = CorusTvCatalogPolicy.hasControllerSupport(app)

    fun thumbnailUrl(app: App): String? = CorusTvCatalogPolicy.thumbnailUrl(app)

    fun heroUrl(app: App): String? = CorusTvCatalogPolicy.heroUrl(app)

    private fun Mode.toPolicyMode(): CorusTvMode = when (this) {
        Mode.APPS -> CorusTvMode.APPS
        Mode.GAMES -> CorusTvMode.GAMES
    }
}
