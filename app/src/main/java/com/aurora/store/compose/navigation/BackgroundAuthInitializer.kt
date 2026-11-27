/*
 * Corus Store TV frontend — keeps session refresh outside the visible navigation.
 *
 * The old Splash screen used to own AuthViewModel and block the TV shell while a
 * saved token was revalidated. Corus now opens Home immediately: this composable
 * keeps that work alive in the background and lets the user sign in later from
 * the account pill or Settings.
 */

package com.aurora.store.compose.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.store.compose.composition.LocalNetworkStatus
import com.aurora.store.data.model.AuthState
import com.aurora.store.data.model.NetworkStatus
import com.aurora.store.data.work.ExodusTrackerWorker
import com.aurora.store.viewmodel.auth.AuthViewModel

/**
 * Runs the auth work that used to be tied to SplashScreen without ever taking
 * over the screen. Caller owns the [AuthViewModel] so session-expiry events can
 * force a refresh through the same instance.
 */
@Composable
internal fun BackgroundAuthInitializer(viewModel: AuthViewModel) {
    val context = LocalContext.current
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val isOnline = LocalNetworkStatus.current == NetworkStatus.AVAILABLE

    LaunchedEffect(authState) {
        if (authState == AuthState.Valid || authState == AuthState.SignedIn) {
            ExodusTrackerWorker.enqueue(context)
        }
    }

    // Retry only when connectivity changes, never on every failed state emission.
    LaunchedEffect(isOnline) {
        if (isOnline && authState is AuthState.Failed) {
            viewModel.refreshInBackground()
        }
    }
}
