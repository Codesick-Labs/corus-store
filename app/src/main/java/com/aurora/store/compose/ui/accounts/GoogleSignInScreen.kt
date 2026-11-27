/*
 * SPDX-FileCopyrightText: 2026 Codesick Labs
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.accounts

import android.os.Build
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aurora.store.AuroraApp
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.event.AuthEvent
import com.aurora.store.util.AC2DMUtil
import com.aurora.store.viewmodel.auth.AuthViewModel

private const val EMBEDDED_SETUP_URL = "https://accounts.google.com/EmbeddedSetup"
private const val AUTH_TOKEN_COOKIE = "oauth_token"

private val profileEmailScript = """
    (function() {
      var el = document.getElementById('profileIdentifier');
      return el ? el.textContent.trim() : '';
    })();
""".trimIndent()

/**
 * WebView sign-in fallback for devices without microG.
 *
 * The user signs in on Google's own sign-in page. Corus reads the resulting web `oauth_token`
 * cookie, exchanges it for an AAS token through the Aurora-derived AC2DM path, and persists the
 * session. No AccountManager package or certificate override is used here; microG devices keep
 * the native token path as first priority.
 */
@Composable
fun GoogleSignInScreen(
    makeDefault: Boolean,
    onNavigateBack: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var loading by remember { mutableStateOf(true) }
    var exchangeStarted by remember { mutableStateOf(false) }
    var checkingSavedSession by remember { mutableStateOf(makeDefault) }
    var navigationHandled by remember { mutableStateOf(false) }

    fun finish() {
        if (!navigationHandled) {
            navigationHandled = true
            loading = false
            onNavigateBack()
        }
    }

    LaunchedEffect(Unit) {
        AuroraApp.events.authEvent.collect { event ->
            if (event is AuthEvent.GoogleLogin) {
                loading = false
                if (!event.success) {
                    Toast.makeText(
                        context,
                        R.string.web_sign_in_failed,
                        Toast.LENGTH_LONG
                    ).show()
                }
                finish()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.accountAdded.collect { success ->
            loading = false
            if (!success) {
                Toast.makeText(
                    context,
                    R.string.web_sign_in_failed,
                    Toast.LENGTH_LONG
                ).show()
            }
            finish()
        }
    }

    // An onboarding retry with a valid saved session must not load Google's page or mint a
    // token again. Keep the WebView hidden until this check completes.
    LaunchedEffect(Unit) {
        if (makeDefault) {
            val reusedEmail = viewModel.reuseDefaultGoogleSessionIfValid()
            if (!reusedEmail.isNullOrBlank()) {
                AuroraApp.events.send(AuthEvent.GoogleLogin(true, reusedEmail, ""))
                return@LaunchedEffect
            }
        }
        checkingSavedSession = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        if (loading || checkingSavedSession) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = CorusSpace.GutterLG,
                    vertical = CorusSpace.GutterMD
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.web_sign_in_title),
                style = CorusType.HeadlineMd,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            CorusPillButton(
                text = stringResource(R.string.action_cancel),
                primary = false,
                onClick = ::finish
            )
        }

        if (checkingSavedSession) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f))
        } else {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                factory = { ctx ->
                val webView = try {
                    WebView(ctx)
                } catch (exception: Exception) {
                    return@AndroidView TextView(ctx).apply {
                        text = ctx.getString(R.string.web_sign_in_unavailable)
                    }
                }

                // Preserve an existing Google web session. Clearing cookies forced a full
                // sign-in on every WebView fallback and made the page slow on TV hardware.
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

                webView.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String) {
                        if (exchangeStarted) return
                        val cookies = CookieManager.getInstance().getCookie(url).orEmpty()
                        val oauthToken = AC2DMUtil.parseCookieString(cookies)[AUTH_TOKEN_COOKIE]
                        if (oauthToken.isNullOrBlank()) return

                        view.evaluateJavascript(profileEmailScript) { result ->
                            val email = result
                                ?.trim()
                                ?.removeSurrounding("\"")
                                ?.trim()
                                .orEmpty()
                            if (email.isBlank() || exchangeStarted) return@evaluateJavascript
                            exchangeStarted = true
                            viewModel.exchangeWebToken(
                                email = email,
                                oauthToken = oauthToken,
                                makeDefault = makeDefault
                            )
                        }
                    }
                }

                webView.settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    cacheMode = WebSettings.LOAD_DEFAULT
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        safeBrowsingEnabled = false
                    }
                }

                webView.loadUrl(EMBEDDED_SETUP_URL)
                webView
                },
            )
        }
    }
}
