/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.gplayapi.SearchSuggestEntry
import com.aurora.store.R
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType

/** Corus surface-container suggestion row with a rounded-md artwork tile and icon action. */
@Composable
fun SearchSuggestionListItem(
    modifier: Modifier = Modifier,
    searchSuggestEntry: SearchSuggestEntry,
    onClick: (query: String) -> Unit = {},
    onAction: (query: String) -> Unit = {}
) {
    AuroraListItem(
        modifier = modifier,
        headline = searchSuggestEntry.title,
        headlineStyle = CorusType.TitleMd,
        onClick = { onClick(searchSuggestEntry.title) },
        leading = {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(
                        if (searchSuggestEntry.hasImageContainer()) {
                            searchSuggestEntry.imageContainer.imageUrl
                        } else {
                            R.drawable.ic_search_suggestion
                        }
                    )
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                placeholder = painterResource(R.drawable.ic_search_suggestion),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .requiredSize(CorusSpace.GutterMD * 3)
                    .clip(RoundedCornerShape(CorusRadius.MD))
            )
        },
        trailing = {
            CorusIconAction(
                iconRes = R.drawable.ic_search_append,
                labelRes = R.string.title_search_suggestion,
                size = CorusSize.IconButton,
                onClick = { onAction(searchSuggestEntry.title) }
            )
        }
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun SearchSuggestionListItemPreview() {
    SearchSuggestionListItem(
        searchSuggestEntry = SearchSuggestEntry.getDefaultInstance()
    )
}
