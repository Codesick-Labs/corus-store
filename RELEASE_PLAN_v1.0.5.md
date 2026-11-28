# Corus Store — Release Plan v1.0.5

## Scope

- Version: `1.0.5` (`versionCode 82`).
- Preserve package `com.corus.store`, `targetSdk 30`, native Compose TV UI, four tabs,
  Corus palette, `2dp` focus ring, `1.05` focus scale, one-tap install gates, and
  GPL/Aurora attribution.
- GitHub listings must remain honest: no Play Protect, Play verification, Play ratings,
  or Play reviews claims.
- Existing tags `v1.0`, `v1.0.1`, `v1.0.2`, `v1.0.3`, `v1.0.4` are not overwritten.
- Publishing the tag/Release to GitHub requires explicit final confirmation. All
  preparation, build, signing, and device verification stay local until then.

## Category audit — findings

1. Home and Search do not share a category source.
   - Home renders five local chips from `HomeDiscoverPage.categoryFor()` and only reads
     `Category.Type.APPLICATION`.
   - Search renders six fixed specs from `SearchViewModel.CATEGORY_SPECS` and combines
     application and game categories.
   - Labels, aliases, counts, and icons differ, so the same-looking category can open a
     different Play browse URL.

2. Category clicks diverge.
   - Home chip can silently do nothing when the fuzzy title lookup fails.
   - Search tile falls back to a text query when its matched `Category` has no browse URL.
   - Results therefore differ even when the visible labels are similar.

3. Category browse results have no deterministic ordering.
   - `CategoryBrowseScreen` concatenates Play stream clusters in response order.
   - It does not apply Corus TV eligibility, category relevance, popularity, rating, or
     name tie-breakers.
   - `CategoriesPage` also uses raw Play API order and labels game categories as apps.

## Category rules — fixed for v1.0.5

A single canonical catalog owns the six TV categories:

1. Streaming & Video
2. Action & Arcade
3. Racing & Sports
4. Music & Podcasts
5. Family & Kids
6. Tools & Utilities

Rules:

- Home and Search render the same six entries with the same label, subtitle, icon,
  aliases, type, and `browseUrl`.
- Category matching walks the catalog aliases in priority order rather than Play's response
  order, so `Streaming & Video` prefers a video-player category over the broader
  `Entertainment` bucket.
- A category card opens the same category browse when Play supplied a non-blank browse
  URL. If Play supplied no browse URL, both surfaces use the same category-label text
  search fallback instead of Home silently doing nothing.
- Category browse results are deduplicated by package and ranked with
  `CorusTvCatalogPolicy`. Listings scoped by the selected Play category remain as secondary
  entries when they clear catalog fallback checks, even if the simplified listing omits a
  category label; only clear mobile-only/opposite-mode entries are removed.
- Sorting is deterministic:
  1. apps whose category/tags match the selected category aliases first
  2. explicitly TV-supported apps next, ahead of likely-TV fallback apps
  3. installs descending
  4. rating descending
  5. display name ascending
- Play stream members that lack explicit category metadata remain as secondary entries,
  so a correctly scoped Play category does not become an empty grid merely because the
  simplified listing model omits a category label.
- `CategoriesPage` lists all Play categories alphabetically and uses an app/game-aware
  subtitle.

## Included changes

- Shared Corus TV category catalog used by Home and Search.
- TV-eligibility cache is keyed by package plus mode, so a game cannot inherit an app
  eligibility result.
- Unified Home/Search category click to `Destination.CategoryBrowse`, carrying the
  canonical Corus title and key instead of Play's alias label.
- TV-aware and deterministic category-browse sorting with category-scoped fallback entries.
- Category stream parsing follows contents links from both Play payloads and drains
  continuation pages before publishing the final grid.
- Alphabetical category ordering on the Apps/Games category pages.
- Main TV navbar is the first item of each page's scrollable content, not pinned to the
  screen. It keeps reserved space, has no dark fill, and scrolls away with the page; users
  scroll back to the top to switch tabs. There is no hide/show animation.
- Navbar has no full-width dark bar or account pill fill. The Home/Apps/Games/Updates pill
  containers and utility icon circles remain. Selection and focus rely on text colour and the
  2 dp focus ring.
- Page content starts below the Home/Search navbar, while the navbar itself has no dark fill.
- Search discovery header uses a compact field and lighter surface so it no longer appears
  as a full-width dark strip; filter chips and category tiles remain reachable.
- Notifications, Updates, and the navbar badge share `UpdateHelper.updates`; notification
  read state is persisted locally.
- The extra 16 dp bottom clearance was removed and the system navigation bar is transparent
  (hidden on TV), so there is no overlapping dark line at the footer.

## Build and verification

1. `JAVA_HOME=C:\Program Files\Java\jdk-21`
2. `.\gradlew.bat assembleVanillaRelease --no-daemon`
3. Sign with `app/testkey.jks` (alias/password `testkey`).
4. Verify APK metadata with `aapt dump badging`.
5. Install on STB `192.168.1.128:5555` via ADB.
6. Verify:
   - Home and Search show the same six category labels/order.
   - Streaming, Games, Music, Family, and Utilities cards open the same browse URL and
     retain their canonical Corus title/key on the category page from either surface.
   - Category results are non-empty where Play supplies scoped listings and follow the
     fixed sort; metadata-poor category listings remain as secondary entries.
   - Filter chips, category rows, and first app row remain visible, with no full-width dark
     search-field strip and no overlapping dark footer line.
   - Home/Apps/Games/Updates are present at the top of each page and scroll away with the
     page; scrolling back up restores them. The navbar keeps its own space with no dark bar
     fill behind it.
   - Updates and Notifications agree on the update count; notification read state survives
     returning Home.
   - No fatal/ANR/crash in logcat.
7. Restore STB animation scales to `1`.

## Git and GitHub

- Commit locally on `corus-main`.
- Create local tag `v1.0.5` only after successful verification.
- Do not push or publish until the user explicitly confirms GitHub publication.
- Release assets: signed vanilla APK, `SHA256SUMS.txt`, generated `updates.json`,
  `CHANGELOG`, `LICENSE`, license/notices, `DISTRIBUTION.md`, `DISCLAIMER.md`, `POLICY.md`,
  and `RECOMMENDATIONS.md`.
