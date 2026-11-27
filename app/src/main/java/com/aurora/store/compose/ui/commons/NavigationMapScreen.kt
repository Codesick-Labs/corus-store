/*
 * Corus Store TV design system.
 * Frontend-only route map for the 21-board Corus navigation grammar.
 */

package com.aurora.store.compose.ui.commons

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusInfoPanel
import com.aurora.store.compose.composable.CorusScaffoldHeader
import com.aurora.store.compose.theme.CorusSpace

@Composable
fun NavigationMapScreen() {
    val activity = LocalActivity.current as? ComponentActivity

    Scaffold(
        topBar = {
            CorusScaffoldHeader(
                title = stringResource(R.string.corus_navigation_map),
                subtitle = stringResource(R.string.corus_nav_hint),
                backLabel = stringResource(R.string.notifications_back_home),
                onBack = { activity?.onBackPressedDispatcher?.onBackPressed() }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .padding(horizontal = CorusSpace.PageMargin)
                .padding(bottom = CorusSpace.PageMargin),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.Section)
        ) {
            item {
                CorusInfoPanel(
                    title = stringResource(R.string.corus_nav_primary),
                    rows = listOf(
                        "Home" to stringResource(R.string.corus_nav_home),
                        "Install" to stringResource(R.string.corus_nav_install)
                    )
                )
            }
            item {
                CorusInfoPanel(
                    title = stringResource(R.string.corus_nav_discover),
                    rows = listOf(
                        "Browse" to stringResource(R.string.corus_nav_hub)
                    )
                )
            }
            item {
                CorusInfoPanel(
                    title = stringResource(R.string.corus_nav_library_group),
                    rows = listOf(
                        "Library" to stringResource(R.string.corus_nav_library),
                        "Setup" to stringResource(R.string.corus_nav_setup)
                    )
                )
            }
        }
    }
}
