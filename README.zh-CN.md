<div align="center">

# StudyOnTV 英文版

### 看电视前先答题 · 答案换时长

**[English](README.md) | 简体中文**

</div>

---

## 这是什么

本项目是 [chadyi/StudyOnTV](https://github.com/chadyi/StudyOnTV)（中文名「题了个题」）的**全英文版本**。

原项目的玩法是：电视看到一定时间就全屏弹出一道题，答对才能继续看，答错则追加等待时间——用"学习换娱乐时长"的方式做儿童防沉迷。

这个版本做了三件事：

1. **界面全英文** —— 原生界面、WebView 学习页、局域网家长面板，全部锁定英文
2. **题库全英文** —— 内置题库和 4 套示例题库改写为英文题目
3. **独立仓库** —— 不是 GitHub fork，历史从零开始，方便后续自由改造

> **重要**：无论你的电视或手机系统语言是中文还是英文，App 都保持英文。设备语言、本地存储的偏好、URL 参数都无法把它切回中文。

**下载地址**：https://github.com/Heiyixiake/StudyOnTV-English/releases/tag/en-build

---

## 相对上游改了什么

| 范围 | 改动 |
| --- | --- |
| 原生界面语言 | `AppLocale.kt` / `ParentLocale.kt`：所有语言标签一律解析为 `en`，语言列表只剩 English 一项 |
| WebView 学习页 | `app/web/assets/js/i18n.js`：`SUPPORTED` 缩减为 `['en']`，移除中文兜底包 |
| 家长面板（React） | `parent-ui/src/i18n/locale-meta.ts`：`LANGUAGE_OPTIONS`、`SUPPORTED_LOCALES` 只保留英文 |
| 语言包内容 | 全部 46 个语言资源文件改写为英文内容（WebView 12 个、家长面板 12 个、`:app` 原生 11 个、`:parent` 原生 11 个、桌面 2 个），**零中文字符** |
| 内置题库 | `data/seed.json`：47 道题改写为英文（英文诗歌与文学常识、语法词汇、英文题干数学题），答案与索引保持不变 |
| 示例题库 | `data/banks/*.json`：英语基础、100 以内加减法、开放题型、诗歌常识，全部英文 |
| 应用内更新源 | 原本指向上游 `chadyi/StudyOnTV`，已改为本仓库——否则上游发新版会把你的英文版"升级"回中文官方版 |
| 清理 | 移除上游中文界面截图（16 MB）、上游专用发布/认领 workflow、10 个上游多语言 README |

### 语言包文件为什么还留着

`parent-ui/src/i18n/index.tsx` 直接 import `zh-CN.json` 来生成 `MessageKey` 联合类型，`parent-ui/i18n-guard.mjs` 又拿它当源语言。物理删除会让 `tsc` 编译和语言守卫直接失败。

所以做法是：**文件保留，内容全换成英文**。运行时效果完全一致（用户永远只会看到英文），构建也更稳。

### 已知残留中文 —— 本仓库的首要优化任务

语言包是干净的，但**大量文案其实硬编码在源码里**，这才是"英文版某些角落还能看到中文"的真正原因。审计结果见 [`docs/ENGLISH-ONLY.md`](docs/ENGLISH-ONLY.md)：

| 范围 | 字符串字面量中的中文 |
| --- | --- |
| Kotlin 生产代码（`app/native/*/src/main`、`src/tv`、`src/mobile`、`src/desktop`） | 约 1.75 万字符，主要集中在 `GradingService`、`KeepAlive`、`GradingClient`、`UpdateDownload`、`UpdateActivity`、`TvProvisioner`、`StoreConfig` |
| Kotlin 测试代码（`androidTest`、`test`） | 数量很大，但不会打进 APK，可暂不处理 |
| 家长面板 `parent-ui/src` | 32 个文件共 542 处（`dev-preview.ts`、`keepalive.ts`、`schema.ts`、各类对话框） |
| WebView JS `app/web/assets/js` | 6 个文件共 22 处 |

**两类故意保留，不要动：**

- **题库导入解析器的中文关键词**（`question-import-parsers.ts`）—— 它们的作用正是识别中文题库文件，翻译掉会导致中文题库无法导入
- **代码注释和 KDoc** —— 用户看不到，不影响界面

其余用户真正能读到的文字，都应该搬进 `strings.xml` 再翻译。这是这个仓库第一步该做的事。

---

## 构建

### 方式一：GitHub Actions（推荐）

`.github/workflows/build-english-apk.yml` 会自动构建两个版本并发布到 `en-build` Release。

- **触发方式**：向 `main` 分支 push，或在 Actions 页面手动运行 **Build English APK (TV + Mobile)**
- **产物**：
  - `StudyOnTV-EN-TV-debug.apk` —— 电视 / 电视盒子 / 投影仪
  - `StudyOnTV-EN-Mobile-debug.apk` —— 手机 / 平板

两个都是 **debug 包**：不需要签名密钥，包名带 `.debug` 后缀，可以和官方正式包共存安装。

### 方式二：本地构建

需要 JDK 17、Android SDK、Node.js、Gradle 8.14.3。

```bash
# 1. 先构建家长面板资源（Android 构建依赖它）
cd parent-ui
npm ci
npm run build

# 2. 构建两个 debug APK
cd ../app/native
gradle assembleTvDebug assembleMobileDebug --no-daemon

# 产物位置
#   app/build/outputs/apk/tv/debug/app-tv-debug.apk
#   app/build/outputs/apk/mobile/debug/app-mobile-debug.apk
```

---

## 安装

1. 把 APK 拷到 U 盘，或直接在设备上下载
2. 侧载安装（电视可用 `adb install`，或用设备上的文件管理器）
3. 如果设备上已装了**同包名但签名不同**的版本（比如官方正式包），必须先卸载，否则会报 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`

> 实测三个主力 APK 加起来仅 22 MB 左右，U 盘容量不用纠结。

---

## 目录结构

```
data/
  seed.json                 内置题库，会打包进 APK
  banks/                    题库市场的示例题库
app/
  native/                   Android 应用（电视版 + 手机版 + 家长端）
  web/                      WebView 学习页及其语言包
parent-ui/                  React 家长面板
.github/workflows/          构建并发布 debug APK 的 CI
docs/ENGLISH-ONLY.md        英文化审计清单（改了什么、留了什么）
```

---

## 已知风险与后续计划

1. **源码硬编码中文** —— 见上文，约 1.75 万字符，需按模块分批搬进 `strings.xml`。建议顺序：先 `UpdateActivity` / `OnboardingActivity` 等必经页面，再后台服务层提示语
2. **蒲公英（PGY）appKey 仍是上游的** —— 上游发布新版本时可能误提示更新，建议换成自己的或移除
3. **题库市场仍指向 `chadyi/StudyOnTV-banks`** —— 该仓库内容是中文题库，正式发布前需处理

---

## 许可与归属

上游 `chadyi/StudyOnTV` 使用 **PERSONAL USE ONLY**（仅限个人使用）许可，本仓库作为衍生作品沿用同一条款，详见 [`LICENSE`](LICENSE)。仅限个人测试与学习，请勿商业分发。

原始代码、设计、题目内容的著作权归上游作者所有。本仓库仅包含本地化与题库改动。
