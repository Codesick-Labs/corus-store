/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.mapper

import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Artwork
import com.aurora.gplayapi.data.models.ContentRating
import com.aurora.gplayapi.data.models.PlayFile
import com.aurora.gplayapi.data.models.details.AppInfo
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
        appInfo = AppInfo(sourceInfo(entry)),
        contentRating = ContentRating(title = "Not rated"),
        isFree = true,
        containsAds = false,
        offerType = 0,
        targetSdk = entry.targetSdk,
        updatedOn = entry.releaseDate,
        inPlayStore = false,
        isInstalled = false
    )

    /** Corus-specific provenance, shown in the More pane without borrowing Play fields. */
    private fun sourceInfo(entry: GitHubApp): Map<String, String> = linkedMapOf<String, String>()
        .apply {
            put("Source", GitHubDefaults.SOURCE_LABEL)
            if (entry.repository.isNotBlank()) put("Repository", entry.repository)
            if (entry.releaseTag.isNotBlank()) put("Release tag", entry.releaseTag)
            if (entry.license.isNotBlank()) put("License", entry.license)
            if (entry.sha256.isNotBlank()) put("APK SHA-256", entry.sha256)
            if (entry.signerSha256.isNotBlank()) {
                put("Signer SHA-256", entry.signerSha256)
                put(
                    "Verification",
                    "SHA-256 and developer signature pinned by Corus catalog"
                )
            } else {
                put("Verification", "SHA-256 pinned by Corus catalog")
            }
        }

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
        if (entry.releaseTag.isNotBlank()) {
            append("<p>Release: ${escape(entry.releaseTag)}</p>")
        }
        if (entry.license.isNotBlank()) {
            append("<p>License: ${escape(entry.license)}</p>")
        }
    }

    private fun escape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}
