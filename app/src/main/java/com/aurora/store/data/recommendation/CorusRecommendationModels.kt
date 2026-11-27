/*
 * Corus Store on-device recommendation models.
 *
 * These models never leave the device. They hold coarse interest counts, not user identity.
 */

package com.aurora.store.data.recommendation

import com.aurora.gplayapi.data.models.App
import kotlinx.serialization.Serializable

@Serializable
data class CorusSignalCounter(
    val key: String = "",
    val count: Int = 0,
    val lastSeenMs: Long = 0L
)

@Serializable
data class CorusSignalState(
    val queries: List<CorusSignalCounter> = emptyList(),
    val categories: List<CorusSignalCounter> = emptyList(),
    val packages: List<CorusSignalCounter> = emptyList(),
    val regionOverride: String = ""
)

data class CorusRankedApp(
    val packageName: String,
    val score: Float,
    val reason: String
)

data class CorusRecommendationRows(
    val recommended: List<App> = emptyList(),
    val searched: List<App> = emptyList(),
    val popular: List<App> = emptyList(),
    val searchTerm: String = "",
    val regionLabel: String = "your region"
)
