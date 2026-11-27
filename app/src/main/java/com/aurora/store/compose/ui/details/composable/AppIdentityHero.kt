/*
 * Corus Store TV frontend — Corus app identity and preview hero.
 */

package com.aurora.store.compose.ui.details.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusTvCatalog
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.data.model.AppState
import com.aurora.store.util.CommonUtil

/**
 * Corus rounded-xl surface-container-low hero with the app identity,
 * attribute strip, primary/secondary actions and 16:9 preview art.
 */
@Composable
fun AppIdentityHero(
    app: App,
    state: AppState,
    modifier: Modifier = Modifier,
    isFDroidSource: Boolean = false,
    onNavigateToDetailsDevProfile: ((developerName: String) -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    val context = LocalContext.current
    val previewUrl = CorusTvCatalog.heroUrl(app)
        ?: app.screenshots.firstOrNull()?.url

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 420.dp)
            .clip(RoundedCornerShape(CorusRadius.XL))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        if (!previewUrl.isNullOrBlank()) {
            var previewFailed by remember(previewUrl) { mutableStateOf(false) }
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(previewUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
                onError = { previewFailed = true }
            )
            if (previewFailed && app.iconArtwork.url.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(app.iconArtwork.url)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = CorusSpace.GutterXL)
                        .width(240.dp)
                        .height(240.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0f to MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 1f),
                        0.42f to MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.98f),
                        0.62f to MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.35f),
                        0.82f to Color.Transparent
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .padding(CorusSpace.GutterXL),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
        ) {
            Details(
                app = app,
                state = state,
                onNavigateToDetailsDevProfile = onNavigateToDetailsDevProfile
            )
            DetailsAttributeStrip(app = app, isFDroidSource = isFDroidSource)
            actions()
        }
    }
}

/** Corus key-attribute strip: label-sm over title-lg with hairline dividers. */
@Composable
private fun DetailsAttributeStrip(app: App, isFDroidSource: Boolean = false) {
    val rating = app.labeledRating.takeIf { it.isNotBlank() && it != "0.0" }
        ?.let { "$it★" }
        ?: stringResource(R.string.status_unavailable)
    val reviews = with(app.rating) {
        oneStar + twoStar + threeStar + fourStar + fiveStar
    }
    val size = if (app.size > 0) {
        CommonUtil.addSiPrefix(app.size)
    } else {
        app.downloadString.ifBlank { stringResource(R.string.status_unavailable) }
    }
    val contentRating = app.contentRating.title.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.status_unavailable)
    val compactContentRating = contentRating.replaceFirst(
        Regex("^Rated for\\s+", RegexOption.IGNORE_CASE),
        ""
    )
    val tvEligibility = CorusTvCatalog.eligibility(app)
    val firstLabel = if (isFDroidSource) {
        stringResource(R.string.corus_source_fdroid)
    } else {
        stringResource(R.string.details_reviews_count, reviews)
    }
    val firstValue = if (isFDroidSource) {
        stringResource(R.string.corus_tv_optimized)
    } else {
        rating
    }
    val thirdLabel = if (isFDroidSource) {
        stringResource(R.string.corus_version_label)
    } else {
        stringResource(R.string.details_more_content_rating)
    }
    val thirdValue = if (isFDroidSource) {
        app.versionName.ifBlank { stringResource(R.string.status_unavailable) }
    } else {
        compactContentRating
    }
    val tvSupportLabel = if (isFDroidSource) {
        stringResource(R.string.corus_tv_optimized)
    } else {
        stringResource(
            when {
                tvEligibility.reason ==
                    com.aurora.store.data.tv.CorusTvEligibility.LIKELY_TV_CATEGORY ->
                    R.string.corus_tv_signals_likely
                tvEligibility.supported -> R.string.corus_tv_signals_found
                else -> R.string.corus_tv_signals_missing
            }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
                shape = RoundedCornerShape(CorusRadius.LG)
            )
            .padding(horizontal = CorusSpace.GutterMD, vertical = CorusSpace.GutterSM),
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CorusValueAttribute(
            label = firstLabel,
            value = firstValue,
            modifier = Modifier.weight(1f)
        )
        AttributeDivider()
        CorusValueAttribute(
            label = stringResource(R.string.corus_size_label),
            value = size,
            modifier = Modifier.weight(1f)
        )
        AttributeDivider()
        CorusValueAttribute(
            label = thirdLabel,
            value = thirdValue,
            modifier = Modifier.weight(1f)
        )
        AttributeDivider()
        CorusValueAttribute(
            label = stringResource(R.string.details_tv_compatibility),
            value = tvSupportLabel,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AttributeDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(32.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}
