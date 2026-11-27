/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.tv

/**
 * Allowlist and text cleanup for the GitHub Releases source.
 *
 * Only packages explicitly chosen by Corus are exposed. Remote catalogs cannot introduce new
 * packages, and vendor/platform wording is stripped from all user-visible copy.
 */
object GitHubTvCatalogPolicy {

    private val CURATED_PACKAGES = setOf(
        "io.gh.reisxd.tizentube.cobalt",
        "com.music.bitchord.tv",
        "app.couchtv.launcher",
        "com.github.damontecres.wholphin",
        "com.flex.elefin",
        "com.raulshma.jellyplay.tv",
        "org.jellyfin.androidtv.debug",
        "dev.plume",
        "tv.lounge.launcher"
    )

    private val BRAND_REPLACEMENTS = listOf(
        "Google Play" to "app stores",
        "Google TV" to "TV",
        "Android TV" to "TV"
    )

    private val HTML_TAG = Regex("<[^>]+>")

    fun isCurated(packageName: String): Boolean = packageName in CURATED_PACKAGES

    fun displayName(packageName: String, rawName: String): String =
        sanitize(rawName).ifBlank { packageName }

    fun summary(rawSummary: String): String = sanitize(stripHtml(rawSummary))

    fun description(rawDescription: String): String = sanitize(rawDescription)

    fun developerName(rawDeveloper: String): String =
        sanitize(rawDeveloper).ifBlank { "GitHub community" }

    /** Only HTTPS artwork is accepted; blank values fall back to the seed icon. */
    fun imageUrl(rawUrl: String): String =
        rawUrl.trim().takeIf { it.startsWith("https://") }.orEmpty()

    fun highlights(rawHighlights: List<String>): List<String> = rawHighlights
        .map { sanitize(stripHtml(it)) }
        .filter { it.isNotBlank() }

    /** Changelog uses a small HTML subset (<br>, <b>) already supported by details cards. */
    fun changelog(rawChangelog: String): String = sanitize(rawChangelog.trim())

    private fun sanitize(text: String): String {
        var result = text.trim()
        BRAND_REPLACEMENTS.forEach { (from, to) ->
            result = result.replace(from, to, ignoreCase = true)
        }
        return result
    }

    private fun stripHtml(text: String): String = HTML_TAG.replace(text, " ")
}
