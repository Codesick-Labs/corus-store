/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.room.account

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aurora.store.data.model.AppSource

@Dao
interface AppAccountBindingDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(binding: AppAccountBinding)

    @Query(
        "SELECT * FROM app_account_binding " +
            "WHERE packageName = :packageName AND source = :source"
    )
    suspend fun getForPackage(
        packageName: String,
        source: AppSource = AppSource.PLAY
    ): AppAccountBinding?

    @Query("DELETE FROM app_account_binding WHERE packageName = :packageName AND source = :source")
    suspend fun delete(packageName: String, source: AppSource = AppSource.PLAY)

    @Query("DELETE FROM app_account_binding WHERE accountId = :accountId")
    suspend fun deleteByAccountId(accountId: String)
}
