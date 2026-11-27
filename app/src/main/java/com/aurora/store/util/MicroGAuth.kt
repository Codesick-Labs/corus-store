/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.util

import android.accounts.AccountManager
import android.content.Context
import android.content.Intent

/**
 * Single source of truth for native device-account sign-in availability.
 *
 * microG is preferred when present. When it is absent, the same AccountManager path falls back
 * to stock GMS or GSF. There is no browser/WebView account flow; when none of these providers
 * are usable the UI shows a clear setup message instead.
 */
object MicroGAuth {

    enum class Provider {
        MICROG,
        STOCK_GMS,
        GSF,
        NONE
    }

    fun provider(context: Context): Provider = when {
        PackageUtil.hasSupportedMicroGVariant(context) -> Provider.MICROG
        PackageUtil.hasStockGms(context) -> Provider.STOCK_GMS
        PackageUtil.hasGsf(context) -> Provider.GSF
        else -> Provider.NONE
    }

    fun isInstalled(context: Context): Boolean = provider(context) != Provider.NONE

    /**
     * The legacy microG sign-in preference now gates all native device-account providers. It
     * still only marks microG sessions as microG-dependent for removal warnings.
     */
    fun isEnabled(context: Context): Boolean = provider(context) != Provider.NONE &&
        Preferences.getBoolean(context, Preferences.PREFERENCE_MICROG_AUTH, true)

    fun isAvailable(context: Context): Boolean = isInstalled(context) && isEnabled(context)

    /** True only when token minting must use microG's package/certificate overrides. */
    fun usesMicroG(context: Context): Boolean = provider(context) == Provider.MICROG

    fun accountChooserIntent(): Intent = AccountManager.newChooseAccountIntent(
        null,
        null,
        arrayOf(CertUtil.GOOGLE_ACCOUNT_TYPE),
        null,
        null,
        null,
        null
    )
}
