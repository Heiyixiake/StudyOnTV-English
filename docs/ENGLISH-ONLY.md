# English-only audit

What this repository did to make StudyOnTV English, what is still Chinese, and what was deliberately left alone. Numbers were measured on this tree; re-run the commands at the bottom to refresh them.

## Done

### 1. Locale resources — zero Chinese

| Scope | Files | Chinese chars |
| --- | --- | --- |
| `app/web/assets/i18n/*.json` | 12 | 0 |
| `parent-ui/src/i18n/locales/*.json` | 12 | 0 |
| `app/native/app/src/main/res/values-*/strings.xml` | 11 | 0 |
| `app/native/parent/src/main/res/values-*/strings.xml` | 11 | 0 |
| `app/native/app/src/desktop/res/values-*/strings.xml` | 2 | 0 |

The files still exist (deleting them breaks `tsc` and `parent-ui/i18n-guard.mjs`, which uses `zh-CN.json` as its source pack), but every value is English.

### 2. Language entry points — English only

| File | Change |
| --- | --- |
| `app/native/app/src/main/java/com/studyontv/tv/AppLocale.kt` | `SUPPORTED = ["en"]`; `matchSupported()` and `effectiveCode()` always resolve to `en` |
| `app/native/parent/src/main/java/com/studyontv/parent/ParentLocale.kt` | `OPTIONS = [English]`; same forced resolution |
| `app/web/assets/js/i18n.js` | `SUPPORTED = ['en']`; Chinese fallback pack lookup removed |
| `parent-ui/src/i18n/locale-meta.ts` | `LANGUAGE_OPTIONS` / `SUPPORTED_LOCALES` reduced to `en`; `matchSupportedLocale()` returns `en` for any tag |

### 3. Question banks — zero Chinese

`data/seed.json` (47 questions, bundled into the APK) plus `data/banks/*.json` (English basics, math within 100, open-ended types, poetry knowledge). Question count, option arrays and answer indices are unchanged, so grading logic is untouched.

### 4. Update source — points here, not upstream

`Updater.kt`, `ParentUpdater.kt` and `ReleaseApkFetcher.kt` referenced `chadyi/StudyOnTV`, which would have offered the upstream Chinese release as an update and could have replaced this English build. All three now point at `Heiyixiake/StudyOnTV-English`, and `update.json` lists this repository's `en-build` assets at the same `versionCode` (76), so no update prompt appears.

## Still Chinese

### Kotlin source (`app/native`) — the main outstanding work

202 Kotlin files contain Chinese; 60,134 characters in total, of which about 17,541 sit inside string literals (potential UI text) and about 16,084 inside line comments (harmless). The rest are block comments and KDoc.

Production files with the largest literal counts: `GradingService.kt` (629), `KeepAlive.kt` (510), `GradingClient.kt` (439), `UpdateDownload.kt` (420), `UpdateActivity.kt` (397), `TvProvisioner.kt` (372), `StoreConfig.kt` (324), `ApkInstaller.kt` (280), `AdbClient.kt` (255), `LanBackupRoutes.kt` (221), `BankAutomation.kt` (211).

Much of this is UI copy that never went through `strings.xml`. Moving those strings into `values/strings.xml` and translating them is the highest-value optimization for this repository. `androidTest/` files also contain thousands of Chinese assertions, but they do not ship in the APK.

### Parent dashboard (`parent-ui/src`)

542 Chinese string literals across 32 files. Largest: `dev-preview.ts` (96, dev fixtures), `question-import-parsers.ts` (88, parser keywords — see below), `keepalive.ts` (64), `question-import.test.ts` (60), `schema.test.ts` (41), `schema.ts` (39), `rich-text.test.ts` (25), `question-import.ts` (22), `document-import.ts` (14).

### WebView JS (`app/web/assets/js`)

22 literals across 6 files: `app-answer.js` (9), `app-cards.js` (4), `app-quiz.js` (4), `app-nav.js` (2), `app-core.js` (1).

## Deliberately kept

- **Question-import parser keywords** (`parent-ui/src/question-import-parsers.ts`). These match Chinese question-bank syntax (`一、选择题`, `答案：`, `【解析】`, …). Translating them would break importing existing Chinese banks. Keep them and add English patterns alongside if needed.
- **Comments, KDoc and block comments.** Not rendered.
- **Test data.** `*.test.ts`, `androidTest/`, `src/test/` fixtures assert on Chinese samples; irrelevant to the shipped APK.

## Known risks / TODO

1. **pgyer (蒲公英) app key.** `ParentUpdater.kt` and `ReleaseApkFetcher.kt` still use the upstream `PGYER_SDK_API_KEY`. Once upstream publishes a version above `versionCode 76`, the parent app may offer that upstream build as an update. Either remove the pgyer path or register a separate app key.
2. **Bank marketplace.** `BankMarket.kt` points at `chadyi/StudyOnTV-banks`, whose banks are Chinese. Importing them into an English build is inconsistent with this repository's purpose. Decide: point at an English bank repo, or hide the marketplace.
3. **Remaining UI strings.** Everything listed under "Still Chinese" above that is user-visible.

## Re-measuring

```bash
# locale resources should report 0
python3 - <<'PY'
import glob, re
groups = {
 'web i18n': 'app/web/assets/i18n/*.json',
 'parent-ui i18n': 'parent-ui/src/i18n/locales/*.json',
 'app values': 'app/native/app/src/main/res/values*/strings.xml',
 'parent values': 'app/native/parent/src/main/res/values*/strings.xml',
 'desktop values': 'app/native/app/src/desktop/res/values*/strings.xml',
}
for k, p in groups.items():
    fs = [f for f in glob.glob(p) if f.endswith(('.json', '.xml'))]
    n = sum(len(re.findall(r'[\u4e00-\u9fff]', open(f, encoding='utf-8').read())) for f in fs)
    print(f'{k}: {len(fs)} files, {n} Chinese chars')
PY

# hardcoded literals
python3 - <<'PY'
import re, pathlib
from collections import Counter
pat = re.compile(r'"((?:[^"\\\n]|\\.)*)"')
c = Counter()
for p in pathlib.Path('app/native').rglob('*.kt'):
    s = p.read_text(encoding='utf-8', errors='ignore')
    for line in s.splitlines():
        for m in pat.finditer(line):
            if re.search(r'[\u4e00-\u9fff]', m.group(1)):
                c[p.as_posix()] += 1
print('kotlin files with Chinese literals:', len(c), '| total:', sum(c.values()))
for f, n in c.most_common(15):
    print(f'  {n:4d}  {f}')
PY
```
