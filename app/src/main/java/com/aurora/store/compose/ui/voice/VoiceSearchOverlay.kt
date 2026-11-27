/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.voice

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusFilterChip
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.composable.CorusTv
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.sheets.CorusOverlayDialog

/**
 * Voice search that uses the TV's system speech input when one is installed and
 * falls back to a D-pad-friendly text field when it is not. Suggestions only
 * edit the transcript; [onSearch] remains the single exit point for a query.
 */
@Composable
fun VoiceSearchOverlay(initialQuery: String, onDismiss: () -> Unit, onSearch: (String) -> Unit) {
    val context = LocalContext.current
    var query by rememberSaveable(inputs = arrayOf(initialQuery)) {
        mutableStateOf(initialQuery)
    }
    var keyboardFallback by remember { mutableStateOf(!hasSpeechRecognizer(context)) }
    var fieldFocused by remember { mutableStateOf(false) }

    val suggestions = listOf(
        stringResource(R.string.voice_suggestion_free_coop),
        stringResource(R.string.voice_suggestion_4k_streaming),
        stringResource(R.string.corus_search_placeholder)
    )

    val recognizerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull { it.isNotBlank() }
        if (result.resultCode == Activity.RESULT_OK && spoken != null) {
            onSearch(spoken.trim())
        } else {
            keyboardFallback = true
        }
    }

    fun startRecognition() {
        if (!hasSpeechRecognizer(context)) {
            keyboardFallback = true
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(R.string.voice_listening))
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        keyboardFallback = false
        recognizerLauncher.launch(intent)
    }

    LaunchedEffect(Unit) {
        if (!keyboardFallback) startRecognition()
    }

    CorusOverlayDialog(onDismiss = onDismiss, maxWidth = 768.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXL),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .requiredSize(80.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(
                            width = CorusTv.FocusBorderWidth,
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_mic),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.requiredSize(44.dp)
                    )
                }
                Text(
                    text = stringResource(
                        if (keyboardFallback) {
                            R.string.voice_keyboard_hint
                        } else {
                            R.string.voice_listening
                        }
                    ),
                    style = CorusType.LabelLg,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (keyboardFallback) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(CorusSize.SearchCompactHeight)
                            .corusFocusSurface(
                                focused = fieldFocused,
                                shape = RoundedCornerShape(CorusRadius.Full),
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .padding(horizontal = CorusSpace.GutterMD),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { fieldFocused = it.isFocused },
                            textStyle = CorusType.BodyMd.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            singleLine = true,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (query.isNotBlank()) onSearch(query.trim())
                                }
                            ),
                            decorationBox = { innerTextField ->
                                Box {
                                    if (query.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.voice_type_hint),
                                            style = CorusType.BodyMd,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.voice_transcript, query),
                        style = CorusType.DisplayLg,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = stringResource(R.string.voice_hint),
                    style = CorusType.BodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                items(items = suggestions, key = { it }) { suggestion ->
                    CorusFilterChip(
                        label = "“$suggestion”",
                        selected = false,
                        onClick = { query = suggestion }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(
                    CorusSpace.GutterMD,
                    Alignment.CenterHorizontally
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CorusPillButton(
                    text = stringResource(R.string.action_cancel),
                    primary = false,
                    onClick = onDismiss
                )
                CorusPillButton(
                    text = stringResource(R.string.voice_try_again),
                    primary = false,
                    onClick = ::startRecognition
                )
                VoiceSearchAction(
                    enabled = query.isNotBlank(),
                    onClick = { onSearch(query.trim()) }
                )
            }
        }
    }
}

private fun hasSpeechRecognizer(context: Context): Boolean = try {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
    context.packageManager.queryIntentActivities(intent, 0).isNotEmpty()
} catch (_: Exception) {
    false
}

/** Corus primary button with the leading search icon. */
@Composable
private fun VoiceSearchAction(enabled: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .height(CorusSize.ButtonHeight)
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.Full),
                containerColor = MaterialTheme.colorScheme.primary
            )
            .corusTvClickable(enabled = enabled, onClick = onClick)
            .focusable(enabled = enabled)
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = CorusSpace.GutterLG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_round_search),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.requiredSize(20.dp)
        )
        Text(
            text = stringResource(R.string.corus_search_results),
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
