/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.gplayapi.data.models.Category
import com.aurora.store.compose.preview.ThemePreviewProvider

/** Corus search/categories card: icon tile, title-lg and body-md caption. */
@Composable
fun CategoryItem(modifier: Modifier = Modifier, category: Category, onClick: () -> Unit = {}) {
    CorusCategoryTile(
        modifier = modifier,
        label = category.title,
        imageUrl = category.imageUrl,
        onClick = onClick
    )
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun CategoryItemPreview() {
    CategoryItem(
        category = Category(
            title = "Entertainment",
            imageUrl = ""
        )
    )
}
