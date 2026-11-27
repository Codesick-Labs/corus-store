/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.helpers.contracts.StreamContract
import com.aurora.store.HomeStash
import com.aurora.store.R
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.StreamCarousel
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.data.model.ViewState
import com.aurora.store.viewmodel.homestream.StreamViewModel

@Composable
internal fun ForYouContent(
    pageType: Int,
    viewModel: StreamViewModel,
    onAppClick: (App) -> Unit,
    onClusterScrolled: (StreamCluster) -> Unit,
    onScrolledToEnd: () -> Unit
) {
    val category = category(pageType)
    val state by viewModel.liveData.observeAsState()

    LaunchedEffect(category) {
        viewModel.getStreamBundle(category, StreamContract.Type.HOME)
    }

    @Suppress("UNCHECKED_CAST")
    val streamBundle = (state as? ViewState.Success<*>)?.data as? HomeStash
    val bundle = streamBundle?.get(category)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.Section)
    ) {
        if (state is ViewState.Error) {
            Placeholder(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .padding(horizontal = CorusSpace.PageMargin),
                painter = painterResource(R.drawable.ic_refresh),
                message = stringResource(R.string.error),
                actionLabel = stringResource(R.string.action_retry),
                onAction = { viewModel.getStreamBundle(category, StreamContract.Type.HOME) }
            )
        } else {
            StreamCarousel(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                streamBundle = bundle,
                onAppClick = onAppClick,
                onClusterScrolled = onClusterScrolled,
                onScrolledToEnd = onScrolledToEnd
            )
        }
    }
}
