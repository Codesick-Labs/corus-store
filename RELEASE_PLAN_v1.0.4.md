# Corus Store — Unified Release Plan v1.0.4

## Scope

Local-only release. No push, no GitHub tag, no GitHub Release, no publish.

- Version: `1.0.4` (`versionCode 81`)
- Preserve existing `v1.0`, `v1.0.1`, `v1.0.2`, `v1.0.3` tags.
- Install the signed release APK on the STB at `192.168.1.128:5555`.

## Included changes

### 1. GitHub-fetched apps — Play-like presentation

- `GitHubApp` gains `signerSha256` and `releaseDate`.
- Atom `releases.atom` entries now provide a compact `dd MMM yyyy` release date.
- Release notes remain sanitized; APK URL, version, size and hash stay seed-locked.
- `GitHubAppMapper` supplies:
  - GitHub source / repository / release / license provenance
  - APK SHA-256 and optional signer SHA-256
  - explicit verification wording
  - `Not rated` content rating instead of Play-only blank metadata
  - release date in the hero metadata row
- Details gains a `Source & verification` card for GitHub apps.
- More info shows the same provenance without Play-only fields.

### 2. GitHub-fetched apps — trust

- Direct-source downloads still require SHA-256 before install.
- If a seed entry pins `signerSha256`, the downloaded APK signing certificate is read from the archive and must match.
- TizenTube Cobalt pins the signer certificate verified from the exact SHA-256-locked asset.
- Seed release dates are populated from each repository's Atom feed.
- Remote catalogs and Atom feeds cannot introduce signer pins.
- No claim of Google Play verification, Play Protect, Play ratings, or Play reviews.

### 3. Navbar / bottom clearance

- Added `CorusSpace.NavbarClearance = 12.dp`.
- Applied to main tabs, Search, App details, More, Downloads, Installed, Favourites, and stream browse grids.
- Focus behavior unchanged: 2 dp ring and 1.05 scale preserved.

## Build and verification

1. Build with JDK 21: `assembleVanillaRelease --no-daemon`.
2. Sign with `app/testkey.jks` (alias/password `testkey`).
3. Verify APK metadata with `aapt dump badging`.
4. Install on STB via ADB.
5. Smoke test: main tabs, search, GitHub app details, source card, details bottom clearance.

## Git

- Commit all changes locally on `corus-main`.
- Create local tag `v1.0.4` only.
- Do not push.
