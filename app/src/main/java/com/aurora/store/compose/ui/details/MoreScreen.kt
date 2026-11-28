/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details

import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.extensions.copyToClipBoard
import com.aurora.extensions.isWindowCompact
import com.aurora.extensions.toast
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusTvAppGrid
import com.aurora.store.compose.composable.Info
import com.aurora.store.compose.composable.ScrollHint
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.details.composable.DetailsHeader
import com.aurora.store.compose.ui.details.composable.DetailsSectionHeader
import com.aurora.store.data.model.AppKey
import com.aurora.store.data.model.AppSource
import com.aurora.store.viewmodel.details.AppDetailsViewModel
import com.aurora.store.viewmodel.details.MoreViewModel

@Composable
fun MoreScreen(
    packageName: String,
    onNavigateTo: (Destination) -> Unit,
    source: AppSource = AppSource.PLAY,
    appDetailsViewModel: AppDetailsViewModel =
        hiltViewModel(key = AppKey(packageName, source).value),
    moreViewModel: MoreViewModel = hiltViewModel(
        key = "${AppKey(packageName, source).value}/more",
        creationCallback = { factory: MoreViewModel.Factory ->
            factory.create(
                appDetailsViewModel.app.value?.dependencies?.dependentPackages.orEmpty()
            )
        }
    )
) {
    val app by appDetailsViewModel.app.collectAsStateWithLifecycle()
    val dependencies by moreViewModel.dependentApps.collectAsStateWithLifecycle()

    LaunchedEffect(packageName, source) {
        if (appDetailsViewModel.app.value == null) {
            appDetailsViewModel.fetchAppDetails(packageName, source)
        }
    }

    app?.let { loadedApp ->
        ScreenContent(
            app = loadedApp,
            dependencies = dependencies,
            onNavigateTo = onNavigateTo
        )
    }
}

@Composable
private fun ScreenContent(
    app: App,
    dependencies: List<App>? = null,
    onNavigateTo: (Destination) -> Unit = {},
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2()
) {
    val headerTitle = when {
        windowAdaptiveInfo.isWindowCompact -> app.displayName
        else -> stringResource(R.string.details_more_about_app)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        DetailsHeader(
            title = headerTitle,
            showBack = false,
            showAction = false
        )

        val listState = rememberLazyListState()
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(
                    bottom = CorusSpace.PageMargin + CorusSpace.NavbarClearance
                ),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.Section)
            ) {
                item {
                    DetailsSectionHeader(title = stringResource(R.string.details_description))
                }

                item {
                    Text(
                        modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
                        text = AnnotatedString.fromHtml(htmlString = app.description),
                        style = CorusType.BodyLg,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item {
                    if (dependencies != null) {
                        AppDependencies(
                            dependencies = dependencies,
                            onNavigateTo = onNavigateTo
                        )
                    }
                }

                item {
                    AppInfoMore(app = app)
                }
            }
            ScrollHint(
                listState = listState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

/** Composable to show dependencies of an app. */
@Composable
private fun AppDependencies(dependencies: List<App>, onNavigateTo: (Destination) -> Unit) {
    DetailsSectionHeader(title = stringResource(R.string.details_dependencies))
    if (dependencies.isEmpty()) {
        Info(
            title = AnnotatedString(text = stringResource(R.string.details_no_dependencies))
        )
    } else {
        CorusTvAppGrid(
            apps = dependencies.take(12),
            onAppClick = { app -> onNavigateTo(Destination.AppDetails(app.packageName)) }
        )
    }
}

@OptIn(ExperimentalStdlibApi::class)
private fun decodeBase64UrlToHex(base64Url: String) =
    Base64.decode(base64Url, Base64.URL_SAFE).toHexString()

/** Composable to show more information about the app that maybe advanced. */
@Composable
private fun AppInfoMore(app: App) {
    DetailsSectionHeader(title = stringResource(R.string.details_more_info))
    Info(
        title = AnnotatedString(text = stringResource(R.string.details_more_package_name)),
        description = AnnotatedString(text = app.packageName)
    )

    Info(
        title = AnnotatedString(text = stringResource(R.string.details_more_target_api)),
        description = AnnotatedString(text = "API ${app.targetSdk}")
    )

    Info(
        title = AnnotatedString(text = stringResource(R.string.details_more_content_rating)),
        description = AnnotatedString(text = app.contentRating.title)
    )

    val certHashes = app.certificateSetList.mapNotNull { it.sha256.takeIf { s -> s.isNotBlank() } }
        .map { decodeBase64UrlToHex(it) }
    if (certHashes.isNotEmpty()) {
        val context = LocalContext.current
        certHashes.forEachIndexed { index, certHash ->
            val title = if (certHashes.size == 1) {
                stringResource(R.string.details_more_certificate_hash)
            } else {
                "${stringResource(R.string.details_more_certificate_hash)} ${index + 1}"
            }
            Info(
                title = AnnotatedString(text = title),
                description = AnnotatedString(text = certHash),
                onClick = {
                    context.copyToClipBoard(certHash)
                    context.toast(R.string.toast_clipboard_copied)
                }
            )
        }
    }

    app.appInfo.appInfoMap.forEach { (title, subtitle) ->
        Info(
            title = AnnotatedString(
                text = title.replace("_", " ")
                    .lowercase(LocalLocale.current.platformLocale)
                    .replaceFirstChar {
                        if (it.isLowerCase()) {
                            it.titlecase(LocalLocale.current.platformLocale)
                        } else {
                            it.toString()
                        }
                    }
            ),
            description = AnnotatedString(text = subtitle)
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun MoreScreenPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    ScreenContent(app = app)
}
