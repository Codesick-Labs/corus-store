<!--
  SPDX-FileCopyrightText: 2026 Codesick Labs
  SPDX-License-Identifier: GPL-3.0-or-later
-->

# Third-party licenses and notices

This file records the licenses of the direct dependencies declared in `app/build.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, and `settings.gradle.kts`, plus the most important transitive families resolved by Gradle. License names were checked against POM metadata in the local Gradle cache and, where POM metadata was absent, against the upstream project license files.

This document is project documentation, not legal advice. Verify the final list again before a public release.

## Corus project license

| Item | Value |
| --- | --- |
| Project | Corus Store |
| Released by | Codesick Labs — https://github.com/Codesick-Labs |
| Project license | GPL-3.0-or-later |
| License text | `LICENSE`, `LICENSES/GPL-3.0-or-later.txt` |
| Attribution | `REUSE.toml`, `NOTICE.md`, source headers |
| Source origin | Independent fork of Aurora Store by Codesick Labs |

Corus Store is a modified work by Codesick Labs. Its catalog, download, and installer backend is
derived from Aurora Store. Original copyright and license notices remain in `LICENSES/`,
`REUSE.toml`, `NOTICE.md`, and source headers. The Kotlin package remains `com.aurora.store` for
compatibility; this is an internal identifier, not branding or an endorsement claim.

Corus Store is not affiliated with, endorsed by, sponsored by, or connected to Aurora OSS, Google,
Google Play, or any app publisher whose content appears in the client.

## Copyright-critical dependency

| Module | Version | License | Why it matters |
| --- | --- | --- | --- |
| `com.auroraoss:gplayapi` | 3.6.4 | GPL-3.0 | Linked into the APK. The combined work must remain GPL-compatible and its Corresponding Source must be published to binary recipients. |

Because `gplayapi` is GPL-3.0, Corus Store cannot be relicensed as proprietary. Every public binary release must point to the matching public source tree/tag.

## Runtime dependencies included in the vanilla APK

### Apache-2.0

Apache-2.0 text: `LICENSES/Apache-2.0.txt`.

- AndroidX Activity 1.13.0
- AndroidX Biometric 1.1.0
- AndroidX Browser 1.10.0
- AndroidX Compose BOM 2026.06.01 and Compose UI/Runtime/Material3/Adaptive 1.11–1.12 families
- AndroidX Core KTX 1.19.0
- AndroidX Lifecycle 2.11.0
- AndroidX Navigation 3 1.1.4
- AndroidX Paging 3.5.0
- AndroidX Preference 1.2.1
- AndroidX Room 2.8.4
- AndroidX WorkManager 2.11.2
- Material Components for Android 1.14.0
- Kotlin standard library and Kotlinx Coroutines/Serialization families
- Dagger/Hilt 2.60.1 and AndroidX Hilt 1.4.0
- Coil 3.5.0
- OkHttp 5.4.0 and Okio 3.17.0
- libsu 6.0.0
- Process Phoenix 3.0.0
- LSPosed HiddenApiBypass 6.1
- AndroidX/Google transitive support libraries in the resolved runtime classpath, including annotation, collection, concurrent, lifecycle, saved-state, sqlite, startup, tracing, and related artifacts

### BSD-3-Clause

BSD-3-Clause text: `LICENSES/BSD-3-Clause.txt`.

- `com.google.protobuf:protobuf-javalite` 4.35.1, with 4.34.1 also appearing in the resolved graph
- Copyright notice: Copyright 2008 Google Inc. All rights reserved.

### MIT

MIT text: `LICENSES/MIT.txt`.

- Shizuku API/provider/aidl/shared 13.1.5
- Rikka Hidden API stub 4.4.0
- Rikka Tools Refine runtime 4.4.0

MIT notices must be preserved in distributions or documentation.

## Test-only dependencies

These are not part of the vanilla release APK.

| Dependency | Version | License |
| --- | --- | --- |
| JUnit 4 | 4.13.2 | EPL-1.0 |
| AndroidX Test JUnit KTX | 1.3.0 | Apache-2.0 |
| AndroidX Espresso Core | 3.7.0 | Apache-2.0 |
| Google Truth | 1.4.5 | Apache-2.0 |
| Compose UI test artifacts | BOM 2026.06.01 | Apache-2.0 |

EPL-1.0 text: `LICENSES/EPL-1.0.txt`.

## Build-time tooling

These tools are used to build and check the project; they are not shipped inside the APK.

| Tool | Version | License |
| --- | --- | --- |
| Android Gradle Plugin | 9.3.0 | Apache-2.0 |
| Kotlin Gradle plugin, Compose/Parcelize/Serialization plugins | 2.4.10 | Apache-2.0 |
| KSP plugin | 2.3.9 | Apache-2.0 |
| Dagger/Hilt Gradle plugin | 2.60.1 | Apache-2.0 |
| ktlint Gradle plugin | 14.2.0 | MIT |
| Rikka Tools Refine plugin | 4.4.0 | MIT |
| AndroidX Navigation Safe Args plugin | 2.9.8 | Apache-2.0 (declared, not applied to app) |
| Gradle wrapper | bundled | Apache-2.0 |

## Catalog-only entries

| Module | Version | Status |
| --- | --- | --- |
| `com.squareup.leakcanary:leakcanary-android` | 2.14 | Declared in version catalog but not included in app variants. Apache-2.0. |

## Flavor-only dependency

| Module | Version | Status |
| --- | --- | --- |
| `com.huawei.hms:ag-coreservice` | 13.3.1.300 | Only for the `huawei` flavor; not in the `vanilla` release APK. Governed by Huawei Mobile Services terms. Do not publish a Huawei-flavored build without a separate license review. |

## Repository assets

- Most vector drawables are marked Apache-2.0 in their file headers.
- `ic_about.xml` and `ic_help.xml` are marked CC0-1.0.
- Apache-2.0 and CC0-1.0 texts are in `LICENSES/`.
- `app/src/main/res/drawable/ic_android.xml` exists as an unused inherited resource and is marked Apache-2.0. Remove it from future UI work if you want a strictly Corus-only asset tree.

## What to ship with every release

1. Keep `LICENSE`, `LICENSES/`, `REUSE.toml`, `NOTICE.md`, and this file in the source repository.
2. Attach `THIRD_PARTY_LICENSES.md` and `NOTICE.md` to the GitHub release along with the APK and `SHA256SUMS.txt`.
3. Keep the release tag pointing to the exact source used to build the APK.
4. Do not create “private proprietary” sponsor builds from this GPL work. If sponsors receive a binary, they must also receive the matching source.
5. Do not remove upstream attribution to make the product look wholly original. Describe Corus as an independent fork with a redesigned TV interface.

## Verification performed

- Direct dependency list read from `app/build.gradle.kts` and `gradle/libs.versions.toml`.
- Repositories and flavor restrictions read from `settings.gradle.kts`.
- POM license metadata read from the local Gradle cache for resolved modules.
- Runtime graph generated with `./gradlew :app:dependencies --configuration vanillaReleaseRuntimeClasspath`.
- Missing POM declarations checked against upstream project license files where practical.
