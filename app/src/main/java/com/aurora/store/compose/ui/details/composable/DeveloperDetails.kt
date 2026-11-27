/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.extensions.browse
import com.aurora.extensions.copyToClipBoard
import com.aurora.extensions.mailTo
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusAttributeItem
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

/** Corus developer-contact card. Tapping a row keeps the original action. */
@Composable
fun DeveloperDetails(address: String, website: String, email: String) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Text(
            text = stringResource(R.string.details_dev_details),
            style = CorusType.TitleLg,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = CorusSpace.PageMargin)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CorusSpace.PageMargin)
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(CorusRadius.LG)
                )
                .padding(CorusSpace.GutterLG),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            if (website.isNotBlank()) {
                ClickableAttribute(
                    label = stringResource(R.string.details_dev_website),
                    value = website,
                    onClick = { context.browse(website) }
                )
            }

            if (email.isNotBlank()) {
                ClickableAttribute(
                    label = stringResource(R.string.details_dev_email),
                    value = email,
                    onClick = { context.mailTo(email) }
                )
            }

            if (address.isNotBlank()) {
                ClickableAttribute(
                    label = stringResource(R.string.details_dev_address),
                    value = androidx.compose.ui.text.AnnotatedString.fromHtml(
                        htmlString = address
                    ).text,
                    onClick = { context.copyToClipBoard(address) }
                )
            }
        }
    }
}

@Composable
private fun ClickableAttribute(label: String, value: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }

    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.SM),
                containerColor = androidx.compose.ui.graphics.Color.Transparent
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = CorusSpace.GutterSM, vertical = CorusSpace.GutterXS)
    ) {
        CorusAttributeItem(label = label, value = value)
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun DeveloperDetailsPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        DeveloperDetails(
            address = app.developerAddress,
            website = app.developerWebsite,
            email = app.developerEmail
        )
    }
}
