/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.aurora.extensions.adaptiveNavigationIcon
import com.aurora.extensions.emptyPagingItems
import com.aurora.extensions.isWindowCompact
import com.aurora.gplayapi.data.models.Review
import com.aurora.store.R
import com.aurora.store.compose.composable.ContainedLoadingIndicator
import com.aurora.store.compose.composable.CorusFilterRow
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.ScrollHint
import com.aurora.store.compose.composable.TopAppBar
import com.aurora.store.compose.composable.details.ReviewListItem
import com.aurora.store.compose.preview.ReviewPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.viewmodel.details.AppDetailsViewModel
import com.aurora.store.viewmodel.details.ReviewViewModel
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun ReviewScreen(
    packageName: String,
    appDetailsViewModel: AppDetailsViewModel = hiltViewModel(key = packageName),
    reviewViewModel: ReviewViewModel = hiltViewModel(
        key = "$packageName/review",
        creationCallback = { factory: ReviewViewModel.Factory ->
            factory.create(appDetailsViewModel.app.value!!.packageName)
        }
    ),
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2()
) {
    val app by appDetailsViewModel.app.collectAsStateWithLifecycle()
    val reviews = reviewViewModel.reviews.collectAsLazyPagingItems()

    val topAppBarTitle = when {
        windowAdaptiveInfo.isWindowCompact -> app!!.displayName
        else -> stringResource(R.string.details_ratings)
    }

    ScreenContent(
        topAppBarTitle = topAppBarTitle,
        reviews = reviews,
        onFilter = { filter -> reviewViewModel.fetchReviews(filter) }
    )
}

@Composable
private fun ScreenContent(
    topAppBarTitle: String? = null,
    reviews: LazyPagingItems<Review> = emptyPagingItems(),
    onFilter: (filter: Review.Filter) -> Unit = {},
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2()
) {
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = topAppBarTitle,
                    navigationIcon = windowAdaptiveInfo.adaptiveNavigationIcon
                )
                FilterHeader { filter -> onFilter(filter) }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            when (reviews.loadState.refresh) {
                is LoadState.Loading -> ContainedLoadingIndicator()

                is LoadState.Error -> {
                    Placeholder(
                        painter = painterResource(R.drawable.ic_refresh),
                        message = stringResource(R.string.error),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = { reviews.retry() }
                    )
                }

                else -> {
                    val listState = rememberLazyListState()
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = CorusSpace.PageMargin),
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                        ) {
                            items(
                                count = reviews.itemCount,
                                key = reviews.itemKey { it.commentId }
                            ) { index ->
                                reviews[index]?.let { review -> ReviewListItem(review = review) }
                            }
                        }
                        ScrollHint(
                            listState = listState,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Corus filter chips for the review categories. The selected chip carries the
 * shared focus grammar from [CorusFilterRow] (2 dp primary ring, 1.05 scale).
 */
@Composable
private fun FilterHeader(onClick: (filter: Review.Filter) -> Unit) {
    var activeFilter by rememberSaveable { mutableStateOf(Review.Filter.ALL) }

    val filters = listOf(
        Review.Filter.ALL to R.string.filter_review_all,
        Review.Filter.NEWEST to R.string.filter_latest,
        Review.Filter.CRITICAL to R.string.filter_review_critical,
        Review.Filter.POSITIVE to R.string.filter_review_positive,
        Review.Filter.FIVE to R.string.filter_review_five,
        Review.Filter.FOUR to R.string.filter_review_four,
        Review.Filter.THREE to R.string.filter_review_three,
        Review.Filter.TWO to R.string.filter_review_two,
        Review.Filter.ONE to R.string.filter_review_one
    )

    CorusFilterRow(
        labels = filters.map { stringResource(it.second) },
        selectedIndex = filters.indexOfFirst { it.first == activeFilter }.coerceAtLeast(0),
        onFilterSelected = { index ->
            val filter = filters[index].first
            activeFilter = filter
            onClick(filter)
        }
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun ReviewScreenPreview(@PreviewParameter(ReviewPreviewProvider::class) review: Review) {
    val reviews = List(10) { review.copy(commentId = Random.nextInt().toString()) }
    val reviewsFlow = MutableStateFlow(PagingData.from(reviews)).collectAsLazyPagingItems()

    ScreenContent(reviews = reviewsFlow)
}
