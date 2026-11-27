# Corus Store — Development Notes

Released by [Codesick Labs](https://github.com/Codesick-Labs).

This file records build and installation notes for contributors working from source. Product-facing
information belongs in `README.md`; original copyright and license notices remain in `LICENSES/`.

## Why the native client exists

Corus Store replaces a conventional phone-oriented storefront with a native Compose TV interface.
It uses the catalog, download, and installer backend derived from Aurora Store, an open-source GPL
project, and replaces the presentation layer with Corus work by Codesick Labs. Corus Store is not
affiliated with or endorsed by Aurora OSS, Google, Google Play, or any app publisher.

## Toolchain

- JDK 21
- Gradle wrapper included in the repository
- Android SDK platform 37 and build tools 37.0.0 for compilation
- Target SDK 30 for Android 11 TV compatibility

PowerShell example:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\gradlew.bat assembleVanillaDebug --no-daemon
```

## Deployment

```powershell
adb connect <device-ip>:5555
adb shell cmd appops set com.corus.store.debug REQUEST_INSTALL_PACKAGES allow
adb shell cmd appops set com.corus.store.debug MANAGE_EXTERNAL_STORAGE allow
adb install -r "app\build\outputs\apk\vanilla\debug\app-vanilla-debug.apk"
```

The debug build keeps the `.debug` application-id suffix so it can coexist with other variants.

## UI contract

- Pager labels are exactly `Home`, `Apps`, `Games`, and `Updates`.
- Cold Leanback launch lands on `Home`.
- Focus uses a `2dp` ring and `1.05` scale; `corusTvClickable` handles D-pad centre.
- The top bar keeps the Corus logo on the left, pager tabs beside it, and utilities on the right.
- `Home` remains catalog-sourced; direct sources stay inside `Apps`, `Games`, and `Search`.

## License

GPL-3.0-or-later. Upstream notices are retained in `LICENSES/` and `REUSE.toml`.
