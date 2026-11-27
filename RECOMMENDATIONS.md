# Corus Store recommendation engine plan

Status: **implemented in v1.0.3**. The package-specific PVR Live entry was removed in v1.0.2.
Home, Apps, Games, and Search now rank the device-profile-scoped Play catalog on-device using local
signals and regional chart order.

## 1. Why the old behavior was wrong

The old TV catalog pinned `se.hedekonsult.pvrlive` in two places:

- `CorusTvCatalogPolicy` treated the package as authoritative TV-supported.
- `CorusCuratedPlayRepository` loaded it as the only curated entry with search aliases.
- `HomeDiscoverPage` and `AppsGamesScreen` put those curated apps ahead of chart results.

That guaranteed a front-row card on TVs where Play returns short TV rows, but it also meant the
same app stayed highlighted for every user, region, and search history. Corus should not permanently
privilege one publisher or package.

## 2. Product goal

Recommendations should be:

- **TV-safe** — every card must pass the existing Corus TV eligibility gate.
- **Personal** — ordered by what the viewer searches, installs, updates, and opens.
- **Regional** — popular apps come from official Play charts for the active region.
- **Fresh** — repeated cards decay; new candidates get discovery slots.
- **Private** — personal signals stay on the device; no profile is uploaded.
- **Stable** — the four tabs stay exactly `Home`, `Apps`, `Games`, `Updates`.

## 3. Guardrails that never change

- Package remains `com.aurora.store`; applicationId remains `com.corus.store`.
- Native Compose/Leanback TV UI, Corus palette, `2dp` focus ring, and `1.05` focus scale remain.
- One-tap install gates remain: install permission, tracker warning, paid confirmation, and PIN.
- `CorusTvCatalogPolicy` remains the hard TV-safety filter. Recommendation rows accept either its
  strict TV eligibility verdict or the same metadata/chart fallback Home already uses; both
  exclude mobile-only permissions and descriptions.
- Anonymous/guest mode works with regional and catalog signals only.
- microG remains the first native account path; WebView fallback remains for stock GMS.

## 4. Signals

### On-device personal signals

| Signal | Existing source | Use |
| --- | --- | --- |
| Recent searched apps | `SearchViewModel.recordRecentApp`, `Preferences.PREFERENCE_RECENT_SEARCH_APPS` | "Because you searched" rows and category affinity |
| Recent search terms | New local event log | Match delayed searches and category labels |
| Installed apps | `PackageManager` | Avoid recommending duplicates; infer stable categories |
| Downloads / installs | `DownloadDao` | Strong install intent and category affinity |
| Updates | `UpdateDao` | Apps the user actively maintains |
| Favourites | `FavouriteDao` | Explicit interest |
| App detail opens | New local event log | Interest without install |

All events carry a package name, category, source, timestamp, and count. Counts decay over 14 days.
Personal events are capped (for example 200 events / 8 recent apps) and cleared with app data.

### Regional signals

- Use the device locale for region by default.
- If signed in, optionally refine with the Play account country.
- Offer a manual region override in Settings; no location permission is requested.
- Fetch official Play top charts and category charts through `TopChartsHelper`/`CategoryHelper`.
- Cache chart data for 24 hours and fall back to the last successful cache offline.

## 5. Architecture

### Phase A — remove static curation (v1.0.2, done)

- `CorusTvCatalogPolicy`: no privileged package set; eligibility comes only from metadata.
- `CorusCuratedPlayRepository`: empty curated entry list; no hardcoded package/alias.
- `HomeDiscoverPage` / `AppsGamesScreen`: continue using Play chart data and TV filtering.

### Phase B — signal store (v1.0.3)

New file: `app/src/main/java/com/aurora/store/data/recommendation/CorusUserSignalStore.kt`

Responsibilities:

- Persist recent queries, app interactions, category counters, and last refresh time.
- Read existing `Preferences.PREFERENCE_RECENT_SEARCH_APPS` for backward compatibility.
- Provide `snapshot()` and `clear()`.
- Honor a `Personalized recommendations` preference.

### Phase C — regional catalog provider (v1.0.3)

New file: `app/src/main/java/com/aurora/store/data/recommendation/CorusRegionCatalogRepository.kt`

Responsibilities:

- Resolve region from locale, Play account country, or explicit override.
- Fetch app/game top charts and selected category charts.
- Cache results with TTL and deduplicate by package name.
- Expose `popularApps`, `popularGames`, and `categoryCandidates`.

### Phase D — ranking engine (v1.0.3)

New file: `app/src/main/java/com/aurora/store/data/recommendation/CorusRecommendationEngine.kt`

Candidate sources:

1. Regional top charts.
2. Category charts related to recent searches and installed apps.
3. Recently searched apps that are TV-eligible.
4. Apps similar by category/tags/developer to installed, downloaded, or updated apps.
5. Bundled GitHub/F-Droid catalog entries as direct-source candidates in Apps/Search only.

Score for each candidate:

```text
score = 0.30 * searchAffinity
      + 0.25 * categoryAffinity
      + 0.20 * installUpdateAffinity
      + 0.15 * regionalPopularity
      + 0.10 * freshness
      + explorationBonus
```

Rules:

- Hard-reject anything failing `CorusTvCatalogPolicy.isSupported` or
  `CorusTvCatalogPolicy.isCatalogFallback`.
- Hard-reject installed apps from generic recommendation rows.
- Cap three cards per category and two per developer in a single row.
- Reserve one slot in every five cards for fresh discovery.
- Decay previously shown cards for 24 hours so rows rotate.
- Keep explicit `Because you searched ...` and `Popular in <region>` rows separate from the
  general row.

### Phase E — UI integration (v1.0.3)

New files under `app/src/main/java/com/aurora/store/compose/ui/recommendation/`:

- `CorusRecommendationRows.kt` for reusable TV carousels.
- `CorusRecommendationViewModel.kt` under `viewmodel/recommendation/` to combine engine output,
  downloads, and navigation.

Surfaces:

- Home: `Recommended for you`, `Because you searched <term>`, `Popular in <region>`.
- Apps: ranked TV-safe app row above category charts.
- Games: ranked TV-safe game row above game charts.
- Search: recommendation strip when the query is empty; ranked results once a query exists.
- Settings: `Personalized recommendations` toggle, region override, and clear local signals.

All rows keep existing `2dp` focus ring, `1.05` scale, Corus spacing, and one-tap install flows.

## 6. Privacy and offline behavior

- No rule engine data leaves the device.
- No advertising identifiers or cloud profile are used.
- Region charts are fetched anonymously from official Play endpoints already used by Corus.
- Anonymous mode uses locale + chart data only.
- If ranking fails, show the last cached ranking, then the plain TV-filtered chart. There is no
  fallback to a pinned app.

## 7. Rollout

| Release | Scope |
| --- | --- |
| v1.0.2 | Remove hardcoded PVR Live; publish this plan |
| v1.0.3 | Signal store, region catalog provider, ranking engine, Home/Apps/Games/Search rows, Settings controls |
| v1.1.0 | Region override UI, tuning, A/B-free local evaluation |

## 8. Acceptance criteria

- No package name or publisher is hardcoded in `data/tv`.
- Home/Apps order changes after simulated search, install, and update signals.
- `Popular in <region>` changes with locale or manual override.
- No mobile-only app passes the TV gate.
- No duplicate installed app appears in a generic recommendation row.
- Rows rotate instead of pinning one app forever.
- Works in anonymous, microG, and WebView-fallback account modes.
- Four tabs, Corus palette, focus behavior, package/applicationId, and install gates are unchanged.
