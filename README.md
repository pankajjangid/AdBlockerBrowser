# AdFreeBrowser

Reusable Android library that wraps GeckoView with runtime-installed uBlock Origin
plus an EasyList fallback. Drop-in browser for your app — one call, one screen.

## Quick start

```kotlin
dependencies {
    implementation(project(":browser")) // or your published .aar coordinate
}
```

```kotlin
AdFreeBrowser.open(this, "https://example.com")
```

With config:

```kotlin
AdFreeBrowser.open(
    this,
    "https://example.com",
    BrowserConfig(
        showUrlBar = false,
        showShareButton = true,
        theme = BrowserTheme.Dark,
    ),
)
```

## Inline embed

```kotlin
supportFragmentManager.beginTransaction()
    .replace(R.id.container, BrowserFragment.newInstance("https://example.com"))
    .commit()
```

## Modules

- `:browser` — the library (MPL-2.0). Public API: `AdFreeBrowser`, `BrowserConfig`, `BrowserFragment`, `BrowserTheme`.
- `:sample` — demo app exercising every `BrowserConfig` permutation. Build target `:sample:installDebug`.

## First-time setup

This repo doesn't ship the gradle-wrapper jar. Open in Android Studio (Hedgehog or newer) — Studio will generate `gradlew`, `gradlew.bat`, and `gradle/wrapper/gradle-wrapper.jar` automatically on first sync. Alternatively, if you have a system gradle installed:

```bash
gradle wrapper --gradle-version 8.11.1
```

## How ad-blocking works

1. On first launch, `AdBlockManager.bootstrap()` downloads the signed
   uBlock Origin XPI from `addons.mozilla.org` and installs it via
   `WebExtensionController` for Brave-tier filtering.
2. If download or signature verification fails, the library activates an
   EasyList-based network filter via `RequestInterceptor` (cosmetic
   filtering not available in this fallback).
3. Per-instance disable: `BrowserConfig(enableAdBlock = false)`.

## License

`:browser` is MPL-2.0. The library does not bundle uBlock Origin —
end-user devices fetch it at runtime, keeping consumer apps free to be
closed-source. See `LICENSES.md` for full third-party attribution.

## APK size

GeckoView adds ~30–50 MB per ABI. `:sample` enables ABI splits — copy
that config into your consumer app to keep per-device APKs small.
