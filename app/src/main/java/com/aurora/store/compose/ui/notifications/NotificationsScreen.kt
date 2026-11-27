/*
 * Corus Store TV frontend — Corus Notifications screen.
 * Notification read state is local UI state only; no backend state is modified.
 */

package com.aurora.store.compose.ui.notifications

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusContextHeader
import com.aurora.store.compose.composable.CorusNotificationRow
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.viewmodel.notifications.NotificationsViewModel

/** One feed item derived from local update/download/install state. */
data class CorusNotificationUi(
    val id: String,
    @DrawableRes val iconRes: Int,
    val title: String,
    val message: String,
    val actionLabel: String,
    val destination: Destination
)

@Composable
fun NotificationsScreen(
    onNavigateTo: (Destination) -> Unit = {},
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val feed by viewModel.notifications.collectAsStateWithLifecycle(initialValue = emptyList())
    var readIds by remember { mutableStateOf(emptySet<String>()) }
    val unread = feed.filterNot { it.id in readIds }

    Scaffold(
        topBar = {
            CorusContextHeader(
                title = stringResource(R.string.title_notifications),
                backLabel = stringResource(R.string.notifications_back_home),
                actionLabel = if (unread.isEmpty()) {
                    null
                } else {
                    stringResource(R.string.notifications_mark_all_read)
                },
                onBack = { onNavigateTo(Destination.Main(initialTab = -1)) },
                onAction = { readIds = feed.map { it.id }.toSet() }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = CorusSize.ContentMaxWidth)
                    .fillMaxSize()
                    .padding(horizontal = CorusSpace.PageMargin)
                    .padding(bottom = CorusSpace.PageMargin)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = CorusSpace.GutterLG),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = stringResource(R.string.notifications_recent_alerts),
                        style = CorusType.HeadlineLg,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (unread.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.notifications_unread_count, unread.size),
                            style = CorusType.LabelLg,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (feed.isEmpty()) {
                    Placeholder(
                        modifier = Modifier.fillMaxSize(),
                        painter = painterResource(R.drawable.ic_notifications_bell),
                        message = listOf(
                            stringResource(R.string.notifications_empty_title),
                            stringResource(R.string.notifications_empty_message)
                        ).joinToString(separator = "\n")
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 520.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = CorusSpace.GutterXL),
                        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG),
                        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
                    ) {
                        items(items = feed, key = { it.id }) { notification ->
                            CorusNotificationRow(
                                iconRes = notification.iconRes,
                                title = notification.title,
                                message = notification.message,
                                actionLabel = notification.actionLabel,
                                unread = notification.id !in readIds,
                                onClick = {
                                    readIds = readIds + notification.id
                                    onNavigateTo(notification.destination)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
