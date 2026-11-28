/*
 * Corus Store TV design system.
 *
 * Direct Compose port of the approved Corus HTML/CSS. Layout, spacing, radii,
 * typography and semantic colours follow the Corus source exactly; only the
 * content model is Corus-specific.
 */

package com.aurora.store.compose.composable

import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.store.R
import com.aurora.store.compose.theme.CorusPalette
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

/** Corus dimensions kept as aliases for existing call sites. */
object CorusTv {
    val ScreenPadding = CorusSpace.PageMargin
    // 16 dp top + 44 dp tallest control + 16 dp bottom, matching the unanimated bar.
    val TopBarHeight = 76.dp
    val TabRowHeight = 44.dp
    val SearchHeight = CorusSize.SearchHeight
    val TopSearchHeight = CorusSize.SearchHeight
    val TopSearchWidth = 160.dp
    val HeroHeight = CorusSize.HeroMinHeight
    val FocusBorderWidth = 2.dp
    val FocusScale = 1.05f

    // Compact TV card scale. One source drives grids, streams, search and details.
    val CardWidth = 180.dp
    val CardHeight = 168.dp
    val GridCardMinWidth = 164.dp
    val GridColumns = 5
    val CardRadius = CorusRadius.LG
    val PillRadius = CorusRadius.Full
}

private val FullShape = RoundedCornerShape(CorusRadius.Full)
private val CardShape = RoundedCornerShape(CorusRadius.LG)
private val ImageShape = RoundedCornerShape(CorusRadius.MD)
private val BrandShape = RoundedCornerShape(CorusRadius.MD)

/**
 * The single Corus TV focus treatment: 2 dp ring and 1.05 scale.
 *
 * The ring is drawn explicitly with [drawOutline] instead of [border]. On TV the
 * border modifier is drawn underneath the clipped content layer, which made the
 * ring effectively invisible (the focused chip only brightened slightly). Drawing
 * the outline after the content guarantees the ring is always visible. Focused
 * transparent controls also receive a faint primary tint so the D-pad position
 * is unmistakable without adding a shadow.
 */
@Composable
fun Modifier.corusFocusSurface(
    focused: Boolean,
    shape: Shape,
    containerColor: Color,
    focusColor: Color = CorusPalette.PaleBlue
): Modifier {
    // Most call sites also pass a state-driven `focused` flag, but that observer
    // sits behind the focusable node created by corusTvClickable's clickable(),
    // so it can miss the D-pad focus event. Observe focus here, immediately
    // outside the clickable node, so the ring always tracks the real focus.
    var surfaceFocused by remember { mutableStateOf(false) }
    val showFocus = focused || surfaceFocused

    return this
        .onFocusChanged { surfaceFocused = it.isFocused }
        .graphicsLayer {
            val scale = if (showFocus) CorusTv.FocusScale else 1f
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            if (showFocus) {
                drawOutline(
                    outline = shape.createOutline(size, layoutDirection, this),
                    color = focusColor,
                    style = Stroke(width = CorusTv.FocusBorderWidth.toPx())
                )
            }
        }
        .clip(shape)
        .background(
            if (showFocus && containerColor == Color.Transparent) {
                focusColor.copy(alpha = 0.16f)
            } else {
                containerColor
            }
        )
}

/**
 * Compose's [clickable] handles keyboard Enter, but not Android TV's D-pad centre
 * key (`Key.DirectionCenter`). Handle it explicitly so every focused Corus control
 * responds to the physical remote, exactly like a Leanback widget.
 */
fun Modifier.corusTvClickable(enabled: Boolean = true, onClick: () -> Unit): Modifier = this
    .onKeyEvent { event ->
        val native = event.nativeKeyEvent
        val isDpadSelect = event.key == Key.DirectionCenter ||
            native.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
            native.keyCode == android.view.KeyEvent.KEYCODE_ENTER ||
            native.keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER
        if (enabled && event.type == KeyEventType.KeyDown && isDpadSelect) {
            onClick()
            true
        } else {
            false
        }
    }
    .clickable(enabled = enabled, onClick = onClick)

/** The exact Corus brand mark: 40 dp primary-container tile with a play glyph. */
@Composable
fun CorusBrandMark(modifier: Modifier = Modifier, size: Dp = CorusSize.Brand) {
    val glyphColor = MaterialTheme.colorScheme.onPrimaryContainer
    Box(
        modifier = modifier
            .requiredSize(size)
            .clip(BrandShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.requiredSize(22.dp)) {
            val w = this.size.width
            val h = this.size.height
            drawPath(
                path = Path().apply {
                    moveTo(w * 5f / 24f, h * 4.5f / 24f)
                    lineTo(w * 19f / 24f, h * 12f / 24f)
                    lineTo(w * 5f / 24f, h * 19.5f / 24f)
                    close()
                },
                color = glyphColor
            )
        }
    }
}

/** Corus logo lockup: the supplied transparent PNG with icon and wordmark. */
@Composable
fun CorusBrandLockup(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.corus_navbar_logo),
        contentDescription = stringResource(R.string.app_name),
        modifier = modifier
            .height(CorusSize.Brand)
            .aspectRatio(965f / 568f),
        contentScale = ContentScale.Fit
    )
}

/** A pill navigation item from the Corus primary nav container. */
@Composable
fun CorusTopTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    // Each primary tab gets its own pill container, matching the utility icon circles.
    // There is still no full-width dark bar behind the navbar; selection and focus use
    // text colour and the 2 dp ring.
    val content = if (selected) {
        CorusPalette.PaleBlue
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .height(CorusSize.NavPillHeight)
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = CorusType.LabelLg,
            color = if (focused && !selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                content
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Standard Corus search bar with a 36 dp voice-search action. */
@Composable
fun CorusSearchPill(modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(CorusSize.SearchHeight)
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_round_search),
            contentDescription = stringResource(R.string.action_search),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.requiredSize(20.dp)
        )
        Text(
            text = stringResource(R.string.search_hint),
            style = CorusType.BodyLg,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .requiredSize(36.dp)
                .clip(FullShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_mic),
                contentDescription = stringResource(R.string.title_voice_search),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.requiredSize(20.dp)
            )
        }
    }
}

/** Compact search entry used in the single-row TV shell. */
@Composable
fun CorusTopSearchPill(modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .width(CorusTv.TopSearchWidth)
            .height(CorusSize.SearchHeight)
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_round_search),
            contentDescription = stringResource(R.string.action_search),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.requiredSize(20.dp)
        )
        Text(
            text = stringResource(R.string.action_search),
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Corus account avatar: 32 dp primary-container circle with label text. */
@Composable
fun CorusAvatar(modifier: Modifier = Modifier, label: String = "C", onClick: () -> Unit = {}) {
    var focused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .requiredSize(CorusSize.Avatar)
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = CorusType.LabelSm,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

/** Account pill: avatar plus label, using the Corus surface-container fill. */
@Composable
fun CorusAccountPill(
    modifier: Modifier = Modifier,
    label: String,
    avatarUrl: String? = null,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    var avatarFailed by remember(avatarUrl) { mutableStateOf(false) }

    Row(
        modifier = modifier
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = Color.Transparent
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .requiredSize(CorusSize.Avatar)
                .clip(FullShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            if (!avatarUrl.isNullOrBlank() && !avatarFailed) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(avatarUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onError = { avatarFailed = true }
                )
            } else {
                Text(
                    text = label.firstOrNull()?.uppercase() ?: "?",
                    style = CorusType.LabelSm,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Text(
            text = label,
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** One shared account identity block for the More sheet and Settings screen. */
@Composable
fun CorusAccountIdentity(
    label: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    avatarUrl: String? = null,
    compact: Boolean = false,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    var avatarFailed by remember(avatarUrl) { mutableStateOf(false) }
    val shape = RoundedCornerShape(if (compact) CorusRadius.MD else CorusRadius.XL)
    val avatarSize = if (compact) 56.dp else 64.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = shape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
            .corusTvClickable(onClick = onClick)
            .onFocusChanged { focused = it.isFocused }
            .padding(if (compact) CorusSpace.GutterMD else CorusSpace.GutterXL),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
    ) {
        Box(
            modifier = Modifier
                .requiredSize(avatarSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            if (!avatarUrl.isNullOrBlank() && !avatarFailed) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(avatarUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onError = { avatarFailed = true }
                )
            } else {
                Text(
                    text = label.firstOrNull()?.uppercase() ?: "?",
                    style = if (compact) CorusType.TitleLg else CorusType.HeadlineMd,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            Text(
                text = label,
                style = if (compact) CorusType.TitleMd else CorusType.HeadlineLg,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_arrow_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.requiredSize(24.dp)
        )
    }
}

/** 44 dp circular icon action from the Corus global utility actions. */
@Composable
fun CorusIconAction(
    @DrawableRes iconRes: Int,
    @StringRes labelRes: Int,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    size: Dp = 40.dp,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .requiredSize(size)
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused },
        contentAlignment = Alignment.Center
    ) {
        val icon = @Composable {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = stringResource(labelRes),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.requiredSize(20.dp)
            )
        }
        if (badgeCount > 0) {
            BadgedBox(badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(if (badgeCount > 99) "99+" else badgeCount.toString())
                }
            }) {
                icon()
            }
        } else {
            icon()
        }
    }
}

/**
 * Corus TV shell header: brand, four-pill primary nav, utility icon actions and
 * the account pill.
 *
 * The bar is rendered as the first item of the page's scrollable content: it keeps its
 * own space, scrolls away with the page instead of staying pinned to the screen, and
 * draws no dark fill behind the controls. There is no scroll hide/show animation.
 */
@Composable
fun CorusMainTopBar(
    modifier: Modifier = Modifier,
    labels: List<String> = emptyList(),
    selectedTabIndex: Int = 0,
    updateCount: Int = 0,
    notificationCount: Int = 0,
    accountLabel: String = stringResource(R.string.account_anonymous),
    accountAvatarUrl: String? = null,
    onSearch: () -> Unit = {},
    onDownloads: () -> Unit = {},
    onLibrary: () -> Unit = {},
    onNotifications: () -> Unit = {},
    onMore: () -> Unit = {},
    onTabClick: (Int) -> Unit = {}
) {
    val navLabels = labels.ifEmpty {
        listOf(
            stringResource(R.string.title_home),
            stringResource(R.string.title_apps),
            stringResource(R.string.title_games),
            stringResource(R.string.title_updates)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(CorusTv.TopBarHeight)
    ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = CorusSpace.PageMargin,
                        end = CorusSpace.PageMargin,
                        top = CorusSpace.GutterMD,
                        bottom = CorusSpace.GutterMD
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                CorusBrandLockup()

                Spacer(modifier = Modifier.width(CorusSpace.GutterLG))

                Row(
                    modifier = Modifier.padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
                ) {
                    navLabels.forEachIndexed { index, label ->
                        CorusTopTab(
                            label = label,
                            selected = index == selectedTabIndex,
                            onClick = { onTabClick(index) }
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
                ) {
                    CorusIconAction(
                        iconRes = R.drawable.ic_round_search,
                        labelRes = R.string.action_search,
                        onClick = onSearch
                    )
                    CorusIconAction(
                        iconRes = R.drawable.ic_download_manager,
                        labelRes = R.string.title_download_manager,
                        onClick = onDownloads
                    )
                    CorusIconAction(
                        iconRes = R.drawable.ic_apps,
                        labelRes = R.string.title_library,
                        onClick = onLibrary
                    )
                    CorusIconAction(
                        iconRes = R.drawable.ic_notifications_bell,
                        labelRes = R.string.title_notifications,
                        badgeCount = notificationCount,
                        onClick = onNotifications
                    )
                    CorusAccountPill(
                        label = accountLabel,
                        avatarUrl = accountAvatarUrl,
                        onClick = onMore
                    )
                }
            }
    }
}

/** Corus pill nav row used for secondary catalog tabs. */
@Composable
fun CorusTabRow(
    labels: List<String>,
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    onTabClick: (Int) -> Unit = {},
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CorusSpace.PageMargin),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            labels.forEachIndexed { index, label ->
                CorusTopTab(
                    label = label,
                    selected = index == selectedTabIndex,
                    onClick = { onTabClick(index) }
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        trailingContent?.invoke()
    }
}

/** Corus filter chip: 36 dp high, 16 dp horizontal padding, label-lg. */
@Composable
fun CorusFilterChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showDropdown: Boolean = false,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val container = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainer
        selected -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        selected -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .height(CorusSize.ChipHeight)
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = container
            )
            .corusTvClickable(enabled = enabled, onClick = onClick)
            .focusable(enabled = enabled)
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = CorusSpace.GutterMD),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = content,
                modifier = Modifier.requiredSize(16.dp)
            )
        }
        Text(
            text = label,
            style = CorusType.LabelLg,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (showDropdown) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_drop_down),
                contentDescription = null,
                tint = content,
                modifier = Modifier.requiredSize(16.dp)
            )
        }
    }
}

/** Corus pill button: 44 dp high, 24 dp horizontal padding, label-lg. */
@Composable
fun CorusPillButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val container = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainer
        primary -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        primary -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .height(CorusSize.ButtonHeight)
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = container
            )
            .corusTvClickable(enabled = enabled, onClick = onClick)
            .focusable(enabled = enabled)
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = CorusSpace.GutterLG),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = CorusType.LabelLg,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Corus full-width search field used on catalog and search surfaces. */
@Composable
fun CorusHomeSearchField(
    modifier: Modifier = Modifier,
    placeholder: String,
    onClick: () -> Unit = {}
) = CorusSearchPill(modifier = modifier, onClick = onClick)

/** Corus category chip: 40 dp high, surface-container-high, label-lg. */
@Composable
fun CorusCategoryChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val container = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = container
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = CorusType.LabelLg,
            color = if (focused && !selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                content
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Compact Corus category card from the search/categories screen.
 *
 * Play's category artwork is often a tiny, low-resolution icon, so it is only a
 * soft blurred backdrop. The crisp, label-specific vector and title stay in the
 * foreground. The horizontal layout keeps six categories to a slim two-row band
 * instead of pushing the app grid off the STB screen.
 */
@Composable
fun CorusCategoryTile(
    label: String,
    imageUrl: String? = null,
    @DrawableRes iconRes: Int = R.drawable.ic_apps,
    modifier: Modifier = Modifier,
    subtitle: String = stringResource(R.string.corus_tv_apps),
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    var imageFailed by remember(imageUrl) { mutableStateOf(false) }
    val context = LocalContext.current
    val showArtwork = !imageUrl.isNullOrBlank() && !imageFailed

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(CorusSize.CategoryTileHeight)
            .corusFocusSurface(
                focused = focused,
                shape = CardShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clip(CardShape)
    ) {
        if (showArtwork) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.22f)
                    .blur(18.dp),
                onError = { imageFailed = true }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f),
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = CorusSpace.GutterMD,
                    vertical = CorusSpace.GutterSM
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            Box(
                modifier = Modifier
                    .requiredSize(CorusSize.CategoryTileIconSize)
                    .clip(ImageShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.requiredSize(CorusSize.CategoryTileIcon)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = CorusType.TitleMd,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Exact Corus interactive app card: rounded-lg, p8, aspect-video image, title-md. */
@Composable
fun CorusAppCard(
    title: String,
    subtitle: String,
    iconUrl: String?,
    fallbackIconUrl: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    var artworkFailed by remember(iconUrl) { mutableStateOf(false) }
    val context = LocalContext.current

    Column(
        modifier = modifier
            .corusFocusSurface(
                focused = focused,
                shape = CardShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(CorusSpace.GutterXS),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(ImageShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            if (!iconUrl.isNullOrBlank() && !artworkFailed) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(iconUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onError = { artworkFailed = true }
                )
            }
            if ((iconUrl.isNullOrBlank() || artworkFailed) && !fallbackIconUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(fallbackIconUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(CorusSpace.GutterMD)
                )
            }
        }
        Column(
            modifier = Modifier.padding(
                start = CorusSpace.GutterXS,
                end = CorusSpace.GutterXS,
                bottom = CorusSpace.GutterXS
            ),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            Text(
                text = title,
                style = CorusType.TitleMd,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Corus search/result card with an inline text action. */
@Composable
fun CorusSearchResultCard(
    title: String,
    subtitle: String,
    meta: String,
    iconUrl: String?,
    fallbackIconUrl: String? = null,
    modifier: Modifier = Modifier,
    actionLabel: String = stringResource(R.string.corus_open_details),
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    var artworkFailed by remember(iconUrl) { mutableStateOf(false) }
    val context = LocalContext.current

    Column(
        modifier = modifier
            .corusFocusSurface(
                focused = focused,
                shape = CardShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(CorusSpace.GutterXS),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(ImageShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            if (!iconUrl.isNullOrBlank() && !artworkFailed) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(iconUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onError = { artworkFailed = true }
                )
            }
            if ((iconUrl.isNullOrBlank() || artworkFailed) && !fallbackIconUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(fallbackIconUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(CorusSpace.GutterMD)
                )
            }
        }
        Column(
            modifier = Modifier.padding(
                start = CorusSpace.GutterXS,
                end = CorusSpace.GutterXS,
                bottom = CorusSpace.GutterXS
            ),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            Text(
                text = title,
                style = CorusType.TitleMd,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (meta.isNotBlank() && meta != subtitle) {
                Text(
                    text = meta,
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Exact Corus hero: full-bleed artwork, surface-to-transparent gradient,
 * 32 dp content padding, badge/meta line, display headline, body and pill actions.
 */
@Composable
fun CorusHeroBanner(
    title: String,
    subtitle: String,
    iconUrl: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    badge: String? = null,
    description: String? = null,
    heroImageUrl: String? = null,
    primaryActionLabel: String = stringResource(R.string.action_install),
    secondaryActionLabel: String = stringResource(R.string.corus_open_details),
    onPrimaryClick: () -> Unit = onClick,
    onSecondaryClick: () -> Unit = onClick,
    minHeight: Dp = CorusSize.HeroMinHeight,
    compact: Boolean = false
) {
    var focused by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val shape = RoundedCornerShape(CorusRadius.XL)
    val gradient = Brush.horizontalGradient(
        listOf(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            Color.Transparent
        )
    )
    val compactScrim = Brush.verticalGradient(
        listOf(
            Color.Transparent,
            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        )
    )
    val compactFade = Brush.horizontalGradient(
        listOf(
            Color.Transparent,
            Color.Transparent,
            MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
            MaterialTheme.colorScheme.surface
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .corusFocusSurface(
                focused = focused,
                shape = shape,
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused },
        contentAlignment = Alignment.BottomStart
    ) {
        val image = heroImageUrl ?: iconUrl
        var imageFailed by remember(image) { mutableStateOf(false) }
        val heroModel = image?.takeIf { it.isNotBlank() && !imageFailed }
            ?.let { ImageRequest.Builder(context).data(it).crossfade(true).build() }
        val artworkModifier = if (compact) {
            Modifier
                .fillMaxWidth(0.52f)
                .fillMaxHeight()
        } else {
            Modifier.matchParentSize()
        }
        if (heroModel != null) {
            AsyncImage(
                model = heroModel,
                contentDescription = title,
                contentScale = if (compact) ContentScale.Fit else ContentScale.Crop,
                modifier = artworkModifier,
                onError = { imageFailed = true }
            )
        } else if (!iconUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(iconUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = artworkModifier
            )
        }
        if (compact) {
            Box(modifier = artworkModifier.background(compactScrim))
            Box(modifier = Modifier.matchParentSize().background(compactFade))
        } else {
            Box(modifier = Modifier.matchParentSize().background(gradient))
        }

        Column(
            modifier = Modifier
                .widthIn(max = if (compact) 420.dp else 672.dp)
                .padding(if (compact) CorusSpace.GutterLG else CorusSpace.GutterXL),
            verticalArrangement = Arrangement.spacedBy(
                if (compact) CorusSpace.GutterSM else CorusSpace.GutterMD
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = FullShape
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badge ?: stringResource(R.string.home_editor_choice),
                        style = CorusType.LabelSm,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
                Text(
                    text = subtitle,
                    style = CorusType.LabelSm,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!compact || heroImageUrl.isNullOrBlank()) {
                Text(
                    text = title,
                    style = CorusType.DisplayLg,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!description.isNullOrBlank() && !compact) {
                Text(
                    text = description,
                    style = CorusType.BodyLg,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                CorusPillButton(
                    text = primaryActionLabel,
                    onClick = onPrimaryClick
                )
                CorusPillButton(
                    text = secondaryActionLabel,
                    primary = false,
                    onClick = onSecondaryClick
                )
            }
        }
    }
}

/** Focusable confirmation dialog using the Corus elevated-card palette. */
@Composable
fun CorusConfirmDialog(
    title: String,
    message: String,
    details: List<Pair<String, String>> = emptyList(),
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit = {},
    onDismiss: () -> Unit = {}
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text(text = title, style = CorusType.HeadlineMd)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)) {
                Text(text = message, style = CorusType.BodyMd)
                details.forEach { (label, value) ->
                    Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)) {
                        Text(
                            text = label.uppercase(),
                            style = CorusType.LabelSm,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(text = value, style = CorusType.BodyMd)
                    }
                }
            }
        },
        confirmButton = {
            CorusPillButton(text = confirmLabel, onClick = onConfirm)
        },
        dismissButton = {
            CorusPillButton(
                text = dismissLabel,
                primary = false,
                onClick = onDismiss
            )
        }
    )
}

/** Corus read-only information card with compact padding and divided rows. */
@Composable
fun CorusInfoPanel(title: String, rows: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = CardShape
            )
            .padding(CorusSpace.GutterMD),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        Text(
            text = title,
            style = CorusType.HeadlineMd,
            color = MaterialTheme.colorScheme.onSurface
        )
        rows.forEachIndexed { index, (label, value) ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Corus storage card with the blue usage bar. */
@Composable
fun CorusStorageCard(
    title: String,
    usedLabel: String,
    freeLabel: String,
    historyLabel: String,
    fraction: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = CardShape
            )
            .padding(CorusSpace.GutterXL),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = CorusType.HeadlineLg,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = historyLabel,
                style = CorusType.LabelLg,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(CorusRadius.SM)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = usedLabel,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = freeLabel,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Corus download/install status card. */
@Composable
fun CorusStatusCard(
    title: String,
    message: String,
    progress: Float?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = CardShape
            )
            .padding(CorusSpace.GutterLG),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        Text(
            text = title,
            style = CorusType.TitleLg,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = message,
            style = CorusType.BodyMd,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(CorusSpace.GutterSM))
        if (progress == null) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(CorusRadius.SM)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        } else {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(CorusRadius.SM)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        }
    }
}

/**
 * Play-style install confirmation: app logo plus "Installed" on a translucent
 * surface, anchored at the top right. No action button and no install icon.
 */
@Composable
fun CorusInstalledToast(packageName: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val icon = remember(packageName) {
        try {
            context.packageManager.getApplicationIcon(packageName)
        } catch (_: Exception) {
            null
        }
    }
    val toastColor = Color.Black.copy(alpha = 0.74f)

    Row(
        modifier = modifier
            .background(color = toastColor, shape = CardShape)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.18f),
                shape = CardShape
            )
            .padding(horizontal = CorusSpace.GutterMD, vertical = CorusSpace.GutterSM),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        Box(
            modifier = Modifier
                .requiredSize(44.dp)
                .clip(ImageShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                AndroidView(
                    factory = { viewContext ->
                        ImageView(viewContext).apply {
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            contentDescription = null
                        }
                    },
                    update = { it.setImageDrawable(icon) },
                    modifier = Modifier.requiredSize(40.dp)
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_apps),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.requiredSize(24.dp)
                )
            }
        }
        Text(
            text = stringResource(R.string.corus_installed),
            style = CorusType.TitleMd,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Corus contextual header used by detail, settings and notification screens. */
@Composable
fun CorusContextHeader(
    title: String,
    modifier: Modifier = Modifier,
    backLabel: String = stringResource(R.string.action_back),
    actionLabel: String? = null,
    actions: @Composable () -> Unit = {},
    onBack: () -> Unit = {},
    onAction: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(
                start = CorusSpace.PageMargin,
                end = CorusSpace.PageMargin,
                top = CorusSpace.GutterMD,
                bottom = CorusSpace.GutterMD
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            CorusPillButton(text = backLabel, primary = false, onClick = onBack)
            Text(
                text = title,
                style = CorusType.TitleLg,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            if (!actionLabel.isNullOrBlank()) {
                CorusPillButton(text = actionLabel, primary = false, onClick = onAction)
            }
            actions()
        }
    }
}

/** Corus notification article: icon tile, title/body and inline action. */
@Composable
fun CorusNotificationRow(
    @DrawableRes iconRes: Int,
    title: String,
    message: String,
    actionLabel: String,
    modifier: Modifier = Modifier,
    unread: Boolean = false,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = CardShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            .border(
                width = if (unread) 1.dp else 0.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                shape = CardShape
            )
            .corusTvClickable(onClick = onClick)
            .onFocusChanged { focused = it.isFocused }
            .padding(CorusSpace.GutterLG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            Box(
                modifier = Modifier
                    .requiredSize(48.dp)
                    .clip(ImageShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.requiredSize(24.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)) {
                Text(
                    text = title,
                    style = CorusType.TitleLg,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = message,
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(CorusSpace.GutterMD))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            Text(
                text = actionLabel,
                style = CorusType.LabelLg,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.requiredSize(20.dp)
            )
        }
    }
}

/** Corus settings row: title-md over body-md with a trailing control. */
@Composable
fun CorusSettingsRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(CorusSpace.GutterMD),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.requiredSize(24.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            Text(
                text = title,
                style = CorusType.TitleMd,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(CorusSpace.GutterMD))
        trailing()
    }
}

/** Corus catalog page header: headline-lg plus label-lg supporting copy. */
@Composable
fun CorusCatalogHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        Text(
            text = title,
            style = CorusType.HeadlineLg,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Corus filter row with 48 dp side margins and 8 dp gaps. */
@Composable
fun CorusFilterRow(
    labels: List<String>,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = CorusSpace.PageMargin),
    onFilterSelected: (Int) -> Unit = {}
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        itemsIndexed(items = labels) { index, label ->
            CorusFilterChip(
                label = label,
                selected = index == selectedIndex,
                onClick = { onFilterSelected(index) }
            )
        }
    }
}

/** Small Corus text action: label-lg primary with an 8 dp rounded focus target. */
@Composable
fun CorusTextAction(text: String, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    var focused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.SM),
                containerColor = Color.Transparent
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Corus section header with a text action and 16 dp content gap. */
@Composable
fun CorusSectionWithAction(
    title: String,
    actionLabel: String,
    modifier: Modifier = Modifier,
    onAction: () -> Unit = {},
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CorusSpace.PageMargin),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = CorusType.HeadlineMd,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            CorusTextAction(text = actionLabel, onClick = onAction)
        }
        content()
    }
}

/** Corus label/value pair: label-sm over body-md. */
@Composable
fun CorusAttributeItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
    ) {
        Text(
            text = label,
            style = CorusType.LabelSm,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = CorusType.BodyMd,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
