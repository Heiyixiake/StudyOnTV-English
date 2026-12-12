**English | [简体中文](README.zh-CN.md)**

# StudyOnTV — English Edition

A fully English edition of [chadyi/StudyOnTV](https://github.com/chadyi/StudyOnTV) ("题了个题"): answer a question to earn more screen time on your TV.

Everything the user sees is English — the native UI, the WebView study pages, the LAN parent dashboard, the built-in question banks and the guidance text. It does not matter whether your TV or phone is set to Chinese; the app stays in English.

This repository is a **standalone copy** made for further optimization. It is not a GitHub fork, so changes here never touch the upstream project and you are free to restructure it.

---

## What's different from upstream

| Area | Change |
| --- | --- |
| Native UI language | `AppLocale.kt` / `ParentLocale.kt` now resolve every locale to `en`. No device language, stored preference or URL parameter can switch it back to Chinese. |
| WebView study pages | `app/web/assets/js/i18n.js` — `SUPPORTED` reduced to `['en']`, Chinese fallback pack removed. |
| Parent dashboard (React) | `parent-ui/src/i18n/locale-meta.ts` — `LANGUAGE_OPTIONS` and `SUPPORTED_LOCALES` reduced to English only; language dropdown shows a single entry. |
| Locale packs | All 46 locale files carry English content (12 web, 12 parent-ui, 11 `:app` values, 11 `:parent` values, 2 desktop). **Zero Chinese characters** in any locale resource. |
| Built-in question bank | `data/seed.json` — 47 questions rewritten in English (English poetry/literature, grammar and vocabulary, math with English prompts). Math answers and indices unchanged. |
| Sample banks | `data/banks/*.json` — English basics, addition/subtraction within 100, open-ended question types, poetry general knowledge. |

### Why the locale files still exist

`parent-ui/src/i18n/index.tsx` imports `zh-CN.json` to derive its `MessageKey` union type, and `parent-ui/i18n-guard.mjs` uses it as the source language. Deleting those files breaks `tsc` and the translation guard. Instead every locale file is kept but filled with English content — same runtime effect, stable build.

### Known remaining Chinese — the main TODO

Locale packs are clean, but text is **also hardcoded in source**, which is the real reason Chinese still shows up in places. Audit (`docs/ENGLISH-ONLY.md`):

| Scope | Chinese chars in string literals |
| --- | --- |
| Kotlin, production code (`app/native/*/src/main`, `src/tv`, `src/mobile`, `src/desktop`) | ~17.5k chars total in literals; the bulk sits in `GradingService`, `KeepAlive`, `GradingClient`, `UpdateDownload`, `UpdateActivity`, `TvProvisioner`, `StoreConfig` |
| Kotlin, tests (`androidTest`, `test`) | large but irrelevant to the shipped APK |
| Parent dashboard `parent-ui/src` | 542 literals over 32 files (`dev-preview.ts`, `keepalive.ts`, `schema.ts`, dialogs) |
| WebView JS `app/web/assets/js` | 22 literals over 6 files |

Two categories deliberately left alone:
- **Question-import parser keywords** (`question-import-parsers.ts`) — they exist to parse Chinese question banks. Translating them would break importing.
- **Comments and KDoc** — not user-visible.

Everything else that a user can actually read should be moved into `strings.xml` and translated. That is the first optimization task for this repository.

---

## Build

### GitHub Actions (recommended)

`.github/workflows/build-english-apk.yml` builds both flavors and publishes them to the `en-build` release.

- Trigger: push to `main`, or run **Build English APK (TV + Mobile)** manually from the Actions tab.
- Outputs:
  - `StudyOnTV-EN-TV-debug.apk` — Android TV / TV box / projector
  - `StudyOnTV-EN-Mobile-debug.apk` — phone / tablet

Both are **debug** builds: no signing secrets needed, package name carries a `.debug` suffix, and they can be installed alongside an official release build.

### Local

Requires JDK 17, Android SDK, Node.js and Gradle 8.14.3.

```bash
# 1. parent dashboard assets are required by the Android build
cd parent-ui
npm ci
npm run build

# 2. build both debug APKs
cd ../app/native
gradle assembleTvDebug assembleMobileDebug --no-daemon

# outputs
#   app/build/outputs/apk/tv/debug/app-tv-debug.apk
#   app/build/outputs/apk/mobile/debug/app-mobile-debug.apk
```

---

## Installing

1. Copy the APK to a USB drive, or download it directly on the device.
2. Sideload it (TV: `adb install`, or a file manager on the device).
3. If an APK from a different signing key with the same package name is already installed, uninstall it first — otherwise you get `INSTALL_FAILED_UPDATE_INCOMPATIBLE`.

---

## Repository layout

```
data/
  seed.json                 built-in question bank bundled into the APK
  banks/                    sample banks for the bank marketplace
app/
  native/                   Android app (TV + mobile flavors, parent app)
  web/                      WebView study pages and their i18n packs
parent-ui/                  React parent dashboard
.github/workflows/          CI that builds and publishes the debug APKs
docs/ENGLISH-ONLY.md        audit of what was translated and what was left
```

---

## License and attribution

Upstream `chadyi/StudyOnTV` is distributed under a **PERSONAL USE ONLY** license. This repository is a derivative work and keeps the same terms — see `LICENSE`. It is intended for personal testing and learning; do not redistribute commercially.

All original code, design and question content belong to the upstream author. This repository only contains localization and question-bank modifications.
