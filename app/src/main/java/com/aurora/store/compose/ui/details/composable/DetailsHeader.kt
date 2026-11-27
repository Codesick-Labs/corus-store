/*
 * Corus Store TV frontend — Corus contextual detail header.
 *
 * The shared CorusContextHeader renders its trailing action as a text pill;
 * the approved Corus detail header uses a 44 dp circular icon action. Until
 * the shared component gains an icon-action slot, detail surfaces compose the
 * shared pill and icon primitives directly with the exact header metrics.
 */

package com.aurora.store.compose.ui.details.composable

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusIconAction
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

/**
 * Exact Corus detail header: 48 dp side margins, 32 dp top, 24 dp bottom,
 * back pill, section title and a 44 dp circular icon action.
 */
@Composable
fun DetailsHeader(
    title: String,
    modifier: Modifier = Modifier,
    backLabel: String = stringResource(R.string.corus_back_home),
    @DrawableRes actionIconRes: Int = R.drawable.ic_share,
    @StringRes actionLabelRes: Int = R.string.action_share,
    showBack: Boolean = true,
    showAction: Boolean = true,
    backFocusRequester: FocusRequester? = null,
    onBack: () -> Unit = {},
    onAction: () -> Unit = {},
    actions: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(
                start = CorusSpace.PageMargin,
                end = CorusSpace.PageMargin,
                top = CorusSpace.GutterXL,
                bottom = CorusSpace.GutterLG
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            if (showBack) {
                CorusPillButton(
                    text = backLabel,
                    primary = false,
                    modifier = backFocusRequester?.let { Modifier.focusRequester(it) }
                        ?: Modifier,
                    onClick = onBack
                )
            }
            Text(
                text = title,
                style = CorusType.TitleLg,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (actions != null) {
            actions()
        } else if (showAction) {
            CorusIconAction(
                iconRes = actionIconRes,
                labelRes = actionLabelRes,
                onClick = onAction
            )
        }
    }
}

/** Corus header with the standard share action, used by app details. */
@Composable
fun AppDetailsHeader(
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.app_name),
    onBack: () -> Unit = {},
    onShare: () -> Unit = {}
) = DetailsHeader(
    title = title,
    modifier = modifier,
    onBack = onBack,
    onAction = onShare
)
