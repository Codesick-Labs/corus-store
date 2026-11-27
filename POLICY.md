# Corus Store Privacy Policy

Last updated: **27 November 2026**

Corus Store is designed for a TV set-top box and is released by Codesick Labs. This policy explains
what stays on the device and what is sent to remote services when you use the app. The catalog,
download, and installer backend is derived from Aurora Store. Corus Store is not affiliated with or
endorsed by Aurora OSS, Google, Google Play, or any app publisher.

## Data stored on your device

Corus Store keeps the following locally:

- account session data and tokens supplied by the device account service
- preferences such as selected tab, theme, filters, installer choice, and source toggles
- download history, cached catalog metadata, notification state, favourites, blacklist, and interests
- app lock/PIN configuration, stored only as local UI state

Corus Store does not store passwords. No local database is uploaded by the app.

## Data sent to catalog services

To search, show details, check updates, or download an app, Corus Store sends the minimum technical
data needed for that request:

- network request metadata such as IP address and user agent
- search terms and package names you deliberately request
- device/profile properties required by the catalog client
- account authorization tokens when you use a personal session

These requests go directly to the configured catalog provider and are governed by that provider's
terms. Corus Store does not proxy, sell, or repurpose the responses.

## Direct sources

When enabled, Corus Store may read a bundled GitHub release catalog, optional Atom release feeds,
and an F-Droid repository index. These fetches are read-only and limited by host, size, and count
restrictions. Release notes and metadata from these sources are sanitized before display.

No F-Droid or GitHub data is added to `Home`; those sources appear only in `Apps`, `Games`, and
`Search`.

## Analytics and advertising

Corus Store contains no analytics SDK, advertising SDK, crash uploader, or behavioural tracking
pipeline. No marketing identifiers are collected.

## Permissions

The app requests only the permissions needed for TV browsing, downloading, installing, notifying,
and (optionally) managing stored download files. Install permissions remain under your control via
the Android install confirmation flow.

## Your choices

- Use a personal session or the available guest session.
- Disable optional direct sources at any time in Settings.
- Clear app data to remove local tokens, preferences, and cached metadata.
- Revoke install or storage permissions from Android settings.

## Children

Corus Store is not directed at children and does not knowingly collect data from them.

## Changes

Updates to this policy will be published in the repository. Material changes will be called out in
the release notes.

## Contact

Use the Codesick Labs repository issue tracker for privacy questions or requests.
