**English | [简体中文](README.zh-CN.md)**

# StudyOnTV — English Edition

A fully English edition of [chadyi/StudyOnTV](https://github.com/chadyi/StudyOnTV) ("题了个题"): answer a question to earn more screen time on your TV.

Everything the user sees is English — the native UI, the WebView study pages, the LAN parent dashboard, the built-in question banks and the guidance text. It does not matter whether your TV or phone is set to Chinese; the app stays in English.

This repository is a **standalone copy** made for further optimization. It is not a GitHub fork, so changes here never touch the upstream project and you are free to restructure it.

The English **Parent app** is included: it fixes permissions over ADB, remote-controls the TV and can push APKs. Combined with the TV first-run QR page, this gives a USB-delivery flow where the end user only installs one APK on the TV and scans a code.

Downloads (release `en-build`): [QuizFirst-TV.apk](https://github.com/Heiyixiake/StudyOnTV-English/releases/download/en-build/QuizFirst-TV.apk) · [QuizFirst-Mobile.apk](https://github.com/Heiyixiake/StudyOnTV-English/releases/download/en-build/QuizFirst-Mobile.apk) · [QuizFirst-Parent.apk](https://github.com/Heiyixiake/StudyOnTV-English/releases/download/en-build/QuizFirst-Parent.apk)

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

## End-to-end flow (USB → phone → TV)

Designed for USB delivery with minimal user actions: the TV seeds the setup, the phone completes it, and day-to-day use stays on the TV.

```text
[USB] QuizFirst-TV.apk
   │  1. install from the TV file manager
   ▼
[TV] first launch -> SetupQrActivity QR page
   │  2. three-step English tutorial + QR code; Open / Skip buttons
   ▼
[Phone] scan -> install QuizFirst-Parent.apk
   │  3. phone and TV on the same Wi-Fi
   ▼
[Parent app] ADB wizard: enter TV IP:5555 -> tap "Always allow" on TV
   │  4. permission plan pushed; APKs can be installed via pm install -r
   ▼
[TV] normal use; remote control from the parent app when needed
```

- The QR page appears once (`setupQrSeen`) and points to the fixed `QuizFirst-Parent.apk` release URL, so old QR codes stay valid.
- The parent app has a built-in Kotlin ADB client (`AdbClient` + `SocketTransport`); no PC is required.
- Some MIUI TV ROMs hide the device-admin settings UI even when `dpm set-active-admin` succeeds — a ROM limitation, not an app bug.

---

## Branches and tags

The repository page shows "1 branch / 2 tags":

| Name | Type | Meaning |
| --- | --- | --- |
| `main` | branch | The single development line; moves forward with every push |
| `en-build` | tag | Release snapshot of the English APKs ("QuizFirst (debug APKs)") |
| `cotest-build` | tag | Release snapshot of the Co-Test APKs |

A branch is a moving line of development; a tag is a fixed bookmark on one commit, used for releases. Development stays on `main`; Actions re-attaches new APKs to the existing `en-build` tag/Release so download URLs never change.

---

## Build

### GitHub Actions (recommended)

`.github/workflows/build-english-apk.yml` builds three flavors and publishes them to the `en-build` release.

- Trigger: push to `main` (documentation-only changes skip the build), or run **Build English APK (TV + Mobile + Parent)** manually from the Actions tab.
- Outputs:
  - `QuizFirst-TV.apk` — Android TV / TV box / projector
  - `QuizFirst-Mobile.apk` — phone / tablet
  - `QuizFirst-Parent.apk` — parent app, also the QR code download target

All are **debug** builds: no signing secrets needed, package name carries a `.debug` suffix, and they can be installed alongside an official release build.

### Local

Requires JDK 17, Android SDK, Node.js and Gradle 8.14.3.

```bash
# 1. parent dashboard assets are required by the Android build
cd parent-ui
npm ci
npm run build

# 2. build TV / Mobile / Parent debug APKs
cd ../app/native
gradle assembleTvDebug assembleMobileDebug :parent:assembleDebug --no-daemon

# outputs
#   app/build/outputs/apk/tv/debug/app-tv-debug.apk
#   app/build/outputs/apk/mobile/debug/app-mobile-debug.apk
#   parent/build/outputs/apk/debug/parent-debug.apk
```

---

## Installing

1. Copy `QuizFirst-TV.apk` to a USB drive, or download it directly on the TV.
2. Sideload it (TV: `adb install`, or a file manager on the device).
3. Install `QuizFirst-Parent.apk` on your phone and follow the flow above to connect to the TV and fix permissions.
4. If an APK from a different signing key with the same package name is already installed, uninstall it first — otherwise you get `INSTALL_FAILED_UPDATE_INCOMPATIBLE`.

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
