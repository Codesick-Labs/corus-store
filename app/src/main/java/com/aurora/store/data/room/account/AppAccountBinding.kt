/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.room.account

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.aurora.store.data.model.AppSource

@Entity(
    tableName = "app_account_binding",
    primaryKeys = ["packageName", "source"],
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("accountId")]
)
data class AppAccountBinding(
    val packageName: String,
    val accountId: String,
    val source: AppSource = AppSource.PLAY
)
