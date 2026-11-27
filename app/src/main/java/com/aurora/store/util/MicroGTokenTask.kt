/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.util

import android.accounts.Account
import android.accounts.AccountManager
import android.accounts.AccountManagerCallback
import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.Log
import com.aurora.Constants.PACKAGE_NAME_PLAY_STORE
import com.aurora.store.util.CertUtil.GOOGLE_ACCOUNT_TYPE
import com.aurora.store.util.CertUtil.GOOGLE_PLAY_AUTH_TOKEN_TYPE
import com.aurora.store.util.CertUtil.GOOGLE_PLAY_CERT

/** Mints the Play AUTH token from a device account through the system AccountManager. */
object MicroGTokenTask {

    private const val TAG = "MicroGTokenTask"

    fun mintAuthToken(
        context: Context,
        accountName: String,
        oldToken: String? = null,
        activity: Activity?,
        onResult: (Result<String>) -> Unit
    ) {
        try {
            val accountManager = AccountManager.get(context)
            if (oldToken != null) {
                accountManager.invalidateAuthToken(GOOGLE_ACCOUNT_TYPE, oldToken)
            }
            val handler = Handler(Looper.getMainLooper())
            val callback = AccountManagerCallback<Bundle> { future ->
                val token = runCatching {
                    future?.result?.getString(AccountManager.KEY_AUTHTOKEN)
                }.getOrNull()
                if (token.isNullOrBlank()) {
                    onResult(Result.failure(IllegalStateException("No auth token returned")))
                } else {
                    onResult(Result.success(token))
                }
            }
            val account = Account(accountName, GOOGLE_ACCOUNT_TYPE)
            val options = if (MicroGAuth.usesMicroG(context)) {
                Bundle().apply {
                    putString("overridePackage", PACKAGE_NAME_PLAY_STORE)
                    putByteArray(
                        "overrideCertificate",
                        Base64.decode(GOOGLE_PLAY_CERT, Base64.DEFAULT)
                    )
                }
            } else {
                Bundle.EMPTY
            }
            if (activity != null) {
                accountManager.getAuthToken(
                    account,
                    GOOGLE_PLAY_AUTH_TOKEN_TYPE,
                    options,
                    activity,
                    callback,
                    handler
                )
            } else {
                accountManager.getAuthToken(
                    account,
                    GOOGLE_PLAY_AUTH_TOKEN_TYPE,
                    options,
                    true,
                    callback,
                    handler
                )
            }
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to get auth token for $accountName", exception)
            onResult(Result.failure(exception))
        }
    }
}
