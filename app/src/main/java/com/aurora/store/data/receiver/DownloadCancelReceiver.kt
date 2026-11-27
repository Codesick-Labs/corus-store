/*
 * SPDX-FileCopyrightText: 2025 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.aurora.extensions.TAG
import com.aurora.store.AuroraApp
import com.aurora.store.data.helper.DownloadHelper
import com.aurora.store.data.model.AppSource
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DownloadCancelReceiver : BroadcastReceiver() {

    @Inject
    lateinit var downloadHelper: DownloadHelper

    override fun onReceive(context: Context, intent: Intent?) {
        val packageName = intent?.getStringExtra(DownloadHelper.PACKAGE_NAME) ?: ""
        val source = intent?.getStringExtra(DownloadHelper.SOURCE)
            ?.let { runCatching { AppSource.valueOf(it) }.getOrNull() }

        if (packageName.isNotBlank()) {
            Log.d(TAG, "Received cancel download request for $packageName ($source)")
            AuroraApp.scope.launch(Dispatchers.IO) {
                downloadHelper.cancelDownload(
                    packageName,
                    source ?: downloadHelper.findDownload(packageName)?.source ?: AppSource.PLAY
                )
            }
        }
    }
}
