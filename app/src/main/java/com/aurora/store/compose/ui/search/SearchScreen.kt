/*
 * Corus Store TV frontend — compact Corus Search & Categories screen.
 *
 * The global pager is kept, but the search-specific title line was removed and
 * the filter chips now share the search field's row. This gives result cards
 * the vertical space they need on a 10-foot screen.
 */

package com.aurora.store.compose.ui.search

import android.content.Context
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.aurora.extensions.emptyPagingItems
import com.aurora.gplayapi.SearchSuggestEntry
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.composable.ContainedLoadingIndicator
import com.aurora.store.compose.composable.CorusAppCard
import com.aurora.store.compose.composable.CorusCategoryTile
import com.aurora.store.compose.composable.CorusFilterChip
import com.aurora.store.compose.composable.CorusFilterRow
import com.aurora.store.compose.composable.CorusIconAction
import com.aurora.store.compose.composable.CorusMainTopBar
import com.aurora.store.compose.composable.CorusSearchResultCard
import com.aurora.store.compose.composable.CorusTv
import com.aurora.store.compose.composable.CorusTvCatalog
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.corusFocusSurface
import com.aurora.store.compose.composable.corusTvClickable
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.commons.MoreSheet
import com.aurora.store.compose.ui.voice.VoiceSearchOverlay
import com.aurora.store.data.model.AppKey
import com.aurora.store.data.model.AppSource
import com.aurora.store.data.model.CorusSearchApp
import com.aurora.store.data.model.CorusTvCategory
import com.aurora.store.data.model.SearchFilter
import com.aurora.store.data.model.appSource
import com.aurora.store.viewmodel.commons.MoreViewModel
import com.aurora.store.viewmodel.search.SearchViewModel
import kotlin.random.Random
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

private const val CATEGORY_COLUMNS = 3

@Composable
fun SearchScreen(
    initialQuery: String? = null,
    viewModel: SearchViewModel = hiltViewModel(),
    moreViewModel: MoreViewModel = hiltViewModel(),
    onNavigateTo: (Destination) -> Unit = {}
) {
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val results = viewModel.apps.collectAsLazyPagingItems()
    val fdroidResults by viewModel.fdroidResults.collectAsStateWithLifecycle()
    val githubResults by viewModel.githubResults.collectAsStateWithLifecycle()
    val recentApps by viewModel.recentApps.collectAsStateWithLifecycle()
    val recommendedApps by viewModel.recommendedApps.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val account by moreViewModel.accountPresentation.collectAsStateWithLifecycle()
    var showMoreSheet by rememberSaveable { mutableStateOf(false) }

    val accountLabel = if (account.isAnonymous) {
        stringResource(R.string.account_anonymous)
    } else {
        account.displayName?.takeIf { it.isNotBlank() }
            ?: account.email.ifBlank { stringResource(R.string.account_google) }
    }

    if (showMoreSheet) {
        MoreSheet(
            viewModel = moreViewModel,
            onDismiss = { showMoreSheet = false },
            onNavigateTo = { destination ->
                showMoreSheet = false
                onNavigateTo(destination)
            }
        )
    }

    val onSearchCallback = remember<(String) -> Unit> { { query -> viewModel.search(query) } }
    val onFetchSuggestionsCallback =
        remember<(String) -> Unit> { { query -> viewModel.fetchSuggestions(query) } }
    val onAppCallback = remember<(App) -> Unit> {
        { app ->
            viewModel.recordRecentApp(app)
            onNavigateTo(Destination.AppDetails(app.packageName, app.appSource()))
        }
    }
    val onSearchAppCallback = remember<(CorusSearchApp) -> Unit> {
        { app ->
            viewModel.recordRecentApp(app)
            onNavigateTo(Destination.AppDetails(app.packageName, app.source))
        }
    }

    ScreenContent(
        initialQuery = initialQuery,
        suggestions = suggestions,
        results = results,
        fdroidResults = fdroidResults,
        githubResults = githubResults,
        recentApps = recentApps,
        recommendedApps = recommendedApps,
        categories = categories,
        onSearch = onSearchCallback,
        onFetchSuggestions = onFetchSuggestionsCallback,
        onFilter = { filter -> viewModel.filterResults(filter) },
        onNavigateTo = onNavigateTo,
        onAppClick = onAppCallback,
        onSearchAppClick = onSearchAppCallback,
        accountLabel = accountLabel,
        accountAvatarUrl = account.avatarUrl,
        onMore = { showMoreSheet = true }
    )
}

@Composable
@OptIn(FlowPreview::class)
private fun ScreenContent(
    initialQuery: String? = null,
    suggestions: List<SearchSuggestEntry> = emptyList(),
    results: LazyPagingItems<App> = emptyPagingItems(),
    fdroidResults: List<App> = emptyList(),
    githubResults: List<App> = emptyList(),
    recentApps: List<CorusSearchApp> = emptyList(),
    recommendedApps: List<CorusSearchApp> = emptyList(),
    categories: List<CorusTvCategory> = emptyList(),
    onFetchSuggestions: (String) -> Unit = {},
    onSearch: (String) -> Unit = {},
    onFilter: (filter: SearchFilter) -> Unit = {},
    onNavigateTo: (Destination) -> Unit = {},
    onAppClick: (App) -> Unit = {},
    onSearchAppClick: (CorusSearchApp) -> Unit = {},
    accountLabel: String = stringResource(R.string.account_anonymous),
    accountAvatarUrl: String? = null,
    onMore: () -> Unit = {}
) {
    val initialQueryTrimmed = initialQuery?.trim().orEmpty()
    var query by rememberSaveable(initialQueryTrimmed) {
        mutableStateOf(initialQueryTrimmed)
    }
    var isSearching by rememberSaveable(initialQueryTrimmed) {
        mutableStateOf(initialQueryTrimmed.isNotBlank())
    }
    var showVoiceSearch by rememberSaveable { mutableStateOf(false) }
    var selectedFilter by rememberSaveable { mutableStateOf(0) }

    LaunchedEffect(initialQueryTrimmed) {
        if (initialQueryTrimmed.isNotBlank()) onSearch(initialQueryTrimmed)
    }

    LaunchedEffect(Unit) {
        snapshotFlow { query }
            .debounce(250L)
            .distinctUntilChanged()
            .collectLatest { value -> onFetchSuggestions(value) }
    }

    fun onRequestSearch(value: String) {
        val trimmed = value.trim()
        query = trimmed
        if (trimmed.isBlank()) {
            isSearching = false
            onSearch("")
            return
        }
        onSearch(trimmed)
        isSearching = true
    }

    val onFilterSelected = remember<(Int) -> Unit>(onFilter) {
        { index ->
            selectedFilter = index
            onFilter(
                when (index) {
                    1 -> SearchFilter(onlyApps = true)
                    2 -> SearchFilter(onlyGames = true)
                    3 -> SearchFilter(isFree = true)
                    4 -> SearchFilter(gamepadSupported = true)
                    else -> SearchFilter()
                }
            )
        }
    }

    // The navbar is the first item of the page's scrollable content: it scrolls away
    // with the page instead of staying pinned to the screen, and has no dark fill.
    val searchTopBar: @Composable () -> Unit = {
        CorusMainTopBar(
            labels = listOf(
                stringResource(R.string.title_home),
                stringResource(R.string.title_apps),
                stringResource(R.string.title_games),
                stringResource(R.string.title_updates)
            ),
            selectedTabIndex = -1,
            onSearch = { onRequestSearch(query) },
            onDownloads = { onNavigateTo(Destination.Downloads) },
            onLibrary = { onNavigateTo(Destination.Installed) },
            onNotifications = { onNavigateTo(Destination.Notifications) },
            accountLabel = accountLabel,
            accountAvatarUrl = accountAvatarUrl,
            onMore = onMore,
            onTabClick = { index ->
                when (index) {
                    0 -> onNavigateTo(Destination.Main(initialTab = -1))
                    1 -> onNavigateTo(Destination.Main(initialTab = 0))
                    2 -> onNavigateTo(Destination.Main(initialTab = 1))
                    3 -> onNavigateTo(Destination.Main(initialTab = 2))
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        if (!isSearching) {
            SearchDiscoveryContent(
                header = searchTopBar,
                query = query,
                suggestions = suggestions,
                selectedFilter = selectedFilter,
                recentApps = recentApps,
                recommendedApps = recommendedApps,
                categories = categories,
                onQueryChange = { value ->
                    query = value
                    isSearching = false
                },
                onRequestSearch = ::onRequestSearch,
                onVoiceSearch = { showVoiceSearch = true },
                onFilterSelected = onFilterSelected,
                onSearchAppClick = onSearchAppClick,
                onCategoryClick = { category ->
                    val browseCategory = category.category
                    if (browseCategory != null && browseCategory.browseUrl.isNotBlank()) {
                        onNavigateTo(
                            Destination.CategoryBrowse(
                                category = browseCategory,
                                title = category.title,
                                key = category.key
                            )
                        )
                    } else {
                        onRequestSearch(category.title)
                    }
                }
            )
        } else {
            SearchResultsContent(
                header = searchTopBar,
                query = query,
                suggestions = suggestions,
                results = results,
                fdroidResults = fdroidResults,
                githubResults = githubResults,
                selectedFilter = selectedFilter,
                onQueryChange = { value -> query = value },
                onRequestSearch = ::onRequestSearch,
                onVoiceSearch = { showVoiceSearch = true },
                onFilterSelected = onFilterSelected,
                recommendedApps = recommendedApps,
                onAppClick = onAppClick,
                onSearchAppClick = onSearchAppClick
            )
        }
    }

    if (showVoiceSearch) {
        VoiceSearchOverlay(
            initialQuery = query,
            onDismiss = { showVoiceSearch = false },
            onSearch = { value ->
                showVoiceSearch = false
                onRequestSearch(value)
            }
        )
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onRequestSearch: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fieldFocused by remember { mutableStateOf(false) }
    var lastSubmitAt by remember { mutableStateOf(0L) }
    val fieldShape = RoundedCornerShape(CorusRadius.Full)
    val submit by rememberUpdatedState(onRequestSearch)
    val change by rememberUpdatedState(onQueryChange)
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val highlightColor = MaterialTheme.colorScheme.primary.toArgb()

    fun submitOnce(value: String) {
        val now = System.currentTimeMillis()
        if (now - lastSubmitAt < 400L) return
        lastSubmitAt = now
        submit(value)
    }

    Row(
        modifier = modifier
            .height(CorusSize.SearchCompactHeight)
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                val isSubmit = event.key == Key.DirectionCenter ||
                    event.key == Key.Enter ||
                    native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                    native.keyCode == KeyEvent.KEYCODE_ENTER ||
                    native.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                if (isSubmit && event.type == KeyEventType.KeyDown) {
                    submitOnce(query)
                    true
                } else {
                    false
                }
            }
            .corusFocusSurface(
                focused = fieldFocused,
                shape = fieldShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
            .padding(horizontal = CorusSpace.GutterMD),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_round_search),
            contentDescription = stringResource(R.string.action_search),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .width(18.dp)
                .corusTvClickable(enabled = query.isNotBlank(), onClick = {
                    submitOnce(query)
                })
        )
        AndroidView(
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { fieldFocused = it.isFocused },
            factory = { context ->
                EditText(context).apply {
                    isSingleLine = true
                    inputType = InputType.TYPE_CLASS_TEXT
                    imeOptions = EditorInfo.IME_ACTION_SEARCH
                    background = null
                    hint = context.getString(R.string.corus_search_placeholder)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, CorusType.BodyMd.fontSize.value)
                    addTextChangedListener(object : TextWatcher {
                        override fun beforeTextChanged(
                            s: CharSequence?,
                            start: Int,
                            count: Int,
                            after: Int
                        ) = Unit

                        override fun onTextChanged(
                            s: CharSequence?,
                            start: Int,
                            before: Int,
                            count: Int
                        ) = Unit

                        override fun afterTextChanged(s: Editable?) {
                            change(s?.toString().orEmpty())
                        }
                    })
                    setOnEditorActionListener { _, actionId, event ->
                        if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                            event?.keyCode == KeyEvent.KEYCODE_ENTER ||
                            event?.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                        ) {
                            submitOnce(text?.toString().orEmpty())
                            true
                        } else {
                            false
                        }
                    }
                    setOnKeyListener { _, keyCode, event ->
                        if (event.action == KeyEvent.ACTION_DOWN &&
                            (keyCode == KeyEvent.KEYCODE_ENTER ||
                                keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER)
                        ) {
                            submitOnce(text?.toString().orEmpty())
                            true
                        } else {
                            false
                        }
                    }
                    setOnFocusChangeListener { _, hasFocus ->
                        fieldFocused = hasFocus
                        if (hasFocus) {
                            val inputMethodManager =
                                context.getSystemService(Context.INPUT_METHOD_SERVICE) as?
                                    InputMethodManager
                            post {
                                inputMethodManager?.hideSoftInputFromWindow(windowToken, 0)
                            }
                        }
                    }
                }
            },
            update = { editText ->
                if (editText.text?.toString() != query) {
                    editText.setText(query)
                }
                editText.setTextColor(textColor)
                editText.setHintTextColor(hintColor)
                editText.highlightColor = highlightColor
            }
        )
        CorusIconAction(
            iconRes = R.drawable.ic_mic,
            labelRes = R.string.title_voice_search,
            size = 32.dp,
            onClick = onVoiceSearch
        )
    }
}

@Composable
private fun SearchSuggestions(
    suggestions: List<SearchSuggestEntry>,
    query: String,
    onRequestSearch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (suggestions.isEmpty() || query.isBlank()) return

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        items(items = suggestions.take(5), key = { it.title.lowercase() }) { suggestion ->
            CorusFilterChip(
                label = suggestion.title,
                selected = false,
                onClick = { onRequestSearch(suggestion.title) }
            )
        }
    }
}

@Composable
private fun SearchFilters(
    selectedFilter: Int,
    onFilterSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = CorusSpace.PageMargin)
) {
    val labels = listOf(
        stringResource(R.string.corus_all),
        stringResource(R.string.title_apps),
        stringResource(R.string.title_games),
        stringResource(R.string.details_free),
        stringResource(R.string.corus_gamepad_supported)
    )
    CorusFilterRow(
        labels = labels,
        selectedIndex = selectedFilter,
        modifier = modifier,
        contentPadding = contentPadding,
        onFilterSelected = onFilterSelected
    )
}

@Composable
private fun SearchHeader(
    query: String,
    suggestions: List<SearchSuggestEntry>,
    selectedFilter: Int,
    onQueryChange: (String) -> Unit,
    onRequestSearch: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onFilterSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        // The old 1.1f/1f split squeezed the filter row and clipped the last
        // chip ("Gamepad supported") on the STB. Full-width rows keep both the
        // search field and every filter reachable.
        SearchField(
            query = query,
            onQueryChange = onQueryChange,
            onRequestSearch = onRequestSearch,
            onVoiceSearch = onVoiceSearch,
            modifier = Modifier.width(CorusSize.SearchFieldWidth)
        )
        SearchFilters(
            selectedFilter = selectedFilter,
            onFilterSelected = onFilterSelected,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(0.dp)
        )
        SearchSuggestions(
            suggestions = suggestions,
            query = query,
            onRequestSearch = onRequestSearch
        )
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun SearchDiscoveryContent(
    header: @Composable () -> Unit,
    query: String,
    suggestions: List<SearchSuggestEntry>,
    selectedFilter: Int,
    recentApps: List<CorusSearchApp>,
    recommendedApps: List<CorusSearchApp>,
    categories: List<CorusTvCategory>,
    onQueryChange: (String) -> Unit,
    onRequestSearch: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onFilterSelected: (Int) -> Unit,
    onSearchAppClick: (CorusSearchApp) -> Unit,
    onCategoryClick: (CorusTvCategory) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        header()

        SearchHeader(
            query = query,
            suggestions = suggestions,
            selectedFilter = selectedFilter,
            onQueryChange = onQueryChange,
            onRequestSearch = onRequestSearch,
            onVoiceSearch = onVoiceSearch,
            onFilterSelected = onFilterSelected,
            modifier = Modifier.padding(horizontal = CorusSpace.PageMargin)
        )

        Column(
            modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
        ) {
            Text(
                text = stringResource(R.string.search_categories),
                style = CorusType.HeadlineMd,
                color = MaterialTheme.colorScheme.onSurface
            )
            // Intrinsic rows instead of a hard-coded LazyVerticalGrid height. The old
            // 132 dp tile calculation left no room for the app rows below on the STB.
            Column(
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                categories.chunked(CATEGORY_COLUMNS).forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                    ) {
                        row.forEach { category ->
                            CorusCategoryTile(
                                modifier = Modifier.weight(1f),
                                label = category.title,
                                subtitle = category.subtitle,
                                imageUrl = category.imageUrl,
                                iconRes = category.iconRes,
                                onClick = { onCategoryClick(category) }
                            )
                        }
                        repeat(CATEGORY_COLUMNS - row.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (recentApps.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                Text(
                    text = stringResource(R.string.search_recent_apps),
                    style = CorusType.HeadlineMd,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    maxItemsInEachRow = 4,
                    horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                ) {
                    recentApps.take(4).forEach { app ->
                        CorusAppCard(
                            modifier = Modifier.width(CorusTv.CardWidth),
                            title = app.title,
                            subtitle = app.subtitle,
                            iconUrl = app.thumbnailUrl,
                            fallbackIconUrl = app.iconUrl,
                            onClick = { onSearchAppClick(app) }
                        )
                    }
                }
            }
        }

        if (recommendedApps.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
            ) {
                Text(
                    text = stringResource(R.string.corus_recommended),
                    style = CorusType.HeadlineMd,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    maxItemsInEachRow = 4,
                    horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                ) {
                    recommendedApps.take(4).forEach { app ->
                        CorusAppCard(
                            modifier = Modifier.width(CorusTv.CardWidth),
                            title = app.title,
                            subtitle = app.subtitle,
                            iconUrl = app.thumbnailUrl,
                            fallbackIconUrl = app.iconUrl,
                            onClick = { onSearchAppClick(app) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun SearchResultsContent(
    header: @Composable () -> Unit,
    query: String,
    suggestions: List<SearchSuggestEntry>,
    results: LazyPagingItems<App>,
    fdroidResults: List<App> = emptyList(),
    githubResults: List<App> = emptyList(),
    recommendedApps: List<CorusSearchApp> = emptyList(),
    selectedFilter: Int,
    onQueryChange: (String) -> Unit,
    onRequestSearch: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onFilterSelected: (Int) -> Unit,
    onAppClick: (App) -> Unit,
    onSearchAppClick: (CorusSearchApp) -> Unit = {}
) {
    LazyVerticalGrid(
        modifier = Modifier.fillMaxSize(),
        columns = GridCells.Adaptive(minSize = CorusTv.GridCardMinWidth),
        contentPadding = PaddingValues(
            start = CorusSpace.PageMargin,
            end = CorusSpace.PageMargin,
            bottom = CorusSpace.PageMargin
        ),
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            header()
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            SearchHeader(
                query = query,
                suggestions = suggestions,
                selectedFilter = selectedFilter,
                onQueryChange = onQueryChange,
                onRequestSearch = onRequestSearch,
                onVoiceSearch = onVoiceSearch,
                onFilterSelected = onFilterSelected
            )
        }

        if (recommendedApps.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
                ) {
                    Text(
                        text = stringResource(R.string.corus_because_you_searched, query),
                        style = CorusType.HeadlineMd,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        maxItemsInEachRow = 4,
                        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
                        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                    ) {
                        recommendedApps.take(4).forEach { app ->
                            CorusAppCard(
                                modifier = Modifier.width(CorusTv.CardWidth),
                                title = app.title,
                                subtitle = app.subtitle,
                                iconUrl = app.thumbnailUrl,
                                fallbackIconUrl = app.iconUrl,
                                onClick = { onSearchAppClick(app) }
                            )
                        }
                    }
                }
            }
        }

        val refreshState = results.loadState.refresh
        val hasCatalogResults = fdroidResults.isNotEmpty() || githubResults.isNotEmpty()
        when {
            refreshState is LoadState.Loading && !hasCatalogResults ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ContainedLoadingIndicator()
                }

            refreshState is LoadState.Error && !hasCatalogResults ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                    ) {
                        Placeholder(
                            painter = painterResource(R.drawable.ic_refresh),
                            message = stringResource(R.string.error),
                            actionLabel = stringResource(R.string.action_retry),
                            onAction = { results.retry() }
                        )
                    }
                }

            results.itemCount == 0 && !hasCatalogResults ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                    ) {
                        Placeholder(
                            painter = painterResource(R.drawable.ic_disclaimer),
                            message = stringResource(R.string.no_apps_available)
                        )
                    }
                }

            else -> {
                if (refreshState is LoadState.Loading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ContainedLoadingIndicator()
                    }
                }
                if (refreshState is LoadState.Error) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                        ) {
                            Placeholder(
                                painter = painterResource(R.drawable.ic_refresh),
                                message = stringResource(R.string.error),
                                actionLabel = stringResource(R.string.action_retry),
                                onAction = { results.retry() }
                            )
                        }
                    }
                }

                if (fdroidResults.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.corus_fdroid_results),
                            style = CorusType.HeadlineMd,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    gridItems(
                        items = fdroidResults,
                        key = { app -> AppKey(app.packageName, AppSource.FDROID).value }
                    ) { app ->
                        CorusSearchResultCard(
                            title = app.displayName,
                            subtitle = app.developerName,
                            meta = buildString {
                                append(stringResource(R.string.corus_source_fdroid))
                                if (app.versionName.isNotBlank()) {
                                    append("  •  ").append(app.versionName)
                                }
                            },
                            iconUrl = app.iconArtwork.url,
                            fallbackIconUrl = app.iconArtwork.url,
                            onClick = { onAppClick(app) }
                        )
                    }
                }

                if (githubResults.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.corus_github_results),
                            style = CorusType.HeadlineMd,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    gridItems(
                        items = githubResults,
                        key = { app -> AppKey(app.packageName, AppSource.GITHUB).value }
                    ) { app ->
                        CorusSearchResultCard(
                            title = app.displayName,
                            subtitle = app.developerName,
                            meta = buildString {
                                append(stringResource(R.string.corus_source_github))
                                if (app.versionName.isNotBlank()) {
                                    append("  •  ").append(app.versionName)
                                }
                            },
                            iconUrl = app.iconArtwork.url,
                            fallbackIconUrl = app.iconArtwork.url,
                            onClick = { onAppClick(app) }
                        )
                    }
                }

                gridItems(
                    items = (0 until results.itemCount).toList(),
                    key = { resultIndex ->
                        results[resultIndex]?.let { app ->
                            AppKey(app.packageName, app.appSource()).value
                        } ?: resultIndex
                    }
                ) { resultIndex ->
                    results[resultIndex]?.let { app ->
                        CorusSearchResultCard(
                            title = app.displayName,
                            subtitle = app.developerName,
                            meta = buildString {
                                if (app.labeledRating.isNotBlank()) {
                                    append("★ ").append(app.labeledRating).append("  •  ")
                                }
                                append(
                                    stringResource(
                                        if (app.isFree) R.string.details_free else R.string.details_paid
                                    )
                                )
                            },
                            iconUrl = CorusTvCatalog.thumbnailUrl(app) ?: app.iconArtwork.url,
                            fallbackIconUrl = app.iconArtwork.url,
                            onClick = { onAppClick(app) }
                        )
                    }
                }
            }
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@PreviewScreenSizes
@Composable
private fun SearchScreenPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    val apps = List(10) { app.copy(id = Random.nextInt()) }
    val results = MutableStateFlow(PagingData.from(apps)).collectAsLazyPagingItems()
    ScreenContent(results = results)
}
