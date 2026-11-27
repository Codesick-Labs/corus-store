/*
 * Corus Store Android TV catalog policy.
 *
 * Google Play decides TV availability from the published app declaration, not from
 * a client-side guess: CATEGORY_LEANBACK_LAUNCHER, android.software.leanback,
 * touchscreen not required, API 21+, a TV banner and at least one TV screenshot.
 * Aurora's Play response does not expose the raw manifest, so this policy uses the
 * closest available backend signals: category/tags/description, target SDK and
 * device compatibility. Generic artwork alone is deliberately not treated as proof.
 */

package com.aurora.store.data.tv

import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Artwork
import com.aurora.gplayapi.data.models.StreamBundle
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.helpers.contracts.StreamContract
import com.aurora.gplayapi.helpers.contracts.TopChartsContract
import java.util.concurrent.ConcurrentHashMap

enum class CorusTvMode { APPS, GAMES, ANY }

data class CorusTvEligibility(
    val supported: Boolean,
    val reason: String
) {
    companion object {
        const val SUPPORTED = "supported"
        const val MOBILE_ONLY_PERMISSION = "mobile-only permission"
        const val MOBILE_ONLY_DESCRIPTION = "mobile-only description"
        const val UNSUPPORTED_DEVICE = "unsupported device class"
        const val LISTING_SIGNAL = "supported by listing metadata"
        const val LIKELY_TV_CATEGORY = "TV-capable category"
    }
}

object CorusTvCatalogPolicy {

    private data class CachedEligibility(val fingerprint: Int, val result: CorusTvEligibility)

    // Search/chart endpoints can carry device signals that the app-details endpoint
    // omits. Keep the positive listing decision for the current process so the detail
    // page does not contradict the catalog card that opened it. The cache is keyed by
    // mode as well: a TV-suitable app is not automatically a TV-suitable game.
    private val supportedPackageNames = ConcurrentHashMap.newKeySet<String>()
    private val eligibilityCache = ConcurrentHashMap<String, CachedEligibility>()

    // Corus-curated Play listings with confirmed Android TV support. Their details response may
    // omit the listing text that normally carries TV signals, so the allowlist is authoritative.
    private val curatedPlayPackages = setOf(
        "se.hedekonsult.pvrlive"
    )

    private val mobileOnlyPermissions = setOf(
        "android.permission.SEND_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.READ_SMS",
        "android.permission.CALL_PHONE",
        "android.permission.READ_CONTACTS",
        "android.permission.WRITE_CONTACTS",
        "android.permission.READ_PHONE_STATE"
    )

    private val mobileOnlyPhrases = listOf(
        "whatsapp", "messenger", "instagram", "facebook", "tiktok",
        "snapchat", "telegram", "twitter", "linkedin", "uber", "swiggy",
        "zomato", "paytm", "phonepe", "google pay", "gpay", "banking",
        "dialer", "sms", "call recorder", "video calling", "contacts app",
        "mobile hotspot", "sim card", "mobile data", "selfie camera"
    )

    private val tvPositivePhrases = listOf(
        "android tv", "google tv", "smart tv", "fire tv", "leanback",
        "10-foot", "10 foot", "living room", "big screen", "television",
        "set top box", "set-top box", "stb", "d-pad", "dpad", "remote control",
        "tv app", "tv apps", "watch on tv", "stream on tv", "on your tv",
        // TV-safe utility signals: file/media tools and network playback helpers.
        "file manager", "media player", "video player", "web browser",
        "launcher", "ftp", "smb", "dlna", "upnp", "network player",
        "screen cast", "screen mirroring"
    )

    private val controllerPhrases = listOf(
        "gamepad",
        "game controller",
        "controller support",
        "controller compatible"
    )

    private val tvRelevantCategories = listOf(
        // Media and TV content.
        "video", "video player", "video players", "music", "audio", "television",
        "tv", "streaming", "cinema", "movie", "media", "entertainment",
        // TV-safe tools and utilities.
        "tool", "tools", "utility", "utilities", "file", "file manager",
        "file transfer", "productivity", "launcher", "personalization", "home",
        "browser", "network", "cast", "remote", "weather", "backup", "cloud",
        "document", "device", "system", "photo", "photos", "photography", "gallery"
    )

    fun evaluate(app: App, mode: CorusTvMode = CorusTvMode.ANY): CorusTvEligibility {
        // Curated Play listings are app-only. Check them before the generic cache so a
        // prior APPS/ANY decision can never make one appear in Games or a game category.
        if (app.packageName in curatedPlayPackages) {
            return if (mode == CorusTvMode.GAMES) {
                CorusTvEligibility(false, CorusTvEligibility.UNSUPPORTED_DEVICE)
            } else {
                supportedPackageNames.add(supportKey(app.packageName, mode))
                CorusTvEligibility(true, CorusTvEligibility.SUPPORTED)
            }
        }
        if (supportKey(app.packageName, mode) in supportedPackageNames) {
            return CorusTvEligibility(true, CorusTvEligibility.LISTING_SIGNAL)
        }

        val metadata = buildList {
            add(app.displayName.orEmpty())
            add(app.categoryName.orEmpty())
            add(app.shortDescription.orEmpty())
            add(app.description.orEmpty())
            app.tags.forEach { add(it.name.orEmpty()) }
        }.joinToString(" ").lowercase()
        val fingerprint = 31 * metadata.hashCode() +
            31 * app.permissions.hashCode() + app.targetSdk + mode.hashCode()
        eligibilityCache[app.packageName]?.let { cached ->
            if (cached.fingerprint == fingerprint) return cached.result
        }

        if (app.permissions.any { it in mobileOnlyPermissions }) {
            return cache(app, fingerprint, false, CorusTvEligibility.MOBILE_ONLY_PERMISSION)
        }
        if (mobileOnlyPhrases.any { phrase -> metadata.contains(phrase) }) {
            return cache(app, fingerprint, false, CorusTvEligibility.MOBILE_ONLY_DESCRIPTION)
        }
        // Prefer explicit listing, tags, or device compatibility signals.
        val hasTvMetadata = tvPositivePhrases.any { phrase -> metadata.contains(phrase) } ||
            app.tags.any { tag ->
                tag.name.orEmpty().lowercase().let { name ->
                    name.contains("android tv") ||
                        name.contains("google tv") ||
                        name.contains("controller") ||
                        name.contains("gamepad")
                }
            }
        val hasTvCompatibility = app.compatibility.any { device ->
            device.name.orEmpty().lowercase().let { name ->
                name.contains("tv") || name.contains("google tv") || name.contains("shield")
            }
        }
        val isGame = app.categoryName.orEmpty().contains("game", ignoreCase = true) ||
            app.tags.any { it.name.orEmpty().contains("game", ignoreCase = true) }
        val hasControllerSupport = controllerPhrases.any(metadata::contains)

        // Generic artwork is not proof of TV support; mobile listings use it too.
        // Require explicit TV/device or remote/controller evidence when available.
        val explicitSupport = when (mode) {
            CorusTvMode.GAMES ->
                hasTvMetadata ||
                    hasTvCompatibility ||
                    (isGame && hasControllerSupport)
            CorusTvMode.APPS -> hasTvMetadata || hasTvCompatibility
            CorusTvMode.ANY ->
                hasTvMetadata ||
                    hasTvCompatibility ||
                    (isGame && hasControllerSupport)
        }

        if (explicitSupport) {
            supportedPackageNames.add(supportKey(app.packageName, mode))
            return cache(app, fingerprint, true, CorusTvEligibility.SUPPORTED)
        }

        // The Play stream endpoint is already scoped by the active device profile, but its
        // simplified listing model omits the manifest's Leanback/touchscreen declarations.
        // Keep common TV content categories visible as *likely* candidates; strong mobile-only
        // signals above still exclude them. This avoids an empty TV catalog without pretending
        // that a generic category is an official Play compatibility verdict.
        val category = app.categoryName.orEmpty().lowercase()
        val likelyByCategory = when (mode) {
            CorusTvMode.GAMES -> isGame
            CorusTvMode.APPS -> tvRelevantCategories.any(category::contains)
            CorusTvMode.ANY -> isGame || tvRelevantCategories.any(category::contains)
        }
        return if (likelyByCategory) {
            cache(app, fingerprint, true, CorusTvEligibility.LIKELY_TV_CATEGORY)
        } else {
            cache(app, fingerprint, false, CorusTvEligibility.UNSUPPORTED_DEVICE)
        }
    }

    fun isSupported(app: App, mode: CorusTvMode = CorusTvMode.ANY): Boolean =
        evaluate(app, mode).supported

    fun isCuratedPlayApp(app: App, mode: CorusTvMode = CorusTvMode.ANY): Boolean =
        mode != CorusTvMode.GAMES && app.packageName in curatedPlayPackages

    /**
     * Broad Play-catalog fallback for Home rows. Unlike [isSupported], this does not
     * require explicit TV listing evidence; it only removes apps with unmistakably
     * phone-only permissions or descriptions. The stream itself is already scoped to
     * the active TV device profile, so this keeps rows Play-sourced while preventing
     * a single-card row when very few listings carry explicit TV keywords.
     */
    fun isCatalogFallback(app: App, mode: CorusTvMode = CorusTvMode.ANY): Boolean {
        if (app.packageName in curatedPlayPackages && mode == CorusTvMode.GAMES) return false
        val metadata = buildList {
            add(app.displayName.orEmpty())
            add(app.categoryName.orEmpty())
            add(app.shortDescription.orEmpty())
            add(app.description.orEmpty())
            app.tags.forEach { add(it.name.orEmpty()) }
        }.joinToString(" ").lowercase()
        if (app.permissions.any { it in mobileOnlyPermissions }) return false
        if (mobileOnlyPhrases.any { metadata.contains(it) }) return false

        val isGame = app.categoryName.orEmpty().contains("game", ignoreCase = true) ||
            app.tags.any { it.name.orEmpty().contains("game", ignoreCase = true) }
        return when (mode) {
            CorusTvMode.GAMES -> isGame
            CorusTvMode.APPS -> !isGame
            CorusTvMode.ANY -> true
        }
    }

    fun hasControllerSupport(app: App): Boolean {
        val metadata = listOf(
            app.displayName.orEmpty(),
            app.categoryName.orEmpty(),
            app.shortDescription.orEmpty(),
            app.description.orEmpty()
        ).joinToString(" ").lowercase()
        return controllerPhrases.any(metadata::contains)
    }

    private fun supportKey(packageName: String, mode: CorusTvMode): String = "$packageName|$mode"

    private fun cache(
        app: App,
        fingerprint: Int,
        supported: Boolean,
        reason: String
    ): CorusTvEligibility = CorusTvEligibility(supported, reason).also { result ->
        eligibilityCache[app.packageName] = CachedEligibility(fingerprint, result)
    }

    fun filterBundle(bundle: StreamBundle, mode: CorusTvMode): StreamBundle {
        val clusters = bundle.streamClusters.mapValues { (_, cluster) ->
            cluster.copy(clusterAppList = cluster.clusterAppList.filter { isSupported(it, mode) })
        }.filterValues { it.clusterAppList.isNotEmpty() || it.hasNext() }
        return bundle.copy(streamClusters = clusters)
    }

    fun filterCluster(cluster: StreamCluster, mode: CorusTvMode): StreamCluster = cluster.copy(
        clusterAppList = cluster.clusterAppList.filter { isSupported(it, mode) }
    )

    fun filterApps(apps: List<App>, mode: CorusTvMode = CorusTvMode.ANY): List<App> =
        apps.filter { isSupported(it, mode) }.distinctBy { it.packageName }

    fun modeFor(category: StreamContract.Category): CorusTvMode = when (category) {
        StreamContract.Category.GAME -> CorusTvMode.GAMES
        else -> CorusTvMode.APPS
    }

    fun modeFor(type: TopChartsContract.Type): CorusTvMode = when (type) {
        TopChartsContract.Type.GAME -> CorusTvMode.GAMES
        else -> CorusTvMode.APPS
    }

    /** Artwork ordered like Play's TV surfaces: banner/feature art, then TV screenshot. */
    fun primaryArtwork(app: App): Artwork? = listOfNotNull(
        app.coverArtwork.takeIf { it.hasUrl() },
        app.videoArtwork.takeIf { it.hasUrl() },
        app.screenshots.firstOrNull { it.isLandscape() && it.hasUrl() },
        app.screenshots.firstOrNull { it.hasUrl() },
        app.categoryArtwork.takeIf { it.hasUrl() }
    ).firstOrNull()

    /** TV card/hero thumbnail. Square launcher icons are only a last-resort fallback. */
    fun thumbnailUrl(app: App): String? = primaryArtwork(app)?.url
        ?.let { variantUrl(it, 960) }
        ?: app.iconArtwork.url.takeIf { it.isNotBlank() }

    fun heroUrl(app: App): String? = primaryArtwork(app)?.url
        ?.let { variantUrl(it, 1280) }
        ?: app.screenshots.firstOrNull()?.url?.let { variantUrl(it, 1280) }

    private fun Artwork.hasUrl(): Boolean = url.isNotBlank()

    private fun Artwork.isLandscape(): Boolean = when {
        width > 0 && height > 0 -> width >= height
        else -> true // Play artwork without dimensions is treated as landscape-safe.
    }

    private fun variantUrl(url: String, width: Int): String {
        if (!url.startsWith("http", ignoreCase = true) || url.contains("=")) return url
        return "$url=rw-w$width-v1-e15"
    }
}
