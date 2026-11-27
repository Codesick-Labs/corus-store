/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.tv

/**
 * Phase 1 curation for F-Droid on TV.
 *
 * The official index contains thousands of phone-first packages. Corus only exposes a small,
 * hand-checked set that is useful with a remote or gamepad. Anti-features that are unsafe or
 * inappropriate for a TV storefront are rejected even when a package is allow-listed.
 */
object FDroidTvCatalogPolicy {

    private val CURATED_PACKAGES = setOf(
        // TV-first media clients
        "app.smarttube.fdroid",
        "org.jellyfin.androidtv",
        "ar.kevinroberts.nicotind.tv",
        "net.asksakis.massdroidv2.tv",
        "nl.neerdael.projectmtv",
        "com.mskd.flux",
        "com.alexcantini.blockstv",

        // General media players
        "org.videolan.vlc",
        "com.brouken.player",
        "org.schabi.newpipe",
        "ch.blinkenlights.android.vanilla",
        "code.name.monkey.retromusic",
        "org.juanro.feedtv",
        "com.weenas.castbay",

        // TV utilities
        "app.fluffy",
        "com.luncher.launcher",
        "com.tvlauncher",
        "com.amaze.filemanager",
        "nl.asymmetrics.droidshows",
        "com.redcoracle.episodes"
    )

    private val NAME_OVERRIDES = mapOf(
        "org.jellyfin.androidtv" to "Jellyfin TV",
        "app.smarttube.fdroid" to "SmartTube"
    )

    private val BLOCKED_ANTI_FEATURES = setOf(
        "KnownVirus",
        "Malware",
        "NSFW",
        "UpstreamNonFree"
    )

    private val BRAND_REPLACEMENTS = listOf(
        "Google Play" to "app stores",
        "Google TV" to "TV",
        "Android TV" to "TV"
    )

    private val HTML_TAG = Regex("<[^>]+>")

    fun isCurated(packageName: String): Boolean = packageName in CURATED_PACKAGES

    fun isAllowed(packageName: String, antiFeatures: Collection<String>): Boolean =
        isCurated(packageName) && antiFeatures.none { it in BLOCKED_ANTI_FEATURES }

    fun isGame(categories: Collection<String>): Boolean =
        categories.any { it.contains("game", ignoreCase = true) }

    fun displayName(packageName: String, rawName: String): String =
        NAME_OVERRIDES[packageName] ?: sanitize(rawName).ifBlank { packageName }

    fun summary(rawSummary: String): String = sanitize(stripHtml(rawSummary))

    fun description(rawDescription: String): String = sanitize(rawDescription)

    fun developerName(rawDeveloper: String): String =
        sanitize(rawDeveloper).ifBlank { "F-Droid community" }

    private fun sanitize(text: String): String {
        var result = text.trim()
        BRAND_REPLACEMENTS.forEach { (from, to) ->
            result = result.replace(from, to, ignoreCase = true)
        }
        return result
    }

    private fun stripHtml(text: String): String = HTML_TAG.replace(text, " ")
}
