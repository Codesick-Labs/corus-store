<div align="center">
  <img src="app/src/main/res/drawable-nodpi/corus_navbar_logo.png" width="420" alt="Corus Store logo">
</div>

# Corus Store

Released by [Codesick Labs](https://github.com/Codesick-Labs).

**First public release: Corus Store 1.0** — version code `77`, tag `v1.0`.

**Current patch: Corus Store 1.0.5** — version code `82`, tag `v1.0.5`.

Corus Store is a native Android TV catalog client with a remote-first interface for the living room.
It brings browsing, search, app details, updates, downloads, and one-tap installs into a clean
blue, white, black, and grey storefront designed around D-pad navigation.

The interface is original Corus work. No platform logos, robot marks, or third-party brand artwork
are used in Corus-owned chrome.

## What's new in 1.0

- First stable public release from Codesick Labs.
- Native Compose/Leanback TV UI with exactly four pager tabs: `Home`, `Apps`, `Games`, `Updates`.
- Cold Leanback launch always lands on `Home`; legacy tab preferences map to `0=Apps`, `1=Games`,
  `2=Updates`.
- Corus-only visual system: transparent logo, blue/white/black/grey palette, `2dp` focus ring, and
  `1.05` focused scale.
- Curated TV rows, native sign-in, direct GitHub/F-Droid sources, and one-tap installs.
- Release automation with checksums, a release-specific update feed, and license notices.

### What's new in 1.0.1

- Stock-GMS/GSF device-account sign-in failures now explain that Corus is not registered for the
  Play token instead of showing a generic toast.
- The native AccountManager attempt is unchanged; microG-backed TV sign-in and anonymous mode
  remain unaffected.

### What's new in 1.0.2

- microG remains the first-priority native sign-in path for device-account sign-in.
- Stock GMS/GSF devices that cannot mint the Play token now get a WebView Google sign-in fallback
  for signed-in Play access.
- Aurora-derived anonymous sign-in remains available for guest access.
- No package or signature spoofing is performed in AccountManager; the stock-GMS/GSF limitation
  and its precise error message remain.
- Onboarding now includes a guided Permissions step and no longer skips to Home after sign-in.
- Corus self-updates now show an icon, real release notes, and a working AppDetails page.
- Hardcoded PVR Live curation was removed; TV cards are now selected by eligibility and Play chart
  data. The on-device recommendation engine plan is in `RECOMMENDATIONS.md`.

### What's new in 1.0.3

- Added on-device recommendation signals from searches, installs, updates, downloads, and favourites.
- Added ranked TV-safe rows: recommended, because you searched, and popular in your region.
- Added a personalization toggle and local signal clearing in Settings.
- Regional charts use locale/account region; no location permission or profile upload is used.

### What's new in 1.0.4

- Added GitHub provenance/release information in the app.
- Centralized navbar/system-bar clearance so content does not sit under TV chrome.

### What's new in 1.0.5

- Home and Search now share one six-category Corus catalog. The canonical Corus label and
  category key survive navigation, so `Streaming & Video` no longer becomes Play's
  `Entertainment` and `Action & Arcade` no longer becomes `Action` on the category page.
- Category matching follows catalog alias priority instead of Play's response order, so
  `Streaming & Video` binds to Play's video-player category when available instead of the
  broader `Entertainment` bucket that returned almost no TV apps.
- Category pages keep category-scoped Play listings that lack detailed metadata as secondary
  entries, then rank by category relevance, explicit TV support, installs, rating, and name.
  This fixes one-app and empty category grids without claiming Play certification.
- Search uses a compact field and lighter surface so the header no longer renders as a
  full-width dark strip on the TV navbar.
- The main navbar is the first item of each page's scrollable content. It keeps its own space
  and scrolls away with the page instead of staying pinned to the screen. Scroll back to the
  top to switch tabs; there is no hide/show animation.
- Navbar controls have no dark bar behind them. The full-width bar fill and account pill fill
  were removed; the Home/Apps/Games/Updates pill containers and utility icon circles remain.
  Selection and focus are shown with text colour and the 2 dp focus ring.
- The Home/Search navbar keeps page content below it, so nothing slides under the controls,
  while the bar itself has no dark fill behind it.
- The extra 16 dp bottom clearance was removed, and the system navigation bar is transparent
  (hidden on TV), so there is no overlapping dark line at the footer.
- Notifications, the Updates tab, and the navbar badge now use the same filtered update
  source. Notification read state is persisted locally instead of being lost on navigation.

## Sign-in requirements

- Native device-account sign-in requires microG and is the preferred path.
- On AOSP-based OSs and custom Android TV OS builds that do NOT include microG, signed-in Play
  access requires the WebView Google sign-in fallback.
- Stock Google Play services/GMS cannot mint the Play AUTH token for Corus because Corus is not
  registered for that scope; the precise error remains.
- Anonymous/guest mode needs no sign-in provider.

## Features

- **TV-first navigation** — a focused remote-friendly layout with a predictable tab contract.
- **TV-filtered catalog** — package-neutral eligibility keeps genuine TV apps visible without
  pinning one publisher; dynamic ranking is planned in `RECOMMENDATIONS.md`.
- **Direct sources** — bundled GitHub releases and an optional F-Droid source live inside `Apps`,
  `Games`, and `Search`; they never take over `Home`.
- **Native account support** — sign in through device account services when available, with a clear
  message when no compatible provider is installed.
- **One-tap install** — Android install permission, tracker warnings, paid-app confirmation, and PIN
  gates remain intact.
- **Local by default** — PINs, notification read state, storage choices, and interests stay on the
  device.

## Screenshots

| Home | Apps |
| --- | --- |
| [<img src="fastlane/metadata/android/en-US/images/tvScreenshots/01-home.png" width="520">](fastlane/metadata/android/en-US/images/tvScreenshots/01-home.png) | [<img src="fastlane/metadata/android/en-US/images/tvScreenshots/02-apps.png" width="520">](fastlane/metadata/android/en-US/images/tvScreenshots/02-apps.png) |

| Games | Updates |
| --- | --- |
| [<img src="fastlane/metadata/android/en-US/images/tvScreenshots/03-games.png" width="520">](fastlane/metadata/android/en-US/images/tvScreenshots/03-games.png) | [<img src="fastlane/metadata/android/en-US/images/tvScreenshots/04-updates.png" width="520">](fastlane/metadata/android/en-US/images/tvScreenshots/04-updates.png) |

More screens: [Search](fastlane/metadata/android/en-US/images/tvScreenshots/05-search.png),
[app details](fastlane/metadata/android/en-US/images/tvScreenshots/06-details.png),
[More sheet](fastlane/metadata/android/en-US/images/tvScreenshots/07-more.png), and
[Settings](fastlane/metadata/android/en-US/images/tvScreenshots/08-settings.png).

## Build details

| Item | Value |
| --- | --- |
| Application ID | `com.corus.store` |
| Kotlin package | `com.aurora.store` |
| Minimum SDK | 23 |
| Target SDK | 30 |
| Version | `1.0.5` (82) |
| Build variant | `vanilla` |
| Debug application ID | `com.corus.store.debug` |

JDK 21 is required.

```powershell
$env:JAVA_HOME = "<JDK 21 home>"
.\gradlew.bat assembleVanillaDebug
.\gradlew.bat assembleVanillaRelease
```

The release APK is written to:

```text
app\build\outputs\apk\vanilla\release\
```

Ktlint is reported non-blocking in CI because the inherited source tree contains pre-existing
violations; new work is expected to add none.

## Install

Download `CorusStore-1.0.5-vanilla.apk` from the
[v1.0.5 release](https://github.com/Codesick-Labs/corus-store/releases/tag/v1.0.5), allow
installation from the source you are using, and install it on your Android TV device.

For manual installation with `adb`:

```powershell
adb install -r CorusStore-1.0.5-vanilla.apk
```

The release asset is signed with the configured Codesick Labs key when release secrets are present.
If no signing secrets are configured, the workflow uses the bundled AOSP test key so the APK remains
installable; verify the certificate fingerprint before treating that build as an official signed
release.

## Releases

Tagged `v*` builds run the GitHub Actions release workflow. It verifies the tag against
`versionName`, builds `assembleVanillaRelease`, emits `SHA256SUMS.txt` and a release-specific
`updates.json`, then attaches the APK, checksums, feed, changelog, notice, and license documents to
the GitHub release.

Configure these repository secrets to publish a signed build:

- `KEYSTORE_BASE64` — base64-encoded release keystore
- `KEY_ALIAS` — key alias inside the keystore
- `KEY_PASSWORD` — key password
- `STORE_PASSWORD` — store password (optional when it matches the key password)

The checked-in `updates.json` is a template; the workflow rewrites it with the actual asset URL and
SHA-256 before publishing. See `DISTRIBUTION.md` for the release channel and checklist.

## Sponsorship

Sponsorship supports Codesick Labs development, testing, signing infrastructure, and documentation.
Sponsorship does not grant a proprietary license or remove GPL rights. The funding configuration is
in `.github/FUNDING.yml`.

## Sources and attribution

Corus Store is an independent GPL fork created and released by Codesick Labs. The native Android TV
interface and Corus branding are original Corus work; the catalog, download, and installer backend
is derived from Aurora Store, an open-source GPL project. All original copyright and license notices
remain in `LICENSES/`, `REUSE.toml`, `NOTICE.md`, `THIRD_PARTY_LICENSES.md`, and source headers. Corus
Store is not affiliated with or endorsed by Aurora OSS, Google, Google Play, any device maker, or any
app publisher. See `DISTRIBUTION.md`, `POLICY.md`, `RECOMMENDATIONS.md`, and `DISCLAIMER.md` for
release, privacy, recommendation, and product terms.

## License

GPL-3.0-or-later. The full project license is in `LICENSE` and `LICENSES/`. Dependency licenses are
listed in `THIRD_PARTY_LICENSES.md`; `gplayapi` is GPL-3.0, so the combined APK must remain
GPL-compatible and binary recipients must receive matching source.
