/*
 * Corus Store TV frontend — Play-style app details sections.
 *
 * Information architecture and visual language follow the Google Play app
 * details experience for Android TV (large identity hero, screenshot rail,
 * "What's new", "About this app", ratings, app info, developer), with all
 * Google/Play branding removed. Corus blue/white/black/grey tokens only.
 */

package com.aurora.store.compose.ui.details.composable

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Rating
import com.aurora.gplayapi.data.models.Review
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusTvCatalog
import com.aurora.store.compose.composable.Info
import com.aurora.store.compose.composable.app.AnimatedAppIcon
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.composable.details.RatingListItem
import com.aurora.store.compose.composable.details.ReviewListItem
import com.aurora.store.compose.theme.CorusPalette
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.model.AppState
import com.aurora.store.data.tv.CorusTvEligibility
import com.aurora.store.util.CommonUtil

/** Play-TV detail metrics: larger cards, tighter rhythm than the Corus source. */
object PlayDetailsTokens {
    val CardRadius = CorusRadius.LG
    val CardPadding = CorusSpace.GutterLG
    val SectionGap = CorusSpace.GutterMD
    val HeroMinHeight = 400.dp
    val AppIconSize = 88.dp
}

/**
 * Play-TV style identity banner: edge-to-edge artwork under a dark scrim, with
 * the app icon, title, developer, rating metadata and actions anchored to the
 * lower-left. No CorusInstall dialog and no Play branding.
 */
@Composable
fun PlayDetailsHero(
    app: App,
    isFDroidSource: Boolean,
    state: AppState = AppState.Unavailable,
    sourceLabel: String = "",
    modifier: Modifier = Modifier,
    onDeveloperClick: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    val context = LocalContext.current
    val previewUrl = CorusTvCatalog.heroUrl(app)
        ?: app.screenshots.firstOrNull()?.url

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = PlayDetailsTokens.HeroMinHeight)
            .clip(RoundedCornerShape(PlayDetailsTokens.CardRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        var artworkFailed by remember(previewUrl) { mutableStateOf(false) }
        if (!previewUrl.isNullOrBlank() && !artworkFailed) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(previewUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
                onError = { artworkFailed = true }
            )
        }

        // Play TV keeps text legible with a bottom-up scrim rather than a solid panel.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.48f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .padding(CorusSpace.GutterXL),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                AnimatedAppIcon(
                    modifier = Modifier.size(PlayDetailsTokens.AppIconSize),
                    iconUrl = app.iconArtwork.url,
                    progress = state.progress(),
                    inProgress = state.inProgress(),
                    fallbackText = app.displayName
                )

                Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)) {
                    if (sourceLabel.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(CorusRadius.SM)
                                )
                                .padding(
                                    horizontal = CorusSpace.GutterSM,
                                    vertical = CorusSpace.GutterXS
                                )
                        ) {
                            Text(
                                text = sourceLabel,
                                style = CorusType.LabelSm,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Text(
                        text = app.displayName,
                        style = CorusType.DisplayLg,
                        color = CorusPalette.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    DeveloperLine(
                        developer = app.developerName,
                        enabled = onDeveloperClick != null,
                        onClick = onDeveloperClick ?: {}
                    )
                }
            }

            Text(
                text = playHeroMetadata(app, isFDroidSource, state, sourceLabel),
                style = CorusType.BodyLg,
                color = CorusPalette.PaleBlue,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            actions()
        }
    }
}

@Composable
private fun DeveloperLine(developer: String, enabled: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .corusFocusSurface(
                focused = focused && enabled,
                shape = RoundedCornerShape(CorusRadius.SM),
                containerColor = Color.Transparent
            )
            .corusTvClickable(enabled = enabled, onClick = onClick)
            .focusable(enabled = enabled)
            .onFocusChanged { focused = it.isFocused }
            .padding(vertical = CorusSpace.GutterXS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
    ) {
        Text(
            text = developer.ifBlank { stringResource(R.string.status_unavailable) },
            style = CorusType.TitleMd,
            color = CorusPalette.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (enabled) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_forward),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = CorusPalette.PaleBlue
            )
        }
    }
}

@Composable
private fun playHeroMetadata(
    app: App,
    isFDroidSource: Boolean,
    state: AppState = AppState.Unavailable,
    sourceLabel: String = ""
): String {
    val unavailable = stringResource(R.string.status_unavailable)
    when (state) {
        is AppState.Downloading -> {
            if (state.speed <= 0L) return stringResource(R.string.status_downloading)
            return listOf(
                stringResource(R.string.status_downloading),
                "${Formatter.formatShortFileSize(LocalContext.current, state.speed)}/s",
                CommonUtil.getETAString(LocalContext.current, state.timeRemaining)
            ).joinToString("  •  ")
        }

        is AppState.Installing -> return stringResource(R.string.action_installing)
        is AppState.Queued -> return stringResource(R.string.status_queued)
        is AppState.Purchasing,
        is AppState.Verifying -> return stringResource(R.string.preparing_to_install)

        else -> Unit
    }
    if (isFDroidSource) {
        val size = app.size.takeIf { it > 0 }
            ?.let { CommonUtil.addSiPrefix(it) }
        return listOfNotNull(
            sourceLabel.ifBlank { stringResource(R.string.corus_source_fdroid) },
            app.versionName.ifBlank { unavailable },
            size,
            app.updatedOn.takeIf { it.isNotBlank() },
            stringResource(R.string.corus_tv_optimized)
        ).joinToString("  •  ")
    }
    val reviews = with(app.rating) {
        oneStar + twoStar + threeStar + fourStar + fiveStar
    }
    val rating = app.labeledRating.takeIf { it.isNotBlank() && it != "0.0" }
        ?.let { "$it ★" } ?: unavailable
    val size = if (app.size > 0) {
        CommonUtil.addSiPrefix(app.size)
    } else {
        app.downloadString.ifBlank { unavailable }
    }
    val contentRating = app.contentRating.title
        .replaceFirst(Regex("^Rated for\\s+", RegexOption.IGNORE_CASE), "")
        .ifBlank { unavailable }
    return listOf(
        rating,
        stringResource(R.string.details_reviews_count, reviews),
        size,
        contentRating
    ).joinToString("  •  ")
}

/** Play-TV section heading with an optional D-pad friendly text action. */
@Composable
fun PlaySectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CorusSpace.PageMargin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = CorusType.HeadlineMd,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (actionLabel != null) {
            Box(
                modifier = Modifier
                    .corusFocusSurface(
                        focused = focused,
                        shape = RoundedCornerShape(CorusRadius.SM),
                        containerColor = Color.Transparent
                    )
                    .corusTvClickable(onClick = onAction)
                    .focusable()
                    .onFocusChanged { focused = it.isFocused }
                    .padding(
                        horizontal = CorusSpace.GutterSM,
                        vertical = CorusSpace.GutterXS
                    )
            ) {
                Text(
                    text = actionLabel,
                    style = CorusType.LabelLg,
                    color = CorusPalette.PaleBlue,
                    maxLines = 1
                )
            }
        }
    }
}

/** Shared Play-TV card surface. */
@Composable
fun PlaySectionCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CorusSpace.PageMargin)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(PlayDetailsTokens.CardRadius)
            )
            .padding(PlayDetailsTokens.CardPadding),
        verticalArrangement = Arrangement.spacedBy(PlayDetailsTokens.SectionGap)
    ) {
        content()
    }
}

/** "About this app" card with a short description and an optional read-more action. */
@Composable
fun PlayAboutCard(
    description: String,
    modifier: Modifier = Modifier,
    onReadMore: (() -> Unit)? = null
) {
    PlaySectionTitle(
        title = stringResource(R.string.details_about_app),
        actionLabel = if (onReadMore != null) stringResource(R.string.corus_open_details) else null,
        onAction = onReadMore ?: {}
    )
    PlaySectionCard(modifier = modifier) {
        Text(
            text = description.ifBlank { stringResource(R.string.status_unavailable) },
            style = CorusType.BodyLg,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Curated README highlights for a direct-source app, kept separate from store copy. */
@Composable
fun PlayReadmeCard(highlights: List<String>, modifier: Modifier = Modifier) {
    if (highlights.isEmpty()) return
    PlaySectionTitle(title = stringResource(R.string.details_readme_highlights))
    PlaySectionCard(modifier = modifier) {
        highlights.forEach { highlight ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                Text(
                    text = "•",
                    style = CorusType.BodyMd,
                    color = CorusPalette.PaleBlue
                )
                Text(
                    text = highlight,
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/** Provenance and verification for a GitHub Release, without Play trust claims. */
@Composable
fun GitHubSourceCard(app: App, modifier: Modifier = Modifier) {
    val info = app.appInfo.appInfoMap
    val source = info["Source"] ?: stringResource(R.string.corus_source_github)
    val verification = info["Verification"].orEmpty()
    val checksum = info["APK SHA-256"].orEmpty()
    if (verification.isBlank() && checksum.isBlank()) return

    Column(
        modifier = modifier.padding(horizontal = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        PlaySectionTitle(title = stringResource(R.string.corus_source_and_verification))
        Info(
            title = AnnotatedString(text = stringResource(R.string.corus_source_github)),
            description = AnnotatedString(text = source)
        )
        if (verification.isNotBlank()) {
            Info(
                title = AnnotatedString(text = stringResource(R.string.corus_verification_label)),
                description = AnnotatedString(text = verification)
            )
        }
        if (checksum.isNotBlank()) {
            Info(
                title = AnnotatedString(text = stringResource(R.string.corus_checksum_label)),
                description = AnnotatedString(text = checksum)
            )
        }
        info["Signer SHA-256"]?.takeIf { it.isNotBlank() }?.let { signer ->
            Info(
                title = AnnotatedString(text = stringResource(R.string.corus_signer_label)),
                description = AnnotatedString(text = signer)
            )
        }
        info["Release tag"]?.takeIf { it.isNotBlank() }?.let { release ->
            Info(
                title = AnnotatedString(text = stringResource(R.string.corus_release_tag_label)),
                description = AnnotatedString(text = release)
            )
        }
        info["License"]?.takeIf { it.isNotBlank() }?.let { license ->
            Info(
                title = AnnotatedString(text = stringResource(R.string.corus_license_label)),
                description = AnnotatedString(text = license)
            )
        }
    }
}

/** "What's new" card, matching Play TV's changelog presentation. */
@Composable
fun PlayWhatsNewCard(changes: String, versionName: String, modifier: Modifier = Modifier) {
    PlaySectionTitle(title = stringResource(R.string.details_whats_new))
    PlaySectionCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = versionName.ifBlank { stringResource(R.string.status_unavailable) },
                style = CorusType.LabelSm,
                color = CorusPalette.PaleBlue
            )
        }
        Text(
            text = if (changes.isBlank()) {
                AnnotatedString(stringResource(R.string.details_changelog_unavailable))
            } else {
                AnnotatedString.fromHtml(htmlString = changes)
            },
            style = CorusType.BodyMd,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 8,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Play-TV ratings card: large score, star histogram, and full review snippets. */
@Composable
fun PlayRatingsCard(
    rating: Rating,
    featuredReviews: List<Review>,
    modifier: Modifier = Modifier,
    onViewAll: () -> Unit = {}
) {
    val stars = listOf(
        rating.oneStar,
        rating.twoStar,
        rating.threeStar,
        rating.fourStar,
        rating.fiveStar
    )
    val totalRatings = stars.sum()
    if (totalRatings <= 0 && featuredReviews.isEmpty()) return

    PlaySectionTitle(
        title = stringResource(R.string.details_ratings),
        actionLabel = stringResource(R.string.corus_open_details),
        onAction = onViewAll
    )
    PlaySectionCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterXL),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
            ) {
                Text(
                    text = String.format(java.util.Locale.getDefault(), "%.1f", rating.average),
                    style = CorusType.DisplayLg,
                    color = CorusPalette.PaleBlue,
                    maxLines = 1
                )
                Text(
                    text = stringResource(R.string.details_ratings),
                    style = CorusType.LabelSm,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            if (totalRatings > 0) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
                ) {
                    for (index in stars.indices.reversed()) {
                        RatingListItem(
                            label = (index + 1).toString(),
                            rating = stars[index].toFloat() / totalRatings.toFloat()
                        )
                    }
                }
            }
        }

        // Play TV shows the review text in full (no clipping) when no breakdown exists.
        featuredReviews.take(2).forEach { review ->
            ReviewListItem(review = review)
        }
    }
}

/** "App info" card: version, size, content rating and TV compatibility rows. */
@Composable
fun PlayAppInfoCard(
    app: App,
    isFDroidSource: Boolean,
    sourceLabel: String = "",
    modifier: Modifier = Modifier,
    onPermissions: (() -> Unit)? = null,
    permissionSubtitle: String? = null
) {
    val unavailable = stringResource(R.string.status_unavailable)
    val size = if (app.size > 0) {
        CommonUtil.addSiPrefix(app.size)
    } else {
        app.downloadString.ifBlank { unavailable }
    }
    val contentRating = app.contentRating.title.ifBlank { unavailable }
    val tvSupport = if (isFDroidSource) {
        stringResource(R.string.corus_tv_optimized)
    } else {
        val eligibility = CorusTvCatalog.eligibility(app)
        stringResource(
            when {
                eligibility.reason == CorusTvEligibility.LIKELY_TV_CATEGORY ->
                    R.string.corus_tv_signals_likely
                eligibility.supported -> R.string.corus_tv_signals_found
                else -> R.string.corus_tv_signals_missing
            }
        )
    }

    PlaySectionTitle(title = stringResource(R.string.details_tv_compatibility))
    PlaySectionCard(modifier = modifier) {
        PlayInfoRow(
            label = stringResource(R.string.corus_version_label),
            value = app.versionName.ifBlank { unavailable }
        )
        PlayInfoRow(label = stringResource(R.string.corus_size_label), value = size)
        if (!isFDroidSource) {
            PlayInfoRow(
                label = stringResource(R.string.details_more_content_rating),
                value = contentRating
            )
        } else {
            PlayInfoRow(
                label = sourceLabel.ifBlank { stringResource(R.string.corus_source_fdroid) },
                value = stringResource(R.string.corus_tv_optimized)
            )
        }
        PlayInfoRow(
            label = stringResource(R.string.details_tv_compatibility),
            value = tvSupport
        )
        if (onPermissions != null && permissionSubtitle != null) {
            PlayInfoActionRow(
                label = stringResource(R.string.details_permission),
                value = permissionSubtitle,
                onClick = onPermissions
            )
        }
    }
}

@Composable
private fun PlayInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = CorusType.BodyMd,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = CorusType.TitleMd,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.4f)
        )
    }
}

@Composable
private fun PlayInfoActionRow(label: String, value: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.SM),
                containerColor = Color.Transparent
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(vertical = CorusSpace.GutterXS),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = CorusType.BodyMd,
            color = CorusPalette.PaleBlue,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = CorusType.TitleMd,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.4f)
        )
    }
}

/** Small divider used between hero metadata clusters. */
@Composable
private fun PlayDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(20.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}
