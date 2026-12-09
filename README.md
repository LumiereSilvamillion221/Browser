# Veil (working name)

A small Android browser built on GeckoView (Firefox's engine) with privacy-hardened defaults.
Inspired by Mullvad Browser and LibreWolf. It is **not** a port of either, and it does not
have Mullvad Browser's uniform-fingerprint patches or LibreWolf's full config.

## Build the APK (no local Android setup needed)

1. Push this folder to a GitHub repo (branch `main`).
2. Open the Actions tab, run "Build APK" (or let the push trigger it).
3. Download the `veil-debug-apk` artifact, unzip, and install the APK (arm64 phones only).

The workflow looks up the newest GeckoView release itself and rebuilds weekly.
To pin a version, run the workflow manually and fill in `geckoview_version`.

Local build: install JDK 17, Android SDK 37 and Gradle 9.6, set `geckoviewVersion` in
`gradle.properties`, then run `gradle assembleDebug`.

## What it does

- Liquid-glass interface: floating translucent bars and buttons over a soft aurora backdrop,
  a frosted start page, and sheets that blur the app behind them on phones that allow it
- Settings screen: search engine, fingerprint resistance, HTTPS-only, tracking protection,
  encrypted DNS provider, clear-on-exit
- Extensions: install from addons.mozilla.org (recommended list or paste a link), switch on/off, remove
- GeckoView with HTTPS-only mode and strict tracking protection
- Always-private session (nothing saved to disk between runs)
- Starting set of hardened prefs in `HardenedPrefs.kt`: fingerprint resistance, tracker
  blocking, total cookie protection, referrer trimming, no geolocation, WebRTC IP limiting,
  DNS-over-HTTPS via Mullvad's public DNS
- "Wipe" button clears cookies, cache and site data
- Registers as a browser for http/https links; DuckDuckGo for searches

## Not verified yet (I could not compile or run this where it was written)

- GeckoView's API shifts between releases. If a build breaks, the likeliest spot is the
  `GeckoPreferenceController` calls in `HardenedPrefs.java`; match the GeckoView javadoc.
- The app code is plain Java on purpose: GeckoView's newest releases ship Kotlin libraries
  newer than the compiler bundled with the Android Gradle Plugin, which breaks Kotlin builds.
- Open `about:config` and confirm the prefs in `HardenedPrefs.kt` stuck. Failures are logged
  under the tag `VeilPrefs`.
- Test your fingerprint at coveryourtracks.eff.org. Do not assume it matches Mullvad Browser.
- The CI step reads `maven-metadata.xml` from Mozilla's Maven repo. If that path is wrong,
  pass the version by hand.

## Next steps

- Bundle uBlock Origin as a built-in WebExtension
- Tabs, a proper icon, and a release signing key
- Keep GeckoView current. It follows Firefox's roughly four-week release cycle and the
  weekly CI rebuild is how you get its security fixes.
