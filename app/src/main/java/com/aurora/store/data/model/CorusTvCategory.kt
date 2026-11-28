/*
 * Corus Store TV category tile model.
 *
 * Home and Search share this model so the same category always carries the same
 * label, artwork, icon, aliases, Play category, and browse URL.
 */

package com.aurora.store.data.model

import androidx.annotation.DrawableRes
import com.aurora.gplayapi.data.models.Category

data class CorusTvCategory(
    val key: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String? = null,
    @DrawableRes val iconRes: Int,
    val category: Category? = null,
    val aliases: List<String> = emptyList()
) {
    val browseUrl: String
        get() = category?.browseUrl.orEmpty()
}
