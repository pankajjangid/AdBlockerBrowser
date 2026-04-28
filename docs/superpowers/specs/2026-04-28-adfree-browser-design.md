# AdFreeBrowser — Design Spec

**Date:** 2026-04-28
**Status:** Approved (pending implementation plan)
**Owner:** pankaj0619@gmail.com

## Goal

Build a reusable Android library module (`:browser`, distributed as `.aar`) that wraps a web rendering engine with Brave-tier ad blocking. Consumer apps depend on the library and launch a single-tab browser for a given URL with configurable UI chrome.

## Non-goals

- Multi-tab browsing, bookmarks, history UI, downloads manager, sync, password manager.
- Acting as a system-wide default browser (no `ACTION_VIEW` intent filter).
- Standalone consumer app on the Play Store. The shipped artifact is a library; the bundled `:sample` app is a developer test harness only.

## Engine choice

**GeckoView (Mozilla, MPL-2.0)** is the rendering engine, wrapped via **Mozilla Android Components (Mozac, MPL-2.0)** for the engine abstraction (`concept-engine` + `browser-engine-gecko`).

Rejected alternatives and why:

- **Android System WebView**: cannot perform cosmetic ad filtering reliably (post-`onPageFinished` JS injection is racy and visible).
- **Brave fork / Chromium fork**: not distributable as a library; Brave's adblock glue is part of the Chromium fork, not portable.
- **Cromite/Bromite**: APK-only distributions, not library-friendly. Bromite is dead (last release 2022).
- **WebView + `adblock-rust` JNI**: clean license but cosmetic filtering remains weak on stock WebView.

## Ad-blocking strategy

**Primary path (Brave-tier):** Sideload **uBlock Origin** (uBO, GPL-3.0) into the GeckoView runtime as a WebExtension at first launch. uBO performs network blocking, cosmetic CSS hiding, and scriptlet injection.

**License compliance:** the `:browser` library does **not** bundle the uBO XPI. On first launch the library downloads the latest signed XPI from
`https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi`
and installs it via `WebExtensionController.install(uri)`. GeckoView verifies Mozilla's add-on signature before activation. The library distributes zero GPL-3.0 code; each end user fetches uBO themselves, mirroring how Firefox itself installs extensions. Library remains MPL-2.0-clean for closed-source consumer apps.

**Fallback path:** if the uBO download or signature verification fails (offline, CDN issue, signing chain change), the library activates an **EasyList-based fallback** that loads a bundled `easylist.txt` (CC BY-SA 3.0; data only, not code) and feeds rules to GeckoView's `ContentBlockingController` plus an in-process URL filter on `EngineSession`. This delivers network blocking only — no cosmetic filtering — but keeps the browser usable.

The fallback is also surfaced via `BrowserConfig.enableAdBlock = false` (consumer can disable blocking entirely, e.g. for trusted internal URLs).

## Architecture

```
consumer app
   │  AdFreeBrowser.open(ctx, url, config)
   ▼
:browser  (Android library, .aar, MPL-2.0)
   ├─ AdFreeBrowser           public entry object
   ├─ BrowserConfig           Parcelable config (URL bar, theme, JS, etc.)
   ├─ BrowserActivity         Compose host launched by AdFreeBrowser.open
   ├─ BrowserFragment         inline embed alternative
   ├─ ui/
   │   ├─ BrowserScreen       Compose root, observes BrowserViewModel
   │   ├─ UrlBar              optional, gated by config
   │   ├─ Toolbar             back/forward/reload/share buttons
   │   ├─ ProgressBar         load progress
   │   └─ AndroidEngineView   AndroidView wrapper around Mozac EngineView
   ├─ engine/
   │   ├─ EngineHolder        singleton GeckoRuntime + Mozac engine
   │   └─ BrowserViewModel    URL, loading, progress, nav state
   └─ adblock/
       ├─ UBlockInstaller     fetch + verify + install uBO XPI
       ├─ EasyListFallback    ContentBlockingController feed
       └─ AdBlockManager      orchestrator (uBO primary, fallback on failure)

:sample (app module)          demo + dev test harness, depends on :browser
```

### Singleton GeckoRuntime

GeckoView mandates a single `GeckoRuntime` per process. `EngineHolder` is a thread-safe lazy singleton initialized on first use; the `BrowserActivity` and `BrowserFragment` both pull their `EngineSession` from it. uBO is installed exactly once per runtime; subsequent sessions inherit the active extension automatically.

### Lifecycle

- `EngineHolder.init(appContext)` triggers runtime creation and `AdBlockManager.bootstrap()`.
- `AdBlockManager.bootstrap()` runs on a background coroutine: cache check → download uBO if stale (> 7 days) → install → on any failure, activate EasyList fallback.
- `BrowserActivity.onCreate` retrieves an `EngineSession`, loads the URL passed via Intent extras, observes state into `BrowserViewModel`.
- `BrowserActivity.onDestroy` releases the `EngineSession` (does not destroy the runtime).

## Public API

```kotlin
object AdFreeBrowser {
    fun open(
        context: Context,
        url: String,
        config: BrowserConfig = BrowserConfig(),
    )
}

@Parcelize
data class BrowserConfig(
    val showUrlBar: Boolean = true,
    val showNavButtons: Boolean = true,
    val showShareButton: Boolean = false,
    val showRefreshButton: Boolean = true,
    val allowUrlEdit: Boolean = false,
    val enableJavaScript: Boolean = true,
    val enableAdBlock: Boolean = true,
    val theme: BrowserTheme = BrowserTheme.System,
    val toolbarTitle: String? = null,
    val userAgent: String? = null,
) : Parcelable

enum class BrowserTheme { Light, Dark, System }

class BrowserFragment : Fragment {
    companion object {
        fun newInstance(url: String, config: BrowserConfig = BrowserConfig()): BrowserFragment
    }
}
```

`AdFreeBrowser.open` is the canonical entry point. Internally it wraps the URL and config in an Intent targeting `BrowserActivity` and calls `context.startActivity`. `BrowserFragment` exists for consumers who want to embed the browser inline within their own screen layout.

## Persistence model

- **GeckoView profile:** ephemeral by default. `GeckoRuntimeSettings.aboutConfigEnabled = false`. No cookies, cache, or storage survive process death. This matches the "open URL, browse, dismiss" use case and avoids cross-launch state leakage between consumer-app sessions.
- **uBO XPI cache:** `filesDir/extensions/ublock.xpi`, refreshed if older than 7 days on next launch.
- **EasyList cache:** `filesDir/filters/easylist.txt`, bundled fallback copy in `assets/easylist.txt` shipped with library.
- **Filter list update:** background coroutine on app start; never blocks UI; failures fall through to cached/bundled copy silently.

## Error handling

- **Network failure during uBO download:** activate EasyList fallback. Log via `Timber` (or `android.util.Log` if Timber not present in consumer app).
- **uBO signature verification failure:** treat as a hard failure of the primary path. Activate fallback. Do not retry until next 7-day refresh window. Surface a `Result.Failure(reason)` on the internal flow but never crash.
- **`BrowserConfig.enableAdBlock = false`:** skip `AdBlockManager.bootstrap()` entirely.
- **Invalid URL passed to `open`:** validate via `Uri.parse` + scheme check (`http`/`https` only). Throw `IllegalArgumentException` from `AdFreeBrowser.open` synchronously — fail fast at the call site, do not launch a broken activity.
- **Consumer app missing `INTERNET` permission:** library declares `android.permission.INTERNET` in its own `AndroidManifest.xml` and merges into consumer manifest automatically.

## Testing strategy

**Unit (`browser/src/test`):**
- `BrowserConfig` Parcelable round-trip
- `BrowserViewModel` state transitions (loading → loaded → error)
- `UBlockInstaller` with mocked OkHttp/Ktor — success, 404, signature mismatch, partial download
- `EasyListFallback` parser — comment lines, exception rules, malformed entries

**Instrumented (`browser/src/androidTest`):**
- `EngineHolder` singleton initializes exactly once across multiple `init()` calls
- End-to-end ad block: load a known test page (`https://d3ward.github.io/toolz/adblock.html` or self-hosted), assert blocked-resource count > threshold
- `BrowserActivity` launches with valid URL, renders content, dismisses cleanly

**Manual (`:sample` app):**
- Smoke test buttons: open hardcoded URL with each `BrowserConfig` permutation
- Visual confirmation of cosmetic ad hiding on real ad-heavy sites

## Open questions deferred to later iterations

- Cookie/storage persistence opt-in flag in `BrowserConfig`
- Custom CSS/JS injection hook for consumer apps
- Per-site shields toggle UI (Brave-style)
- Download handling for non-HTML responses
- Custom search engine support inside URL bar

## Build / dependency outline

- AGP 8.x, Kotlin 2.x, Compose BOM 2026.x, min SDK 26, target SDK 35
- Mozac: `org.mozilla.components:browser-engine-gecko`, `org.mozilla.components:concept-engine`, `org.mozilla.components:feature-session`
- GeckoView: `org.mozilla.geckoview:geckoview` (release channel)
- HTTP: Ktor or OkHttp for uBO XPI fetch (decide in implementation plan)
- ABI splits for release builds to mitigate GeckoView's ~30–50 MB/ABI cost

## License posture

- **`:browser` module: MPL-2.0** (matches GeckoView/Mozac, file-level copyleft only).
- Consumer apps remain free to be closed-source proprietary.
- uBO is fetched at runtime from `addons.mozilla.org`, not bundled.
- EasyList shipped as data file under CC BY-SA 3.0 (attribution in app `LICENSES.md`).

## Success criteria

1. Consumer app calls `AdFreeBrowser.open(this, "https://example.com")` and a browser activity launches.
2. Loading an ad-heavy reference page (e.g. `https://www.speedtest.net`, `https://www.cnet.com`) shows visibly fewer ads vs stock System WebView.
3. `BrowserConfig` flags toggle URL bar, toolbar, nav buttons correctly.
4. Library `.aar` builds cleanly. Consumer app integrates via single-line Gradle dependency.
5. APK size impact documented; ABI split instructions in module README.
