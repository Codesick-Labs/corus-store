/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composition

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection

/**
 * Shared visibility for the Corus top navbar.
 *
 * The navbar is now part of each page's scrollable content. There is no scroll-driven
 * hide/show animation, so this controller only keeps a stable visible value for
 * existing call sites.
 */
class CorusTopBarVisibility internal constructor() {

    val visible: Boolean = true

    val nestedScrollConnection = object : NestedScrollConnection {}

    fun show() = Unit
}

private val DefaultTopBarVisibility = CorusTopBarVisibility()

/** Current navbar visibility; always visible for the whole app shell. */
val LocalTopBarVisibility = compositionLocalOf { DefaultTopBarVisibility }

/** Remember one controller for the whole navigation host. */
@Composable
fun rememberCorusTopBarVisibility(): CorusTopBarVisibility =
    remember { CorusTopBarVisibility() }
