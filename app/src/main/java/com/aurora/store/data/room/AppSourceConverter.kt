/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.room

import androidx.room.TypeConverter
import com.aurora.store.data.model.AppSource

class AppSourceConverter {
    @TypeConverter
    fun fromSource(source: AppSource): String = source.name

    @TypeConverter
    fun toSource(value: String): AppSource =
        runCatching { AppSource.valueOf(value) }.getOrDefault(AppSource.PLAY)
}
