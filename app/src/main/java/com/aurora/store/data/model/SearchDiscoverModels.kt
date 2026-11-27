/*
 * Corus Store TV search discovery models.
 *
 * App previews are intentionally small: Search only needs enough metadata to
 * render a card and open app details, so persisting the full gplayapi App model
 * would waste preferences space and couple history to a volatile API shape.
 */

package com.aurora.store.data.model

import androidx.annotation.DrawableRes
import com.aurora.gplayapi.data.models.Category
import kotlinx.serialization.Serializable

@Serializable
data class CorusSearchApp(
    val packageName: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String? = null,
    val iconUrl: String? = null,
    // Default keeps previously persisted recent-search entries valid.
    val source: AppSource = AppSource.PLAY
)

data class CorusSearchCategory(
    val title: String,
    val subtitle: String,
    val imageUrl: String? = null,
    @DrawableRes val iconRes: Int,
    val category: Category? = null
)
