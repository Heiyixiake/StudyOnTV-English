<div align="center">

# StudyOnTV 英文版

### 看电视前先答题 · 答案换时长

**[English](README.md) | 简体中文**

</div>

---

## 这是什么

本项目是 [chadyi/StudyOnTV](https://github.com/chadyi/StudyOnTV)（中文名「题了个题」）的**全英文版本**。

原项目的玩法是：电视看到一定时间就全屏弹出一道题，答对才能继续看，答错则追加等待时间——用"学习换娱乐时长"的方式做儿童防沉迷。

这个版本做了四件事：

1. **界面全英文** —— 原生界面、WebView 学习页、局域网家长面板，全部锁定英文
2. **题库全英文** —— 内置题库和 4 套示例题库改写为英文题目
3. **家长端英文化 + ADB 遥控** —— 新增英文家长端 APK，可修权限、推送安装包、遥控电视
4. **独立仓库** —— 不是 GitHub fork，历史从零开始，方便后续自由改造

> **重要**：无论你的电视或手机系统语言是中文还是英文，App 都保持英文。设备语言、本地存储的偏好、URL 参数都无法把它切回中文。

**下载地址**：https://github.com/Heiyixiake/StudyOnTV-English/releases/tag/en-build

该 Release 固定包含三个免签名 debug APK：

| APK | 用途 | 直接下载 |
|---|---|---|
| `QuizFirst-TV.apk` | 电视 / 电视盒子 / 投影仪 | [下载](https://github.com/Heiyixiake/StudyOnTV-English/releases/download/en-build/QuizFirst-TV.apk) |
| `QuizFirst-Mobile.apk` | 手机 / 平板 | [下载](https://github.com/Heiyixiake/StudyOnTV-English/releases/download/en-build/QuizFirst-Mobile.apk) |
| `QuizFirst-Parent.apk` | 家长端：修权限 + ADB 遥控 + 推包 | [下载](https://github.com/Heiyixiake/StudyOnTV-English/releases/download/en-build/QuizFirst-Parent.apk) |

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

## 完整流程（U 盘交付 → 手机配置 → 日常使用）

这是为"U 盘交付给用户、用户只做最少操作"设计的链路：电视端负责播种，家长端负责配置，之后日常只用电视。

```text
[U 盘] QuizFirst-TV.apk
   │  ① 电视上用文件管理器安装
   ▼
[电视] 首次启动 → SetupQrActivity 二维码引导页
   │  ② 三步英文教程 + 二维码；遥控器可选 Open / Skip
   ▼
[手机] 扫码 → 下载 QuizFirst-Parent.apk
   │  ③ 安装家长端，手机与电视连同一 WiFi
   ▼
[家长端] ADB 向导：输入电视 IP:5555 → 电视点"一律允许"
   │  ④ 自动下发权限计划，需要时还能 push + pm install 换包
   ▼
[电视] 正常使用；改设置时用家长端遥控
```

### 步骤 1：U 盘装电视版

- 把 `QuizFirst-TV.apk` 拷进 U 盘，插到电视上，用电视的文件管理器打开安装；
- 或在同一 WiFi 下执行 `adb install -r QuizFirst-TV.apk`；
- 如果设备上装过**同包名但不同签名**的版本，先卸载，否则报 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`。

### 步骤 2：电视首次启动的二维码页

首次打开会出现 `SetupQrActivity` 引导页，只显示一次（之后由 `setupQrSeen` 标记跳过）：

- 三步英文教程：**Open download page** / **Install parent app** / **Grant permissions via ADB**；
- 两个遥控器可聚焦按钮：`Open download page`（打开下载页）和 `Skip for now · set up permissions`（跳过，自己去设置权限）；
- 二维码指向本仓库 Release 中 `QuizFirst-Parent.apk` 的**固定链接**，后续更新 APK 不会让旧二维码失效。

### 步骤 3：手机扫码装家长端

- 用手机相机/浏览器扫码，下载并安装 `QuizFirst-Parent.apk`；
- 手机和电视必须在**同一局域网**；
- 电视端先开启开发者选项中的 **ADB / 网络调试**（红米电视：设置 → 关于本机 → 连点版本号 → 开发者选项 → ADB 调试）。

### 步骤 4：家长端连电视并修权限

家长端内置纯 Kotlin ADB 客户端（`AdbClient` + `SocketTransport`），全程不需要电脑：

1. 在家长端输入电视的 `IP:5555`（例如 `192.168.2.122:5555`），点连接；
2. 电视上弹出调试授权框，勾选"一律允许"并确认；
3. 连接成功后下发权限计划：悬浮窗、通知使用权、后台白名单、`WRITE_SECURE_SETTINGS`、防卸载 Device Admin 等；
4. 需要换版本时，家长端把 APK push 到 `/data/local/tmp/studyontv-install.apk` 并执行 `pm install -r`，不用再插 U 盘。

> **防卸载说明**：部分 MIUI TV 固件裁剪了系统设备管理员设置页，`dpm set-active-admin` 虽返回成功，界面上可能仍显示未开启。这类 ROM 只能靠 ADB 设置，且不保证所有版本都生效——这是 ROM 限制，不是 App bug。

### 步骤 5：日常使用

- 电视正常答题、看时长；
- 改设置、临时遥控、重装 APK，都用手机家长端完成；
- 二维码和下载页都指向固定 Release，后续更新不会导致旧资料失效。

---

## 仓库里的分支与标签

你在仓库页面看到的 "1 branch / 2 tags" 是 Git 的两个不同概念：

| 名称 | 类型 | 含义 |
|---|---|---|
| `main` | 分支（branch） | 唯一的主开发线，所有改动都 push 到这里，它会一直往前走 |
| `en-build` | 标签（tag） | 英文版 APK 的发布快照，绑定 Release "QuizFirst (debug APKs)"，指向构建时的那次提交 |
| `cotest-build` | 标签（tag） | Co-Test 版 APK 的发布快照，绑定 Release "QuizFirst Co-Test APKs" |

**branch 与 tag 的区别：**

- 分支是一条会继续移动的线，适合持续开发；
- 标签是打在某个提交上的固定书签，适合标记发布版本。用户下载 Release 时拿到的就是 tag 对应的那份代码打出来的 APK；
- 日常开发只用 `main`，不用新建分支；更新 APK 时 GitHub Actions 会把新产物挂到 `en-build` 这个 tag / Release 上，tag 名字不变，下载链接也不变。

> 你看到的 "brash" 应该是 **branch**（分支）的拼写；GitHub 页面上的 "1 branch" 就是指 `main`。

---

## 构建

### 方式一：GitHub Actions（推荐）

`.github/workflows/build-english-apk.yml` 会自动构建**三个**版本并发布到 `en-build` Release。

- **触发方式**：向 `main` 分支 push（纯文档改动会跳过构建），或在 Actions 页面手动运行 **Build English APK (TV + Mobile + Parent)**
- **产物**（挂在 Release `en-build`）：
  - `QuizFirst-TV.apk` —— 电视 / 电视盒子 / 投影仪
  - `QuizFirst-Mobile.apk` —— 手机 / 平板
  - `QuizFirst-Parent.apk` —— 家长端，也是电视二维码的下载地址

三个都是 **debug 包**：不需要签名密钥，包名带 `.debug` 后缀，可以和官方正式包共存安装。

### 方式二：本地构建

需要 JDK 17、Android SDK、Node.js、Gradle 8.14.3。

```bash
# 1. 先构建家长面板资源（Android 构建依赖它）
cd parent-ui
npm ci
npm run build

# 2. 构建 TV / Mobile / Parent 三个 debug APK
cd ../app/native
gradle assembleTvDebug assembleMobileDebug :parent:assembleDebug --no-daemon

# 产物位置
#   app/build/outputs/apk/tv/debug/app-tv-debug.apk
#   app/build/outputs/apk/mobile/debug/app-mobile-debug.apk
#   parent/build/outputs/apk/debug/parent-debug.apk
```

---

## 安装

1. 把 TV APK 拷到 U 盘，或直接在设备上下载
2. 侧载安装（电视可用 `adb install`，或用设备上的文件管理器）
3. 手机安装 `QuizFirst-Parent.apk`，按上面的「完整流程」扫码连接电视并修权限
4. 如果设备上已装了**同包名但签名不同**的版本（比如官方正式包），必须先卸载，否则会报 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`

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
4. **防卸载在部分 MIUI TV 上受限** —— 系统设备管理员设置页被裁剪，ADB 设置可能不显示在界面上，不能保证所有固件生效
5. **U 盘商业化需授权** —— 上游为 PERSONAL USE ONLY，商业售卖前须联系原作者取得授权（见下方许可）

---

## 许可与归属

上游 `chadyi/StudyOnTV` 使用 **PERSONAL USE ONLY**（仅限个人使用）许可，本仓库作为衍生作品沿用同一条款，详见 [`LICENSE`](LICENSE)。仅限个人测试与学习，请勿商业分发。

原始代码、设计、题目内容的著作权归上游作者所有。本仓库仅包含本地化与题库改动。
