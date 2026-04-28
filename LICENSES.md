# Third-party licenses

## EasyList (`browser/src/main/assets/easylist.txt`)
- License: CC BY-SA 3.0 — https://creativecommons.org/licenses/by-sa/3.0/
- Source: https://easylist.to/easylist/easylist.txt
- This file is data consumed by the library; no source code is derived from it.

## uBlock Origin
- License: GPL-3.0
- This library does NOT bundle uBlock Origin. At runtime the library downloads the
  signed XPI from `https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi`
  on the end-user's device and installs it via the Mozilla GeckoView WebExtension API.
  The library distributes zero GPL-3.0 code.

## Mozilla GeckoView and Mozilla Android Components
- License: MPL-2.0 — https://www.mozilla.org/en-US/MPL/2.0/

## This library (`browser/`)
- License: MPL-2.0
