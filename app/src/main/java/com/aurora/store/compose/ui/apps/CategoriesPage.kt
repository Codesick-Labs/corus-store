/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.util.Locale
import com.aurora.gplayapi.data.models.Category
import com.aurora.store.CategoryStash
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusCatalogHeader
import com.aurora.store.compose.composable.CorusCategoryTile
import com.aurora.store.compose.composable.CorusTv
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.data.model.ViewState
import com.aurora.store.viewmodel.category.CategoryViewModel

@Composable
internal fun CategoriesContent(
    pageType: Int,
    viewModel: CategoryViewModel,
    onCategoryClick: (Category) -> Unit
) {
    val categoryType = if (pageType == 1) Category.Type.GAME else Category.Type.APPLICATION
    val state by viewModel.liveData.observeAsState()

    LaunchedEffect(categoryType) {
        viewModel.getCategoryList(categoryType)
    }

    if (state is ViewState.Error) {
        Placeholder(
            modifier = Modifier.fillMaxSize(),
            painter = painterResource(R.drawable.ic_refresh),
            message = stringResource(R.string.error),
            actionLabel = stringResource(R.string.action_retry),
            onAction = { viewModel.getCategoryList(categoryType) }
        )
        return
    }

    @Suppress("UNCHECKED_CAST")
    val categories = (state as? ViewState.Success<*>)?.data as? CategoryStash
    val list = categories?.get(categoryType)
        ?.sortedBy { it.title.lowercase(Locale.getDefault()) }
    val subtitleRes = if (pageType == 1) R.string.title_games else R.string.corus_tv_apps

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.Section)
    ) {
        CorusCatalogHeader(
            title = stringResource(R.string.corus_browse_categories),
            subtitle = stringResource(subtitleRes)
        )

        LazyVerticalGrid(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            columns = GridCells.Fixed(CorusTv.GridColumns),
            contentPadding = PaddingValues(
                start = CorusSpace.PageMargin,
                end = CorusSpace.PageMargin,
                bottom = CorusSpace.GutterLG
            ),
            horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
        ) {
            if (list.isNullOrEmpty()) {
                items(12) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .clip(RoundedCornerShape(CorusRadius.LG))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                    )
                }
            } else {
                items(items = list, key = { it.title }) { category ->
                    CorusCategoryTile(
                        label = category.title,
                        imageUrl = category.imageUrl,
                        subtitle = stringResource(subtitleRes),
                        onClick = { onCategoryClick(category) }
                    )
                }
            }
        }
    }
}
