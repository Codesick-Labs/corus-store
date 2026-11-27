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
 * microG is always the first priority. When it is absent, stock GMS or GSF is still attempted
 * through AccountManager, but Google rejects Corus for the Play token scope. Those devices use
 * the WebView Google sign-in fallback instead of a package/certificate spoof. Guest mode remains
 * available when no sign-in provider is wanted.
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
