/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.preview

import android.Manifest
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Artwork
import com.aurora.gplayapi.data.models.Rating
import com.aurora.gplayapi.data.models.details.TestingProgram

/**
 * Preview provider for composables working with [App].
 *
 * Uses an original fictional listing so Compose previews never show
 * third-party brand marks or real catalog content.
 */
class AppPreviewProvider : PreviewParameterProvider<App> {
    companion object {
        private const val CHANGELOG = """
            • Faster TV navigation<br>
            • Improved download stability<br>
            • Smaller layout refinements<br>
            • Minor bug fixes and improvements
        """

        private const val DESCRIPTION = """
            <p>Corus Sample is a fictional TV utility used for layout previews. It demonstrates
            how catalog content appears in the Corus Store interface without using any real
            product name, logo, or branded artwork.</p>

            <p><strong>Features:</strong></p>

            <p>• TV-first navigation<br>
            • Large readable typography<br>
            • D-pad friendly controls<br>
            • Blue, white, black and grey visual language</p>
        """
    }

    override val values: Sequence<App>
        get() = sequenceOf(
            App(
                packageName = "com.corus.sample",
                displayName = "Corus Sample",
                developerName = "Corus Labs",
                versionCode = 12L,
                versionName = "1.2.0",
                shortDescription = "A fictional TV layout preview",
                changes = CHANGELOG,
                description = DESCRIPTION,
                isFree = true,
                containsAds = false,
                isInstalled = true,
                size = 7431013,
                updatedOn = "Mar 17, 2026",
                labeledRating = "4.3",
                installs = 1000000,
                developerEmail = "support@example.com",
                developerWebsite = "https://example.com/corus-store/sample",
                developerAddress = "Sample Address, India",
                screenshots = MutableList(5) { Artwork(url = "$it") },
                testingProgram = TestingProgram(
                    isAvailable = true,
                    isSubscribed = false
                ),
                rating = Rating(
                    fiveStar = 201458,
                    fourStar = 313829,
                    threeStar = 204581,
                    twoStar = 18374,
                    oneStar = 9638,
                    average = 4.4F,
                    abbreviatedLabel = "1 M"
                ),
                permissions = mutableListOf(
                    Manifest.permission.INTERNET,
                    Manifest.permission.ACCESS_NETWORK_STATE
                ),
                privacyPolicyUrl = "https://example.com/corus-store/privacy"
            )
        )
}
