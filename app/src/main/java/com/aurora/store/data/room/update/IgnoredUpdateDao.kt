/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.room.update

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.aurora.store.data.model.AppSource
import kotlinx.coroutines.flow.Flow

@Dao
interface IgnoredUpdateDao {

    @Query("SELECT * FROM ignored_update")
    fun ignoredUpdates(): Flow<List<IgnoredUpdate>>

    @Upsert
    suspend fun upsert(ignoredUpdate: IgnoredUpdate)

    @Query("DELETE FROM ignored_update WHERE packageName = :packageName AND source = :source")
    suspend fun delete(packageName: String, source: AppSource = AppSource.PLAY)

    @Query("DELETE FROM ignored_update WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)
}
