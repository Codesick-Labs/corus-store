/*
 * SPDX-FileCopyrightText: 2026 Codesick Labs
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.util

/**
 * Maps known device-account sign-in failures to precise, user-facing reasons.
 *
 * Stock GMS rejects Corus with `UnregisteredOnApiConsole` because the app is not registered with
 * Google for the Play AUTH token scope. microG does not apply that restriction when the Play
 * package/certificate overrides are supplied, so this only refines the error shown to the user;
 * it does not change the native AccountManager sign-in path.
 */
object SignInError {

    fun isUnregisteredOnApiConsole(throwable: Throwable): Boolean {
        val messages = generateSequence(throwable) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
        return messages.contains("UnregisteredOnApiConsole", ignoreCase = true) ||
            messages.contains("UNREGISTERED_ON_API_CONSOLE", ignoreCase = true)
    }
}
