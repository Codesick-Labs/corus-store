/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.mapper

import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Artwork
import com.aurora.gplayapi.data.models.PlayFile
import com.aurora.store.data.model.GitHubApp
import com.aurora.store.data.model.GitHubDefaults

/** Converts a curated GitHub Release entry into the existing one-tap [App] pipeline. */
object GitHubAppMapper {

    fun toApp(entry: GitHubApp): App = App(
        packageName = entry.packageName,
        displayName = entry.displayName,
        shortDescription = entry.summary,
        description = readmeDescription(entry),
        developerName = entry.developerName,
        developerWebsite = entry.sourceUrl.ifBlank { entry.websiteUrl },
        versionCode = entry.versionCode,
        versionName = entry.versionName,
        size = entry.size,
        iconArtwork = Artwork(url = entry.logoUrl.ifBlank { entry.iconUrl }),
        coverArtwork = Artwork(
            url = entry.heroUrl.ifBlank { entry.screenshots.firstOrNull().orEmpty() }
        ),
        screenshots = entry.screenshots.map { url -> Artwork(url = url) }.toMutableList(),
        changes = entry.changelog,
        fileList = mutableListOf(
            PlayFile(
                name = entry.assetName.ifBlank { entry.apkUrl.substringAfterLast('/') },
                url = entry.apkUrl,
                size = entry.size,
                sha256 = entry.sha256
            )
        ),
        categoryName = listOfNotNull(
            GitHubDefaults.SOURCE_LABEL,
            entry.categories.firstOrNull()
        ).joinToString("  •  "),
        isFree = true,
        containsAds = false,
        offerType = 0,
        targetSdk = entry.targetSdk,
        updatedOn = "",
        inPlayStore = false,
        isInstalled = false
    )

    /** Keeps the full README context available to the "More" pane, not just the short card. */
    private fun readmeDescription(entry: GitHubApp): String = buildString {
        append("<p>${escape(entry.description)}</p>")
        if (entry.readmeHighlights.isNotEmpty()) {
            append("<p><b>From the README</b></p>")
            entry.readmeHighlights.forEach { highlight ->
                append("• ${escape(highlight)}<br>")
            }
        }
        if (entry.sourceUrl.isNotBlank()) {
            append("<p>Source: ${escape(entry.sourceUrl)}</p>")
        }
    }

    private fun escape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}
