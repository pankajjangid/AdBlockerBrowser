# :browser

Library module. See repo-root README for usage. Public API:

- `AdFreeBrowser.open(context, url, config)` — launch standalone browser activity
- `BrowserFragment.newInstance(url, config)` — inline embed
- `BrowserConfig` — Parcelable toggles (URL bar, theme, JS, ad block, etc.)
- `BrowserTheme` — `Light` / `Dark` / `System`

Ad-blocking precedence:
1. Fetch + install uBlock Origin (signed XPI from addons.mozilla.org) on first run.
2. On any failure, activate EasyList-based network filter via `RequestInterceptor`.
