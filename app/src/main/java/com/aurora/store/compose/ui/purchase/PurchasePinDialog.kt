/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.purchase

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.sheets.CorusOverlayDialog
import com.aurora.store.compose.ui.sheets.CorusOverlayDivider
import com.aurora.store.compose.ui.sheets.CorusOverlayTitleRow

/**
 * Local-only purchase PIN gate. Any four digits are accepted; no payment
 * backend is contacted. All navigation and confirmation remain with [onConfirm].
 */
@Composable
fun PurchasePinDialog(app: App, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    var pin by rememberSaveable { mutableStateOf("") }
    var showError by rememberSaveable { mutableStateOf(false) }
    val price = app.price.ifBlank { stringResource(R.string.details_free) }

    CorusOverlayDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
        ) {
            CorusOverlayTitleRow(
                title = stringResource(R.string.purchase_confirm_title),
                iconRes = R.drawable.ic_lock
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .requiredSize(80.dp)
                        .clip(RoundedCornerShape(CorusRadius.MD))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    if (app.iconArtwork.url.isNotBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(app.iconArtwork.url)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.requiredSize(80.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)) {
                    Text(
                        text = app.displayName,
                        style = CorusType.HeadlineMd,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.developerName,
                        style = CorusType.BodyMd,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(CorusRadius.MD)
                    )
                    .padding(CorusSpace.GutterMD),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                DetailRow(
                    label = stringResource(R.string.purchase_account),
                    value = stringResource(R.string.account_google)
                )
                CorusOverlayDivider()
                DetailRow(
                    label = stringResource(R.string.purchase_payment),
                    // Demo payment method from the approved Corus screen; no real payment data.
                    value = stringResource(R.string.corus_payment_method)
                )
                CorusOverlayDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.purchase_total),
                        style = CorusType.TitleLg,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = price,
                        style = CorusType.HeadlineMd,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                Text(
                    text = stringResource(R.string.purchase_enter_pin),
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                ) {
                    repeat(4) { index ->
                        Box(
                            modifier = Modifier
                                .requiredSize(48.dp)
                                .clip(RoundedCornerShape(CorusRadius.MD))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (index < pin.length) "•" else "-",
                                style = CorusType.MonoMd.copy(
                                    fontSize = 20.sp,
                                    lineHeight = 24.sp
                                ),
                                color = if (index < pin.length) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.outline
                                }
                            )
                        }
                    }
                }
                if (showError) {
                    Text(
                        text = stringResource(R.string.purchase_pin_invalid),
                        style = CorusType.BodyMd,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "<")
                ).forEach { rowKeys ->
                    Row(
                        modifier = Modifier.widthIn(max = 480.dp),
                        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
                    ) {
                        rowKeys.forEach { key ->
                            PinKey(
                                key = key,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showError = false
                                    pin = when (key) {
                                        "C" -> ""
                                        "<" -> pin.dropLast(1)
                                        else -> if (pin.length < 4) pin + key else pin
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CorusPillButton(
                    text = stringResource(R.string.action_cancel),
                    primary = false,
                    onClick = onDismiss
                )
                Spacer(modifier = Modifier.padding(horizontal = CorusSpace.GutterSM))
                CorusPillButton(
                    text = stringResource(R.string.purchase_pay, price),
                    onClick = {
                        if (pin.length == 4) onConfirm() else showError = true
                    }
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = CorusType.BodyMd,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PinKey(key: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(CorusRadius.MD)
    val isUtility = key == "C" || key == "<"

    Box(
        modifier = modifier
            .height(56.dp)
            .corusFocusSurface(
                focused = focused,
                shape = shape,
                containerColor = if (isUtility) {
                    MaterialTheme.colorScheme.surfaceContainerLow
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused },
        contentAlignment = Alignment.Center
    ) {
        if (key == "<") {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.requiredSize(24.dp)
            )
        } else {
            Text(
                text = key,
                style = if (isUtility) CorusType.LabelLg else CorusType.HeadlineMd,
                color = if (isUtility) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}
