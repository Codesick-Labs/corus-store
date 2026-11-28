/*
 * Corus Store canonical TV category catalog.
 *
 * Home and Search must not invent their own category lists. This file owns the six
 * Corus TV categories, their Play aliases, artwork fallback, and the sorting policy
 * used after a Play category browse URL is opened.
 */

package com.aurora.store.data.tv

import android.content.Context
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Category
import com.aurora.store.R
import com.aurora.store.data.model.CorusTvCategory
import java.util.Locale

object CorusCategoryCatalog {

    private data class Spec(
        val key: String,
        val labelRes: Int,
        val aliases: List<String>,
        val type: Category.Type,
        val iconRes: Int
    )

    private val SPECS = listOf(
        Spec(
            key = "streaming",
            labelRes = R.string.corus_streaming_video,
            aliases = listOf(
                "video players & editors",
                "video players",
                "movies & tv",
                "streaming",
                "video",
                "entertainment"
            ),
            type = Category.Type.APPLICATION,
            iconRes = R.drawable.ic_category_video
        ),
        Spec(
            key = "action_arcade",
            labelRes = R.string.corus_action_arcade,
            aliases = listOf("action & adventure", "action", "adventure", "arcade"),
            type = Category.Type.GAME,
            iconRes = R.drawable.ic_category_games
        ),
        Spec(
            key = "racing_sports",
            labelRes = R.string.corus_racing_sports,
            aliases = listOf("racing", "sports"),
            type = Category.Type.GAME,
            iconRes = R.drawable.ic_category_racing
        ),
        Spec(
            key = "music_podcasts",
            labelRes = R.string.corus_music_podcasts,
            aliases = listOf("music & audio", "music and audio", "music", "audio", "podcasts"),
            type = Category.Type.APPLICATION,
            iconRes = R.drawable.ic_category_music
        ),
        Spec(
            key = "family_kids",
            labelRes = R.string.corus_family_kids,
            aliases = listOf("family & kids", "family", "kids", "education"),
            type = Category.Type.GAME,
            iconRes = R.drawable.ic_category_family
        ),
        Spec(
            key = "tools_utilities",
            labelRes = R.string.corus_tools_utilities,
            aliases = listOf("tools & utilities", "tools", "utilities"),
            type = Category.Type.APPLICATION,
            iconRes = R.drawable.ic_category_tools
        )
    )

    private val GAME_TITLE_HINTS = listOf(
        "game", "action", "adventure", "arcade", "racing", "sports",
        "family", "kids", "puzzle", "role playing", "simulation"
    )

    private val APP_TITLE_HINTS = listOf(
        "tools", "utilities", "productivity", "video", "music", "audio",
        "entertainment", "media", "browser", "file", "weather", "education"
    )

    /**
     * Placeholder entries shown before Play returns its category list. They use the
     * same keys, labels, icons, and aliases as the fetched state.
     */
    fun default(context: Context): List<CorusTvCategory> = SPECS.map { spec ->
        CorusTvCategory(
            key = spec.key,
            title = context.getString(spec.labelRes),
            subtitle = context.getString(spec.type.subtitleRes()),
            iconRes = spec.iconRes,
            aliases = spec.aliases
        )
    }

    /**
     * Builds the same six category tiles for Home and Search. Matching is type-first
     * so a game category cannot silently reuse an application browse URL.
     */
    fun build(
        context: Context,
        appCategories: List<Category>,
        gameCategories: List<Category>
    ): List<CorusTvCategory> {
        val used = HashSet<String>()

        return SPECS.map { spec ->
            val typed = if (spec.type == Category.Type.GAME) gameCategories else appCategories
            // Choose by alias priority, not by the order Play happened to return. For
            // example, Streaming & Video must prefer Video Players & Editors over the
            // much broader Entertainment bucket, which returned almost no TV apps.
            val match = spec.aliases.firstNotNullOfOrNull { alias ->
                typed.firstOrNull { category ->
                    category.matchesCorusAlias(alias) && category.key() !in used
                }
            }
            if (match != null) used += match.key()

            CorusTvCategory(
                key = spec.key,
                title = context.getString(spec.labelRes),
                subtitle = context.getString((match?.type ?: spec.type).subtitleRes()),
                imageUrl = match?.imageUrl?.takeIf { it.isNotBlank() },
                iconRes = spec.iconRes,
                category = match,
                aliases = spec.aliases
            )
        }
    }

    fun aliasesFor(title: String, key: String? = null): List<String> {
        val spec = specForKey(key) ?: specForTitle(title)
        val normalized = title.lowercase(Locale.getDefault())
        return if (spec != null) {
            (spec.aliases + spec.key + normalized).distinct()
        } else {
            listOf(normalized)
        }
    }

    fun modeFor(title: String, key: String? = null): CorusTvMode {
        val spec = specForKey(key) ?: specForTitle(title)
        if (spec != null) {
            return if (spec.type == Category.Type.GAME) CorusTvMode.GAMES else CorusTvMode.APPS
        }
        val normalized = title.lowercase(Locale.getDefault())
        return if (GAME_TITLE_HINTS.any(normalized::contains)) {
            CorusTvMode.GAMES
        } else {
            CorusTvMode.APPS
        }
    }

    /**
     * Fixed category-browse ordering: category relevance, explicit TV support,
     * installs, rating, then name. Play stream order is only the input order and is
     * never used as the final display order.
     *
     * The Play URL is already category-scoped. A listing without category tags is kept
     * as a secondary entry when it clears the catalog fallback checks; dropping every
     * metadata-poor listing was what produced one-card and empty category screens.
     */
    fun filterAndSort(
        apps: List<App>,
        categoryTitle: String,
        categoryKey: String? = null
    ): List<App> {
        val aliases = aliasesFor(categoryTitle, categoryKey)
        val mode = modeFor(categoryTitle, categoryKey)

        val ranked = apps
            .distinctBy { it.packageName }
            .mapNotNull { app ->
                val categoryMatch = app.matchesCategory(aliases, categoryTitle)
                val evaluation = CorusTvCatalogPolicy.evaluate(app, mode)
                val explicitTv = evaluation.reason == CorusTvEligibility.SUPPORTED ||
                    evaluation.reason == CorusTvEligibility.LISTING_SIGNAL
                val catalogFallback = CorusTvCatalogPolicy.isCatalogFallback(app, CorusTvMode.ANY)
                val modeConsistent = mode == CorusTvMode.ANY || !app.contradictsMode(mode)
                if (!evaluation.supported && !(catalogFallback && modeConsistent)) {
                    return@mapNotNull null
                }
                RankedApp(
                    app = app,
                    categoryMatch = categoryMatch,
                    explicitTv = explicitTv,
                    sortName = app.displayName.ifBlank { app.packageName }
                        .lowercase(Locale.getDefault())
                )
            }

        return ranked.sortedWith(
            compareByDescending<RankedApp> { it.categoryMatch }
                .thenByDescending { it.explicitTv }
                .thenByDescending { it.app.installs }
                .thenByDescending { it.app.rating.average }
                .thenBy { it.sortName }
        ).map { it.app }
    }

    private data class RankedApp(
        val app: App,
        val categoryMatch: Boolean,
        val explicitTv: Boolean,
        val sortName: String
    )

    private fun specForTitle(title: String): Spec? {
        val normalized = title.lowercase(Locale.getDefault())
        return SPECS.firstOrNull { spec ->
            spec.aliases.any { alias -> normalized == alias || normalized.contains(alias) }
        }
    }

    private fun specForKey(key: String?): Spec? {
        if (key.isNullOrBlank()) return null
        return SPECS.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }

    private fun Category.matchesCorusAlias(alias: String): Boolean {
        val normalized = title.lowercase(Locale.getDefault())
        val needle = alias.lowercase(Locale.getDefault())
        return normalized == needle || normalized.contains(needle)
    }

    private fun Category.key(): String = browseUrl.ifBlank {
        "${type.name}:${title.lowercase(Locale.getDefault())}"
    }

    private fun App.matchesCategory(aliases: List<String>, title: String): Boolean {
        val metadata = listOfNotNull(categoryName) + tags.mapNotNull { it.name }
        val normalized = metadata.joinToString(" ").lowercase(Locale.getDefault())
        if (normalized.isBlank()) return false
        val selected = title.lowercase(Locale.getDefault())
        return aliases.any(normalized::contains) || normalized.contains(selected)
    }

    /**
     * Play's simplified stream listing often omits `categoryName` and tags for a
     * category-scoped game. Only reject a fallback entry when metadata explicitly
     * says it belongs to the opposite catalog mode.
     */
    private fun App.contradictsMode(mode: CorusTvMode): Boolean {
        val metadata = (listOfNotNull(categoryName) + tags.mapNotNull { it.name })
            .joinToString(" ")
            .lowercase(Locale.getDefault())
        if (metadata.isBlank()) return false
        val looksLikeGame = GAME_TITLE_HINTS.any(metadata::contains)
        val looksLikeApp = APP_TITLE_HINTS.any(metadata::contains)
        return when (mode) {
            CorusTvMode.GAMES -> !looksLikeGame && looksLikeApp
            CorusTvMode.APPS -> looksLikeGame && !looksLikeApp
            CorusTvMode.ANY -> false
        }
    }

    private fun App.hasExplicitTvSupport(mode: CorusTvMode): Boolean {
        val reason = CorusTvCatalogPolicy.evaluate(this, mode).reason
        return reason == CorusTvEligibility.SUPPORTED ||
            reason == CorusTvEligibility.LISTING_SIGNAL
    }

    private fun Category.Type.subtitleRes(): Int = when (this) {
        Category.Type.GAME -> R.string.title_games
        else -> R.string.title_apps
    }
}
