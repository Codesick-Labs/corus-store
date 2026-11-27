/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.mapper

import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Artwork
import com.aurora.gplayapi.data.models.PlayFile
import com.aurora.store.data.model.FDroidApp
import com.aurora.store.data.model.FDroidDefaults

/**
 * Converts a curated F-Droid entry into Corus's existing [App] model.
 *
 * The populated [PlayFile] is important: [com.aurora.store.data.work.DownloadWorker] skips the
 * Play purchase call whenever the file list is already present, so this flows through the same
 * one-tap download, SHA-256 verification and install pipeline as a Play app.
 */
object FDroidAppMapper {

    fun toApp(entry: FDroidApp): App = App(
        packageName = entry.packageName,
        displayName = entry.displayName,
        shortDescription = entry.summary,
        description = entry.description,
        developerName = entry.developerName,
        developerWebsite = entry.sourceUrl.ifBlank { entry.websiteUrl },
        versionCode = entry.versionCode,
        versionName = entry.versionName,
        size = entry.size,
        iconArtwork = Artwork(url = entry.iconUrl),
        fileList = mutableListOf(
            PlayFile(
                name = entry.apkUrl.substringAfterLast('/'),
                url = entry.apkUrl,
                size = entry.size,
                sha256 = entry.sha256
            )
        ),
        categoryName = listOfNotNull(
            FDroidDefaults.SOURCE_LABEL,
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
}
