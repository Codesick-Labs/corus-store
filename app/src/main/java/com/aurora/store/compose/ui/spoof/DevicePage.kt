/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.spoof

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.store.R
import com.aurora.store.compose.composable.DeviceListItem
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.viewmodel.spoof.SpoofViewModel
import java.util.Properties
import kotlin.random.Random

@Composable
fun DevicePage(onRequestNavigateToSplash: () -> Unit, viewModel: SpoofViewModel = hiltViewModel()) {
    val availableDevices by viewModel.availableDevices.collectAsStateWithLifecycle()
    val currentDevice by viewModel.currentDevice.collectAsStateWithLifecycle()

    PageContent(
        devices = availableDevices,
        defaultDevice = viewModel.defaultProperties,
        isDeviceSelected = { device -> device == currentDevice },
        onDeviceSelected = { properties ->
            viewModel.onDeviceSelected(properties)
            onRequestNavigateToSplash()
        }
    )
}

@Composable
private fun PageContent(
    defaultDevice: Properties = Properties(),
    devices: List<Properties> = emptyList(),
    isDeviceSelected: (properties: Properties) -> Boolean = { false },
    onDeviceSelected: (properties: Properties) -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = CorusSpace.PageMargin,
            vertical = CorusSpace.GutterMD
        ),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        stickyHeader {
            SpoofSectionLabel(title = stringResource(R.string.default_spoof))
        }

        item {
            DeviceListItem(
                userReadableName = defaultDevice.getProperty("UserReadableName"),
                manufacturer = defaultDevice.getProperty("Build.MANUFACTURER"),
                androidVersionSdk = defaultDevice.getProperty("Build.VERSION.SDK_INT"),
                platforms = defaultDevice.getProperty("Platforms"),
                isChecked = isDeviceSelected(defaultDevice),
                onClick = { onDeviceSelected(defaultDevice) }
            )
        }

        stickyHeader {
            SpoofSectionLabel(title = stringResource(R.string.available_spoof))
        }

        items(items = devices, key = { device -> device.getProperty("Build.PRODUCT") }) { device ->
            DeviceListItem(
                userReadableName = device.getProperty("UserReadableName"),
                manufacturer = device.getProperty("Build.MANUFACTURER"),
                androidVersionSdk = device.getProperty("Build.VERSION.SDK_INT"),
                platforms = device.getProperty("Platforms"),
                isChecked = isDeviceSelected(device),
                onClick = { onDeviceSelected(device) }
            )
        }
    }
}

@Composable
private fun SpoofSectionLabel(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = CorusSpace.GutterSM),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = CorusType.LabelSm,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun DevicePagePreview() {
    fun getDevice(): Properties = Properties().apply {
        setProperty("UserReadableName", "Corus Test Device")
        setProperty("Build.VERSION.SDK_INT", "35")
        setProperty("Build.MANUFACTURER", "Corus")
        setProperty("Platforms", "arm64-v8a")
        setProperty("Build.PRODUCT", Random.nextInt().toString())
    }

    val defaultDevice = getDevice()
    PageContent(
        defaultDevice = defaultDevice,
        devices = List(10) { getDevice() },
        isDeviceSelected = { device -> defaultDevice == device }
    )
}
