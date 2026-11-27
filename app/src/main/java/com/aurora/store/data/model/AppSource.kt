/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.model

import com.aurora.gplayapi.data.models.App

/**
 * Source of an app listing. Kept as a first-class identity dimension so catalogues can
 * carry the same package name without sharing downloads, favourites or ignore rules.
 */
enum class AppSource {
    PLAY,
    FDROID,
    GITHUB
}

/**
 * Best-effort source marker for [App] instances that only carry a package name. Direct-source
 * mappers prefix [App.categoryName] with their visible source label; all other listings are
 * treated as Play so legacy/deep-link paths keep their original behaviour.
 */
fun App.appSource(): AppSource = when {
    categoryName.startsWith(FDroidDefaults.SOURCE_LABEL, ignoreCase = true) -> AppSource.FDROID
    categoryName.startsWith(GitHubDefaults.SOURCE_LABEL, ignoreCase = true) -> AppSource.GITHUB
    else -> AppSource.PLAY
}
