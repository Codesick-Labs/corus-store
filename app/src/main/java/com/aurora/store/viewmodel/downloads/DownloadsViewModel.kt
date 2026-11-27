/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.viewmodel.downloads

import android.content.Context
import android.net.Uri
import android.os.StatFs
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.aurora.extensions.TAG
import com.aurora.store.data.helper.DownloadHelper
import com.aurora.store.data.installer.AppInstaller
import com.aurora.store.data.model.AppSource
import com.aurora.store.data.model.DownloadStatus
import com.aurora.store.data.paging.GenericPagingSource.Companion.pager
import com.aurora.store.data.room.download.Download
import com.aurora.store.data.work.ExportWorker
import com.aurora.store.util.PathUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    private val downloadHelper: DownloadHelper,
    private val appInstaller: AppInstaller,
    @ApplicationContext private val context: Context
) : ViewModel() {

    data class StorageSummary(val storedBytes: Long, val freeBytes: Long)

    private val _downloads = MutableStateFlow<PagingData<Download>>(PagingData.empty())
    val downloads = _downloads.asStateFlow()

    val storageSummary = downloadHelper.downloadsList
        .map { downloads ->
            val storedBytes = downloads
                .filter { it.status in setOf(DownloadStatus.COMPLETED, DownloadStatus.INSTALLED) }
                .sumOf { it.size }
            val directory = PathUtil.getDownloadDirectory(context).apply { mkdirs() }
            val stat = StatFs(directory.path)
            StorageSummary(
                storedBytes = storedBytes,
                freeBytes = (stat.availableBlocksLong * stat.blockSizeLong).coerceAtLeast(0L)
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StorageSummary(0L, 0L))

    init {
        getPagedDownloads()
    }

    fun cancel(packageName: String, source: AppSource = AppSource.PLAY) {
        viewModelScope.launch(NonCancellable) {
            downloadHelper.cancelDownload(packageName, source)
        }
    }

    fun cancelAll() {
        viewModelScope.launch(NonCancellable) {
            downloadHelper.cancelAll()
        }
    }

    fun clear(packageName: String, versionCode: Long, source: AppSource = AppSource.PLAY) {
        viewModelScope.launch(NonCancellable) {
            downloadHelper.clearDownload(packageName, versionCode, source)
        }
    }

    fun clearFinished() {
        viewModelScope.launch(NonCancellable) {
            downloadHelper.clearFinishedDownloads()
        }
    }

    fun clearAll() {
        viewModelScope.launch(NonCancellable) {
            downloadHelper.clearAllDownloads()
        }
    }

    fun install(download: Download) {
        try {
            appInstaller.getPreferredInstaller(notifyOnFallback = true).install(download)
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to install ${download.packageName}", exception)
        }
    }

    fun export(download: Download, uri: Uri) {
        ExportWorker.exportDownloadedApp(context, download, uri)
    }

    private fun getPagedDownloads() {
        pager { downloadHelper.pagedDownloads }.flow
            .distinctUntilChanged()
            .cachedIn(viewModelScope)
            .onEach { _downloads.value = it }
            .launchIn(viewModelScope)
    }
}
