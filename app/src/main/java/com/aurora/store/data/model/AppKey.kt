/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.model

import android.os.Parcelable
import com.aurora.store.data.room.download.Download
import com.aurora.store.data.room.favourite.Favourite
import com.aurora.store.data.room.update.IgnoredUpdate
import com.aurora.store.data.room.update.Update
import kotlinx.parcelize.Parcelize

/**
 * Stable identity for an app across both catalogues.
 *
 * Play rows keep the legacy bare package name so existing WorkManager names, notification
 * channels and exported favourites remain readable. Direct-source rows are suffixed with
 * `@FDROID` or `@GITHUB`.
 */
@Parcelize
data class AppKey(
    val packageName: String,
    val source: AppSource = AppSource.PLAY
) : Parcelable {

    val value: String
        get() = if (source == AppSource.PLAY) {
            packageName
        } else {
            "$packageName@${source.name}"
        }

    companion object {
        fun of(packageName: String, source: AppSource = AppSource.PLAY): AppKey =
            AppKey(packageName, source)

        fun from(value: String): AppKey {
            val marker = value.lastIndexOf('@')
            if (marker < 0) return AppKey(value)
            val source = runCatching { AppSource.valueOf(value.substring(marker + 1)) }
                .getOrDefault(AppSource.PLAY)
            return AppKey(value.substring(0, marker), source)
        }
    }
}

val Update.key: String get() = AppKey(packageName, source).value
val IgnoredUpdate.key: String get() = AppKey(packageName, source).value
val Download.key: String get() = AppKey(packageName, source).value
val Favourite.key: String get() = AppKey(packageName, source).value
