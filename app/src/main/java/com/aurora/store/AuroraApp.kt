/*
 * Aurora Store
 *  Copyright (C) 2021, Rahul Kumar Patel <whyorean@gmail.com>
 *  Copyright (C) 2023, grrfe <grrfe@420blaze.it>
 *
 *  Aurora Store is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 2 of the License, or
 *  (at your option) any later version.
 *
 *  Aurora Store is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with Aurora Store.  If not, see <http://www.gnu.org/licenses/>.
 *
 */

package com.aurora.store

import android.app.Application
import android.content.Context
import android.util.Log.DEBUG
import android.util.Log.INFO
import androidx.compose.material3.ComposeMaterial3Flags
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.aurora.extensions.isPAndAbove
import com.aurora.extensions.setAppTheme
import com.aurora.store.data.event.EventFlow
import com.aurora.store.data.helper.DownloadHelper
import com.aurora.store.data.helper.UpdateHelper
import com.aurora.store.data.receiver.PackageManagerReceiver
import com.aurora.store.util.CommonUtil
import com.aurora.store.util.NotificationUtil
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences
import com.google.android.material.color.DynamicColors
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import org.lsposed.hiddenapibypass.HiddenApiBypass

@HiltAndroidApp
class AuroraApp : Application(), Configuration.Provider, SingletonImageLoader.Factory {

    private val startupEntryPoint: AuroraStartupEntryPoint
        get() = EntryPointAccessors.fromApplication(this, AuroraStartupEntryPoint::class.java)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG) DEBUG else INFO)
            .setWorkerFactory(startupEntryPoint.workerFactory())
            .build()

    companion object {
        var scope = MainScope()
            private set

        val enqueuedInstalls: MutableSet<String> = mutableSetOf()
        val events = EventFlow()
        private val startupHelpersStarted = AtomicBoolean(false)
    }

    override fun onCreate() {
        ComposeMaterial3Flags.isCheckboxStylingFixEnabled = true
        super.onCreate()

        // Set the app theme
        val themeStyle = Preferences.getInteger(this, Preferences.PREFERENCE_THEME_STYLE)
        setAppTheme(themeStyle)

        // Apply dynamic colors to activities, unless disabled (opt-out, off by default on One UI)
        val dynamicColors = Preferences.getBoolean(
            this,
            Preferences.PREFERENCE_DYNAMIC_COLORS,
            Preferences.dynamicColorsDefault
        )
        if (dynamicColors) DynamicColors.applyToActivitiesIfAvailable(this)

        // Required for Shizuku installer
        if (isPAndAbove) HiddenApiBypass.addHiddenApiExemptions("I", "L")

        // Create Notification Channels
        NotificationUtil.createNotificationChannel(this)

        // Initialize Download and Update helpers off the launch path. UpdateHelper's
        // constructor touches WorkManager, so injecting it into the Application made
        // Hilt build the entire graph and initialize WorkManager on the main thread.
        scheduleStartupHelpers()

        // Register broadcast receiver for package install/uninstall
        ContextCompat.registerReceiver(
            this,
            object : PackageManagerReceiver() {},
            PackageUtil.getFilter(),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        CommonUtil.cleanupInstallationSessions(applicationContext)
    }

    private fun scheduleStartupHelpers() {
        if (!startupHelpersStarted.compareAndSet(false, true)) return
        scope.launch(Dispatchers.IO) {
            val entryPoint = startupEntryPoint
            entryPoint.downloadHelper().init()
            entryPoint.updateHelper().init()
        }
    }

    override fun newImageLoader(context: Context): ImageLoader = ImageLoader(this).newBuilder()
        .crossfade(true)
        .components {
            add(OkHttpNetworkFetcherFactory(callFactory = startupEntryPoint.okHttpClient()))
        }
        .build()
}

/** Only the dependencies actually needed by Application startup, resolved lazily. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AuroraStartupEntryPoint {
    fun okHttpClient(): OkHttpClient
    fun workerFactory(): HiltWorkerFactory
    fun downloadHelper(): DownloadHelper
    fun updateHelper(): UpdateHelper
}
