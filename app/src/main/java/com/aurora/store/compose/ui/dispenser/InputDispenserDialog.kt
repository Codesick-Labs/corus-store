/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.dispenser

import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import com.aurora.store.R
import com.aurora.store.compose.composable.CorusPillButton
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import kotlinx.coroutines.android.awaitFrame

/**
 * Dialog for adding a new token dispenser
 * @param onAdd Callback on adding a new dispenser
 * @param onDismiss Callback on dismiss
 */
@Composable
fun InputDispenserDialog(onAdd: (url: String) -> Unit = {}, onDismiss: () -> Unit = {}) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var url by remember { mutableStateOf(TextFieldValue()) }

    LaunchedEffect(focusRequester) {
        awaitFrame()
        focusRequester.requestFocus()
    }

    AlertDialog(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text(
                text = stringResource(R.string.add_dispenser_title),
                style = CorusType.HeadlineMd
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                Text(
                    text = stringResource(R.string.add_dispenser_summary),
                    style = CorusType.BodyMd
                )
                OutlinedTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    value = url,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.add_dispenser_hint),
                            style = CorusType.BodyMd
                        )
                    },
                    onValueChange = { url = it },
                    shape = RoundedCornerShape(CorusRadius.MD),
                    textStyle = CorusType.BodyMd,
                    singleLine = true,
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )
            }
        },
        onDismissRequest = onDismiss,
        confirmButton = {
            CorusPillButton(
                text = stringResource(R.string.add),
                enabled = Patterns.WEB_URL.matcher(url.text).matches(),
                onClick = { onAdd(url.text) }
            )
        },
        dismissButton = {
            CorusPillButton(
                text = stringResource(android.R.string.cancel),
                primary = false,
                onClick = onDismiss
            )
        }
    )
}

@Preview
@Composable
private fun InputDispenserDialogPreview() {
    InputDispenserDialog()
}
