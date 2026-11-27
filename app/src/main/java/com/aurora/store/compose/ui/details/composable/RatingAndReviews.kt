/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.tooling.preview.datasource.LoremIpsum
import com.aurora.extensions.isWindowCompact
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Rating
import com.aurora.gplayapi.data.models.Review
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusSectionWithAction
import com.aurora.store.compose.composable.details.RatingListItem
import com.aurora.store.compose.composable.details.ReviewListItem
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

/**
 * Corus rating breakdown with featured reviews.
 * @param rating Rating of the app
 * @param featuredReviews Featured app reviews
 * @param onNavigateToDetailsReview Callback when the user navigates
 * @param windowAdaptiveInfo Adaptive window information
 */
@Composable
fun RatingAndReviews(
    rating: Rating,
    featuredReviews: List<Review> = emptyList(),
    onNavigateToDetailsReview: () -> Unit = {},
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2()
) {
    val stars = listOf(
        rating.oneStar,
        rating.twoStar,
        rating.threeStar,
        rating.fourStar,
        rating.fiveStar
    )
    val totalRatings = stars.sum()
    val hasBreakdown = totalRatings > 0
    val hasReviews = featuredReviews.isNotEmpty()
    if (!hasBreakdown && !hasReviews) return

    val avgRating = when {
        windowAdaptiveInfo.isWindowCompact -> {
            String.format(LocalLocale.current.platformLocale, "%.1f", rating.average)
        }

        else -> {
            String.format(LocalLocale.current.platformLocale, "%.1f / 5.0", rating.average)
        }
    }

    CorusSectionWithAction(
        title = stringResource(R.string.details_ratings),
        actionLabel = stringResource(R.string.corus_open_details),
        onAction = onNavigateToDetailsReview
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CorusSpace.PageMargin),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterXL)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
                ) {
                    Text(
                        text = avgRating,
                        maxLines = 1,
                        style = CorusType.DisplayLg,
                        color = MaterialTheme.colorScheme.primary,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = rating.abbreviatedLabel.ifBlank {
                            stringResource(R.string.details_ratings)
                        },
                        maxLines = 1,
                        style = CorusType.LabelSm,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasBreakdown) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
                    ) {
                        // Iterate by index: equal star counts must still get their own label.
                        for (index in stars.indices.reversed()) {
                            RatingListItem(
                                label = (index + 1).toString(),
                                rating = stars[index].toFloat() / totalRatings.toFloat()
                            )
                        }
                    }
                }
            }

            if (hasReviews) {
                val pagerState = rememberPagerState { featuredReviews.size }
                HorizontalPager(
                    state = pagerState,
                    pageSpacing = CorusSpace.GutterMD
                ) { page ->
                    // ReviewListItem owns its surface and padding; avoid clipping its text.
                    ReviewListItem(review = featuredReviews[page])
                }
            }
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun RatingAndReviewsPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    val reviews = List(3) {
        Review(
            userName = "Rahul Kumar Patel",
            timeStamp = 1745750879,
            rating = 4,
            comment = LoremIpsum(40).values.first()
        )
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        RatingAndReviews(rating = app.rating, featuredReviews = reviews)
    }
}
