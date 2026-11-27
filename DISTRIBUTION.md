<!--
  SPDX-FileCopyrightText: 2026 Codesick Labs
  SPDX-License-Identifier: GPL-3.0-or-later
-->

# Corus Store distribution and service plan

## Identity

| Item | Value |
| --- | --- |
| Product | Corus Store |
| Release owner | Codesick Labs |
| Organization | https://github.com/Codesick-Labs |
| Canonical source | `https://github.com/Codesick-Labs/corus-store` (suggested final repo name) |
| License | GPL-3.0-or-later |
| Application ID | `com.corus.store` |
| Version in this tree | `1.0.2` (79) |

## Fork or whole new app?

Legally and technically, Corus Store should be described as an **independent fork of Aurora Store**, with an original native Android TV interface built by Codesick Labs.

The catalog, download, and installer backend is derived from Aurora Store, an open-source GPL project. Do not describe Corus as a wholly new backend or as an official product of Aurora OSS, Google, Google Play, or any catalog provider.

Safe description:

> Corus Store is an independent, open-source Android TV storefront by Codesick Labs. It keeps the catalog, download, and installer backend derived from Aurora Store while replacing the presentation with a native remote-first TV interface.

The user-facing product can still be presented as “Corus Store” with Corus-only branding. The legal origin must remain visible in `README.md`, `NOTICE.md`, `REUSE.toml`, and `LICENSES/`.

## Official distribution channels

Primary channel:

- GitHub Releases under Codesick Labs
- public source repository and matching `v*` tag
- signed release APK
- `SHA256SUMS.txt`
- release-generated `updates.json`
- `CHANGELOG`
- `THIRD_PARTY_LICENSES.md`
- `NOTICE.md`

Secondary channels, after the GitHub flow is stable:

- F-Droid or IzzyOnDroid, subject to their inclusion rules
- a Codesick Labs download page hosted on the organization site
- community mirrors only if they link back to the official GitHub release and preserve GPL notices

Not planned:

- Google Play. The app is `targetSdk = 30` for TV firmware compatibility and functions as a third-party catalog client with an install flow. Google Play is not a realistic channel for this build.

## How we serve users

1. **One official source of truth**  
   The Codesick Labs GitHub repository is the canonical source for issues, documentation, privacy policy, changelog, and releases.

2. **Trustworthy binaries**  
   Publish signed APKs with checksums. The release workflow verifies that the tag matches `versionName`.

3. **Source transparency**  
   Every binary release has a public source tag. GPL recipients can rebuild or modify the exact version.

4. **Clear support boundary**  
   The issue tracker is for Corus bugs and feature requests. It is not an Aurora OSS or Google support channel.

5. **Clear catalog boundary**  
   Catalog content belongs to its providers. Corus does not own, verify, or endorse listed apps, artwork, descriptions, or release notes.

6. **Privacy by default**  
   PINs, notification state, storage choices, and interests remain local. Analytics, advertising, and crash uploaders are not included.

7. **Predictable updates**  
   Use `updates.json` for update metadata and release notes. Material policy changes must be called out in release notes.

8. **Sponsorship without license changes**  
   Sponsors may support development through Codesick Labs GitHub Sponsors or other payment links. Sponsorship does not remove GPL rights and does not buy a proprietary build.

## Branding rules for public pages

Use:

- Corus Store
- Codesick Labs
- independent open-source Android TV storefront
- GPL-3.0-or-later
- independent fork of Aurora Store with an Aurora Store-derived backend
- built and released by Codesick Labs
- not affiliated with or endorsed by Aurora OSS, Google, Google Play, or app publishers

Avoid:

- official Aurora Store for Android TV
- official Google Play client
- Google/Play/Aurora logos or robot marks
- “approved by Google”
- “powered by Google Play” as branding
- removing upstream attribution from LICENSES or NOTICE

## Release checklist

Before the first public release:

- [ ] Create `Codesick-Labs/corus-store` and make it public.
- [ ] Keep `LICENSE`, `LICENSES/`, `REUSE.toml`, `NOTICE.md`, `THIRD_PARTY_LICENSES.md`, `README.md`, `DISCLAIMER.md`, and `POLICY.md` in the repository.
- [ ] Set `origin` to the Codesick Labs repository and keep upstream only as `upstream` if needed.
- [ ] Configure release secrets: `KEYSTORE_BASE64`, `KEY_ALIAS`, `KEY_PASSWORD`, optional `STORE_PASSWORD`.
- [ ] Verify the signing certificate fingerprint and archive it in release notes.
- [ ] Run CI and a final `assembleVanillaRelease`.
- [ ] Commit the release state.
- [ ] Tag `v1.0.2` when `versionName` matches.
- [ ] Push branch and tag.
- [ ] Let `.github/workflows/release.yml` publish the signed APK, checksums, update feed, changelog, license notice, and third-party license register.
- [ ] Confirm the release tag exposes the exact source used for the APK.
- [ ] Verify the release page links the exact public source tag and complete Corresponding Source for the tagged binary, including Corus modifications, build scripts, Gradle wrapper, and required GPL dependency sources.
- [ ] For `com.auroraoss:gplayapi` (GPL-3.0), publish its Corresponding Source with the release or include a compliant written offer, and link it from the release notes.
- [ ] Attach `LICENSE`, `LICENSES/`, `REUSE.toml`, `NOTICE.md`, `THIRD_PARTY_LICENSES.md`, and `DISTRIBUTION.md` to every binary release.
- [ ] Add `Codesick-Labs` to GitHub Sponsors if you want the funding button enabled.

## Sponsorship wording

Recommended public text:

> Corus Store is maintained by Codesick Labs as an independent open-source project. Sponsorship supports development, testing, signing infrastructure, and documentation. Sponsorship does not grant a proprietary license or remove any GPL rights.

## Long-term positioning

Start as a **transparent fork**. Earn trust through builds, source, checksums, policies, and stable releases. After the project has a distinct codebase and community, the product can be marketed as a distinct Corus TV storefront, but the historical fork origin and GPL attribution must remain.
