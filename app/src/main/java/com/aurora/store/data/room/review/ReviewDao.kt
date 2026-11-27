/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.room.review

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aurora.store.data.model.AppSource
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(review: LocalReview)

    @Query(
        "SELECT * FROM review WHERE packageName = :packageName " +
            "AND accountEmail = :accountEmail AND source = :source"
    )
    fun review(
        packageName: String,
        accountEmail: String,
        source: AppSource = AppSource.PLAY
    ): Flow<LocalReview?>

    @Query(
        "SELECT * FROM review WHERE packageName = :packageName " +
            "AND accountEmail = :accountEmail AND source = :source"
    )
    suspend fun get(
        packageName: String,
        accountEmail: String,
        source: AppSource = AppSource.PLAY
    ): LocalReview?

    @Query(
        "DELETE FROM review WHERE packageName = :packageName " +
            "AND accountEmail = :accountEmail AND source = :source"
    )
    suspend fun delete(
        packageName: String,
        accountEmail: String,
        source: AppSource = AppSource.PLAY
    )

    @Query("DELETE FROM review")
    suspend fun deleteAll()
}
