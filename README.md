<div align="center">

<img src="docs/assets/icon.png" width="132" alt="Sanyuanse icon: an original rounded square split into pure red, yellow and blue clock-like sectors, with no third-party logo artwork">

# 三原色 · Sanyuanse

**一个原生 Android 外壳里的三源漫画阅读器与插画阅读器**<br>
**One native Android reader for Bika, JMComic3 and Pixiv.**

开源 · 非官方第三方客户端 · 统一发现与榜单 · 按来源生效的搜索筛选 · 作者/汉化组芯片 · 本机收藏 / 下载 / 离线阅读

[![release](https://img.shields.io/github/v/release/lsz5h/sanyuanse?include_prereleases&label=release&color=orange)](https://github.com/lsz5h/sanyuanse/releases)
[![downloads](https://img.shields.io/github/downloads/lsz5h/sanyuanse/total?label=downloads&color=brightgreen)](https://github.com/lsz5h/sanyuanse/releases)
[![CI](https://img.shields.io/github/actions/workflow/status/lsz5h/sanyuanse/android-ci.yml?branch=main&label=CI)](https://github.com/lsz5h/sanyuanse/actions/workflows/android-ci.yml)
[![license](https://img.shields.io/github/license/lsz5h/sanyuanse?label=license&color=orange)](LICENSE)
![platform](https://img.shields.io/badge/platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white)
[![stars](https://img.shields.io/github/stars/lsz5h/sanyuanse?label=stars&color=blue)](https://github.com/lsz5h/sanyuanse/stargazers)

非官方 · 非商业 · 个人爱好项目 · 当前开发版 **v0.15.1-beta.1**

[**⬇ 下载 APK**](#download) · [截图](#screenshots) · [常见问题](#faq) · [架构](docs/ARCHITECTURE.md) · [构建](docs/BUILDING.md) · [参与贡献](CONTRIBUTING.md) · [更新日志](CHANGELOG.md)

</div>

> **三原色 / Sanyuanse**（formerly Heman / 合漫）是一个非商业的个人爱好项目，不是任何上游服务的官方应用。
>
> This repository contains source code only: no third-party web bundle, APK, account token or signing key is committed. A **clean developer-preview APK** built from this public source is attached to [GitHub Releases](https://github.com/lsz5h/sanyuanse/releases). See [Third-party assets and licensing](#third-party-assets-and-licensing).

---

<a id="download"></a>

## 下载 · Download

**当前开发者预览：v0.15.1-beta.1**（2027-01-02） · [Release notes](https://github.com/lsz5h/sanyuanse/releases/tag/v0.15.1-beta.1) · [全部版本](https://github.com/lsz5h/sanyuanse/releases) · [更新日志](CHANGELOG.md)

| 你的设备 | 推荐 APK | 大小 |
| --- | --- | ---: |
| 近几年大多数 Android 手机（64 位） | [⬇ sanyuanse-v0.15.1-beta.1-clean-arm64-v8a.apk](https://github.com/lsz5h/sanyuanse/releases/download/v0.15.1-beta.1/sanyuanse-v0.15.1-beta.1-clean-arm64-v8a.apk) | 6.96 MB |
| 老款 32 位 Android 手机 | [⬇ sanyuanse-v0.15.1-beta.1-clean-armeabi-v7a.apk](https://github.com/lsz5h/sanyuanse/releases/download/v0.15.1-beta.1/sanyuanse-v0.15.1-beta.1-clean-armeabi-v7a.apk) | 6.96 MB |
| x86_64 模拟器 / 开发测试 | [⬇ sanyuanse-v0.15.1-beta.1-clean-x86_64.apk](https://github.com/lsz5h/sanyuanse/releases/download/v0.15.1-beta.1/sanyuanse-v0.15.1-beta.1-clean-x86_64.apk) | 6.96 MB |

- 需要 **Android 8.0+（API 26+）**；v0.15.1-beta.1 与 v0.9–v0.15.0 使用同一把发布签名密钥，可直接从旧公开版覆盖升级。早期本地 debug 签名版本（v0.8 及以前）和测试签名的内部完整版不能直接覆盖，需先卸载对应版本。
- 校验文件：[SHA256SUMS.txt](https://github.com/lsz5h/sanyuanse/releases/download/v0.15.1-beta.1/SHA256SUMS.txt) · 发布签名公钥：[sanyuanse-release-cert.pem](https://github.com/lsz5h/sanyuanse/releases/download/v0.15.1-beta.1/sanyuanse-release-cert.pem)。各文件的 SHA-256 见下方[预览说明](#preview)。

> [!WARNING]
> **这是 beta 阶段的开发版，不是功能完整的消费级发行版；三端关键词同步第一版已接入（本地纠错/候选 + 多关键词芯片，详情页标签可带入统一搜索），本机收藏、统一下载与离线阅读也已接入第一版（仅本机持久化，不含跨设备同步）。** 公开 APK 是仅由本仓库源码构建的 **clean** 版，**不包含** JMComic3 与 Pixiv Viewer 的第三方网页 bundle：这两个来源的 WebView 登录/网页页面在此预览中不可用，原生搜索、详情与阅读器只在公共接口可用时工作。Bika 的已登录章节续读与真机触控/性能也尚未完成真机验证。详见 [Known gaps](#known-gaps) 和 [FAQ](#faq)。

<a id="screenshots"></a>

## Screenshots · 截图

<p align="center">
  <img src="docs/assets/screenshots/search.png" width="240" alt="Search type-ahead: typing frieren shows 葬送的芙莉莲 candidates">
  <img src="docs/assets/screenshots/sources.png" width="240" alt="Source settings with Bika, JMComic3 and Pixiv Viewer cards">
  <img src="docs/assets/screenshots/settings.png" width="240" alt="Settings center with appearance, privacy, cache and downloads, routing and source entries">
</p>

<sub>这三张截图来自 v0.14.0-beta.1 开发版；应用内展示的来源名称与图标归各自权利人所有，仅用于识别。</sub>

---

<a id="what-is-this"></a>

## v0.11 → v0.15.1 新功能 · What's new

- **多话与加载修复（v0.15.1-beta.1）**：JM `series` 章节解析接入，Pixiv 漫画系列按 `illust_series` 拉全章节目录，三端共用章节选择与逐话进度；JM 页图/下载图与封面在镜像 host 轮换时自动换线，首页/收藏/历史/搜索卡片封面具 fallback；Bika 章节接口失败按话数兜底，Pixiv 系列目录失败可重试。详情封面从实际返回 album 的 API host 重建并写回历史。
- **阅读器大补（v0.15.0-beta.1）**：齿轮成为唯一阅读设置入口，面板按阅读方式 / 自动阅读 / 背景与亮度 / 显示 / 条漫排版 / 手势与翻页 / 章节 / 阅读预设分组。新增 6 种背景色、屏幕压暗、页码与常亮开关、条漫页间距/左右留白、点按区域（默认 / 反转 / 仅控制栏）与三栏预览、音量键翻页与反转、按作品单独记忆阅读方式、自动裁白边、双页显示、自动识别条漫/页漫、3 槽阅读预设、双击/按钮进入的缩放浮层（双指 1–5 倍、拖动、适应屏幕/宽度/高度）、墨水屏灰度、自动进入下一章、跳过已读章节、跳页缩略图。自动滚动在教学式条漫中继续可用。
- **收藏更新流与首页（v0.15.0-beta.1）**：首页新增“继续阅读”卡片（最近 6 部及进度）和 Bika “收藏更新”流；收藏会保存上次检查到的章节数和更新时间，检查时显示“共 N 话 / 更新于日期”或“新增 N 话”，可一键检查更新。
- **搜索与下载（v0.15.0-beta.1）**：搜索提示精简，输入框右侧“筛选”面板支持仅中文、切换查看来源、Pixiv R-18/R-18G/AI 过滤；来源计数统一为“已加载/总数”，Pixiv 无总数时在还有下一页时显示 `?`。下载新增当前章快捷入口、暂停/继续、等待任务“优先”（不抢占正在下载的任务）。
- **三源自动选线（v0.15.0-beta.1）**：JM/Pixiv/Bika 共享线路健康引擎；Pixiv 六个 HibiAPI 节点自动选优/失败冷却，Bika 自动选择成对的 API/图片直连 IP 并在失败后切换、读取请求换线重试一次；JM/Pixiv 最近成功线路跨进程保留；Pixiv WebView 自动同步当前最优节点。分流中心显示当前自动线路/最近成功节点，仍可手动优先。
- **本地备份、须知与断网文案（v0.15.0-beta.1）**：支持 JSON 本地备份/恢复（收藏、历史、保存搜索、阅读设置/进度/按作品模式、Pixiv 过滤、主题、缓存模式；不含账号、线路和已下载图片）；首次启动显示 7 段《使用须知》并要求年满 18 岁确认，仓库补充 `DISCLAIMER.md` / `COPYRIGHT.md` / `PRIVACY.md`；首页、搜索、详情、阅读器、下载和更新下载遇到断网时统一显示“当前网络不可用，请检查网络连接后重试”，已有内容时提示已保留上次加载的内容。

- **应用内更新首次授权续接（v0.14.2-beta.1）**：修复 Android 8+ 首次开启“安装未知应用”时系统重启应用后，已下载/待安装状态丢失、需要重新下载的问题。下载完成和等待授权状态现在会持久化；授权后返回应用（即使进程被系统重建）会自动继续调起系统安装器。

- **作品代号搜索、反馈与诊断、应用内更新安装（v0.14.1-beta.1）**：搜索框可直接输入作品代号：纯数字同时查询 JMComic3 与 Pixiv（两边都有结果时各自保留在来源标签里并提示切换，单边命中时自动切到命中的来源）；24 位十六进制代号查询 Bika；也支持 `jm:` / `pixiv:` / `bika:` 前缀、`jm123` / `JM 123` 写法和 18comic/JM、Pixiv、Picacomic 的常见作品链接。设置 → 应用与关于新增“反馈与支持”：问题反馈、功能建议两个 GitHub Issue 入口，以及“复制诊断信息”（只包含应用版本、设备、系统、ABI、语言和当前 JM/Pixiv 线路，不含账号、Cookie、历史或内容）。应用更新可在应用内下载匹配 ABI 的 APK，显示进度条、百分比与字节数，下载完成后校验资产大小和 SHA-256（GitHub 提供 digest 时），按钮变为“安装”并自动调起系统安装器；Android 8+ 未授权“安装未知应用”时先打开系统设置并在返回后继续。更新仍由用户主动点击开始，不静默下载。
- **原生内容首页（v0.13.0-beta.1）**：首页顶部是品牌和搜索，下面是三来源混合的“今日推荐”大图轮播，再往下是各来源栏目——Pixiv 日榜、JMComic3 随机推荐、Bika 周榜（仅登录后加载）。未登录时不请求 Bika 的登录接口，而是显示“登录后加载周榜与随机推荐”；原版完整应用入口仍在首页最下方。新的扁平主题、8 个主题色和阅读时自动隐藏控件/系统栏也已加入。
- **三源统一发现页（v0.14.0-beta.1）**：底部导航新增“发现”。三个来源使用同一套来源标签、榜单/频道切换和作品网格，点作品仍进入统一原生详情。Bika 有日榜/周榜/月榜，以及推荐、最近更新、随机和内置频道；JM 有周排行/月排行/总排行、分类和热门标签；Pixiv 有日榜/周榜/月榜/男性向榜和热门标签。Bika 的榜单与频道需要登录（未登录会直接显示登录提示，不发匿名请求）；JM/Pixiv 不依赖 Bika 账号。频道横向滚动位置在切换来源或榜单/频道时会回到开头。
- **搜索语义与结构化筛选（v0.14.0-beta.1）**：语言（中文/汉化/chinese 等）只作用于 Bika 与 JM，按标题、标签、作者、汉化组等文本匹配；“无码/无修正”“全彩”等按别名匹配并保留各来源的本地化查询（如 Pixiv 的 フルカラー）。详情页的作者与汉化组可点击生成“作者”“汉化组”芯片，添加、排除、全新搜索都只作用于对应来源及其专用字段。单独搜索“中文”或某个汉化组时也会在本地校验字段，不再把来源的模糊搜索结果直接当作命中；不适用于当前来源的标签页会提示“当前筛选不适用于 …”。旧保存搜索里的“中文”标签会在读取时升级为新的语言筛选。
- **空结果处理与来源标识（v0.14.0-beta.1）**：搜索结果为空时显示通用提示、原始结果被附加条件过滤的数量，并列出可移除的筛选芯片与重试入口，不再只针对“中文”判断。漫画阅读器的加载页与顶栏统一显示“哔咔 BIKA / JMComic3 / Pixiv Viewer”，Bika 漫画不再先闪现 JMComic3。
- **界面精简与品牌开屏（v0.14.0-beta.1）**：发现页、来源设置、线路分流、存储与缓存、阅读设置中重复或过长的说明文案已删除或缩短。首页品牌图标改为三色风车 mark；系统启动图标与 Compose 开机画面也使用该图形、中性浅/深背景和“三原色”标题，桌面启动器图标仍是原来的纯三色三等分图形。
- **标签筛选与保存搜索（v0.14.0-beta.1）**：详情页标签点击弹出“添加到当前搜索 / 排除这个标签 / 全新搜索”；排除芯片单独标注，多芯片和排除条件可以保存为命名搜索，并在搜索首页一键打开；从详情添加、排除或新建搜索后提供撤销提示。搜索历史仍只保存单关键词。
- **本机收藏与统一下载（v0.14.0-beta.1）**：详情页标题信息下方的同一排操作里是“收藏 / 下载”（Bika 下载当前选中章节，JM/Pixiv 下载整部作品；Pixiv 下载跟随当前标准/原图切换），顶部和底部不再分别放收藏和下载。我的 → 收藏支持按来源筛选，并在有观看历史时显示“继续阅读”进度；我的 → 下载支持按来源筛选、查看进度/完成状态、取消/重试/删除并离线阅读。文件保存在应用私有目录；下载队列在应用进程存活时运行，被系统结束后下次启动会继续未完成任务。“仅 Wi‑Fi / 最大并发章节数”现在同时作用于 Bika 原生下载和统一详情下载；统一详情下载开启仅 Wi‑Fi 且当前不在 Wi‑Fi 时会失败，可在下载列表重试。Bika 页面读取和图片下载共用 Bika 原生的图片客户端、DirectDns 和同一份备用图床表，会自动回退到可用线路，不再在 UI 层另建一套手动线路。
- **统一存储、来源与分流界面（v0.14.0-beta.1）**：设置中心 → 缓存与下载 → 存储与缓存改为三原色原生页面，统一显示 Coil 图片缓存、Bika 原生下载和统一下载的体积、数量与条目，支持按项、按来源以及清理全部下载（均有确认）；清理图片缓存不影响收藏和离线文件。设置里的来源入口改为 Bika、JMComic3、Pixiv Viewer 三张同级来源卡。线路与分流页也使用同一套来源卡，Bika 的 DNS 候选、测速、最低延迟应用和恢复默认直接内嵌，不再跳转旧 DNS 页面；三个来源的候选列表默认收起，当前选择与操作按钮保持在同一视觉层级。主页下拉刷新会给每个来源设置上限（Bika 8 秒、其余来源 10 秒）；Bika 周榜与随机推荐并发取数并优先周榜，失败来源保留旧栏目并给出提示，刷新指示器在成功、失败或取消时都会复位。
- **Bika 不再从日常流程跳进原生应用（v0.13.0-beta.1）**：首页“去登录”和搜索“去哔咔登录”现在打开三原色内的 Bika 登录叠层（复用 Bika 登录/注册状态机），登录成功或取消都回到原页面；设置里退出登录也留在统一设置。完整原生 Bika 仍保留为明确入口（首页底部“来源与完整应用 → 哔咔 BIKA”和来源切换菜单）。
- **JM 封面与线路健康（v0.13.0-beta.1）**：封面按 JM `/setting` 返回的图片主机和 `/media/albums/{id}_3x4.jpg?v=…` 动态拼出并真实探测可用主机；记住上次成功线路和延迟，失败主机冷却后跳过，图片失败会重试并换线。
- **会话与返回修复（v0.13.0-beta.1）**：匿名 401 不再清除登录态；Bika 本地记住密码时可在会话失效后自动恢复一次，主动退出后不循环。Bika 根页、统一搜索、我的、设置叠层、详情/阅读器的系统返回都按层级回退，不再从 Bika 根页直接退出应用。
- **多语言 IP 与标签词库 + 输入联想（v0.12.0 起）**：内置两份离线词库，共 3617 条：`assets/search_aliases.json` 保留 867 条基础作品/角色词条（约 646 KB），`assets/search_extra.json` 新增 2750 条扩展（标签 1500、角色 700、作品 300、画师 250，约 1.21 MB）。基础词库来自 `scripts/build_search_aliases.py`（公开 AniList 标题/别名与 bangumi-data CC-BY-4.0 中文译名，加人工游戏/角色种子）；扩展词库来自 `scripts/build_search_extra.py`，按 Danbooru 图数从 danbooru-zh-dict 筛选，跳过与基础词库或已有扩展词冲突的别名，成人/梗别名也保留为可搜索别名，但正常名称优先。搜索框输入时会即时给出候选；重名或短词不自动猜，点候选后按 id 生成三源查询计划。
- **统一搜索词与语言映射（v0.11.2）**：提示词统一成规范中文标签（原神、初音未来、蔚蓝档案、Fate/stay night、葬送的芙莉莲、同人），去掉没有可靠对应的词。点同一个词时，Bika/JMComic3 用中文译名查询，Pixiv 用日文标签查询（例如 `初音未来 → 初音ミク`、`蔚蓝档案 → ブルーアーカイブ`、`葬送的芙莉莲 → 葬送のフリーレン`）。旧搜索历史里的别名自动归一到同一标签；未知的手输词原样发给三个来源，不猜测翻译。
- **界面精简（v0.11.1）**：搜索页顶部只留搜索框，去掉大标题、副标题和说明卡片；结果页去掉重复的查询标题/统计行，直接显示紧凑来源标签和更大的封面网格。待搜索时只保留最近搜索与关键词快捷标签；底栏更矮，首页/我的/历史/详情移除无意义的长说明，保留必要的步骤提示与陌生功能说明（内容偏好、更新、线路测速等）。
- **分段加载搜索结果**：不再把每个来源截断在 30 条。每个来源先载入第一批；继续下滑接近底部会自动取下一段，也可点列表底部的「加载更多」。Bika / JMComic3 / Pixiv 各自翻页、互不阻塞；已载入的卡片会保留，某一段失败时可单独重试，重复作品按 id 去重。
- **应用内更新下载与安装（v0.14.1 起）**：`设置中心 → 应用与关于 → 应用更新` 读取 GitHub Releases（无需登录），把标签版本与本机 `SANYUANSE_VERSION` 做语义版本比较；有新版本时点击“下载更新”会在应用内下载匹配本机 ABI 的 APK，显示进度条、百分比与已下载/总字节数；下载完成后校验资产大小与 SHA-256（GitHub 提供 digest 时），按钮变为“安装”并自动调起系统安装器。Android 8+ 未授权“安装未知应用”时会先打开系统设置，授权返回后继续。更新由用户主动点击开始，不静默下载；安装仍由系统安装器确认。v0.14.2 起，首次开启“安装未知应用”触发系统重启应用时，已下载/等待安装状态会持久化，授权后返回会自动继续安装。
- **清理缓存与存储**：`设置中心 → 缓存与下载 → 存储与缓存` 是三原色原生统一存储页，而不是 Bika 旧存储页：汇总 Coil 图片缓存、Bika 原生下载和统一下载，显示各自体积和条目；可清空 Coil 缓存、删除单个下载、清理某个来源的全部下载或清理全部下载（均需确认）。页面说明只影响缓存和离线文件，不影响收藏、历史或账号。
- **线路延迟测试**：`线路与分流中心` 把 Bika DNS 直连、JMComic3 主机和 Pixiv HibiAPI 节点放进同一套来源卡。JM/Pixiv 可一键并发测试全部候选的真实端到端延迟，Bika 可刷新候选并测量直连 IP 握手延迟、显式应用最低延迟或恢复默认；三个来源的候选列表均默认收起，当前线路始终可见。测速仅供参考；除 Bika 的“应用最低延迟”外不会自动切换线路。

---

## What is this?

Sanyuanse is an experimental Android app that puts three different content sources behind one Material You interface:

| Source | Role in the app | Implementation |
|---|---|---|
| **BIKA / 哔咔** | The native host | Built from the open-source third-party [BIKA v1.11.28](https://github.com/shizq123/BIKA) codebase (Kotlin, Jetpack Compose, Hilt, Room, Ktor, Coil) |
| **JMComic3** | Comic source | The app's bundled web client, embedded in a persistent WebView for login/account-specific long-tail screens, plus a native search/detail/reader built on top of the same API |
| **Pixiv Viewer** | Illustration / manga source | The open-source Pixiv Viewer 1.6 web distribution for login/settings, plus native search, native details and a native reader/gallery |

The goal is not to be three bookmarked web apps. It is one app with a shared search box, shared search history, shared visual language, native reading surfaces, and one place to manage routing and source settings.

## 关于这个项目 · A personal hobby project

**三原色（Sanyuanse）是一个纯粹出于个人兴趣、在课余时间慢慢做出来的非商业实验项目。** 它不是公司产品，不是任何官方客户端，也不以盈利、引流或替代原软件为目的。最初只是想做一个实验：能不能把自己日常使用的三个内容来源，放进一个更顺手、更统一的 Android 应用里，同时借这个过程学习 Kotlin、Jetpack Compose 和真实项目里的软件工程。

**它是基于什么做的**

- 以开源第三方哔咔客户端 **BIKA v1.11.28**（GPL-3.0）的完整 Android 源码作为原生宿主和基础架构；账号、阅读器、下载、DNS 等很多能力来自上游作者。
- 接入开源的 **Pixiv Viewer** Web 客户端（上游仓库 `asadahimeka/pixiv-viewer-app`，固定参考提交 `3ec50be7`，MIT 许可）。网页发行包仅在本地准备，不随本仓库公开分发。
- JMComic3 部分来自作者在本地使用的一份 **JMComic3 2.0.26** 客户端 Web 资源及其 source map：去掉了启动更新/广告，并在其 API 形态之上实现了原生搜索、详情和阅读。该 bundle 不随本仓库公开分发，相关权利归原权利人；本项目不是 JMComic3 官方产品，也不声称已取得其源代码授权。
- 原生统一搜索、详情、阅读器、设置与线路入口、图标、文档等 Sanyuanse 新增部分由作者与 AI 协作完成，按 GPL-3.0 发布。

完整的上游链接、开源项目、API 服务和开发工具链接见 **[docs/SOURCES.md](docs/SOURCES.md)**；一份可以直接用于项目展示/发布介绍的文案见 **[SHOWCASE.md](SHOWCASE.md)**。

**DeepSeek 人机协作声明**

Sanyuanse 是在 **DeepSeek Harness** 中借助 DeepSeek 驱动的编码智能体完成的一个人机协作产品。DeepSeek 参与代码阅读与实现、接口侦查、调试、测试方案、架构整理、文档编写与图标素材制作；作者负责提出目标、体验取舍、真机测试、资源使用决定和最终发布。AI 会犯错，代码中也明确标注了尚未完成真机验证的部分；项目不把“AI 生成”当作正确性的保证。DeepSeek 是本次开发使用的 AI 工具，不是本项目的出资方、官方背书方或共同权利人。

> **Adult-content notice / 适龄提示：** Some upstream sources (BIKA and JMComic3) are services intended for adults. Sanyuanse does not produce, host or sell content. Links in the source docs are for attribution only; do not access them if you are not legally an adult in your jurisdiction. / 部分上游来源面向成年人；本仓库不托管、不生产任何内容，来源链接仅供说明，请自行遵守所在地法律。

**声明与合规 · Notices**

- [使用须知与免责声明](DISCLAIMER.md)：适龄、账号与平台风险、人机协作、数据与第三方服务、使用限制与责任边界。
- [版权、商标与 DMCA](COPYRIGHT.md)：内容来源、权利人投诉路径、第三方素材与再分发许可。
- [隐私说明](PRIVACY.md)：本机数据、第三方请求、诊断信息与本地备份。
- [安全政策](SECURITY.md)：漏洞报告与敏感信息处理。

应用首次启动时会显示精简版使用须知，需要勾选“我已年满 18 周岁并已阅读上述内容”后才能进入；完整版本也可以在 设置 → 应用与关于 → 关于与开源声明 → 使用须知与适龄提示 中随时查看。

## Feature status (v0.15.1-beta.1)

### Working / implemented in source

- **One native shell**: bottom navigation is now `首页 / 搜索 / 我的` — brand names are content sources, not top-level destinations.
- **Native content home (v0.13)**: `UnifiedHomeViewModel` starts three independent feeds and renders a mixed-source hero plus Pixiv daily / JM random / Bika weekly shelves. Bika is requested only when a token exists; the logged-out state shows a login hint instead of triggering an anonymous 401. All original full-app entries remain at the bottom.
- **Persistent source screens**: JM and Pixiv WebViews are kept alive across tab switches (history, scroll and login state survive); the full Bika native app remains available as its own source tab.
- **Bika inside the unified shell (v0.13)**: Bika login/registration run in a dedicated `BikaLoginOverlay` that uses Bika's auth state machine without mounting the full Bika content graph. Home/search login prompts open it, successful login returns to the caller, and exiting Bika local settings stays in unified settings. The full native Bika entry is still present and explicit.
- **Flat theme + immersive reader (v0.13)**: neutral base surfaces with eight accent colors; less rounded cards, tab rows and bottom dock. In the manga reader a page swipe hides all controls and system bars, leaving only a compact top-right time/battery capsule.
- **JM cover and route health (v0.13)**: covers resolve from `/setting` image hosts and the original `/media/albums/{id}_3x4.jpg?v={update_at}` rule after probing real images; successful hosts and latency are remembered, failed hosts cool down for 60 seconds, and page-image failures retry with another host.
- **Native unified search (v0.8 tabs + poster grid)**: a single query fans out to Bika, JM and Pixiv concurrently, then shows one source at a time behind **three horizontal category tabs** (哔咔 / JMComic3 / Pixiv). Each tab carries its own loading/error/count state; a slow source never pushes another to the bottom. Results use an adaptive two-column manga-style poster grid, and each source can be retried independently.
- **Source-scoped semantic search and creator chips (local dev)**: the included/excluded chip model now carries a structured field (`author`, `team`, `language`, `text`) and an optional source scope. Language aliases only apply to Bika/JM and match Bika's `chineseTeam`; author/team chips from detail pages verify their dedicated metadata field; semantic tags such as 无码/无修正 and 全彩 match equivalent wording while keeping localized per-source queries. Structured filters are verified locally even when they are the only/base chip, and a source that none of the chosen chips applies to reports a scoped-out empty state instead of issuing a request. Empty results show raw-filtered counts plus removable filter buttons and retry; saved searches persist field/scope (legacy 中文 tags are upgraded on decode).
- **Work-code search (v0.14.1)**: the search box recognizes work codes before normal keyword planning. Bare digits query JM and Pixiv in parallel; 24-char hex (or `bika:`) targets Bika; `jm:` / `pixiv:` / `bika:`, `jm123` / `JM 123`, and common 18comic/JM, Pixiv and Picacomic artwork URLs are accepted. Code results use the native album/illust/comic-detail endpoints, live in their source tab, auto-focus the first source that returns a work, and show a notice when both JM and Pixiv find the numeric code.
- **Search history**: local, deduplicated, most-recent-first, up to 20 entries; tap to search again or clear the list.
- **Canonical prompts + per-source query language (v0.11.2)**: `SearchKeywordPlanner` maps one canonical Chinese label to source-specific query variants. Bika/JMComic3 use Chinese translated titles; Pixiv uses Japanese tag forms (e.g. 初音未来 → 初音ミク, 蔚蓝档案 → ブルーアーカイブ, 葬送的芙莉莲 → 葬送のフリーレン). Unknown free text is sent unchanged. The first variant is primary; later variants are tried only when that source's first page is empty, and whichever variant produced results is remembered in `SourceSearchState.appliedQuery` so retry/load-more never switch language mid-pagination. Search history is normalized to the canonical label (old stored aliases included).
- **Scalable alias dictionary + type-ahead (v0.12.0+)**: aliases moved out of Kotlin into two bundled assets: `assets/search_aliases.json` (867 curated/base entries, ~646 KB) and `assets/search_extra.json` (2750 Danbooru-derived tags/characters/works/authors, ~1.21 MB) for 3617 entries total. Base entries are generated by `scripts/build_search_aliases.py` from popular AniList anime/manga titles & synonyms + bangumi-data Chinese/English translations (CC-BY-4.0) plus 11 curated seeds. Extra entries are generated by `scripts/build_search_extra.py` from `danbooru-zh-dict`, ranked by Danbooru usage, with meta/format tags and aliases colliding with the base or an earlier extra entry skipped. Adult/meme aliases from the source are retained as searchable aliases; ordinary names are preferred when choosing the primary Pixiv query. `SearchKeywordPlanner` loads both in `Application.onCreate` (base first), does punctuation/case/width-insensitive lookup, returns `candidates(prefix/substring)` for a compact panel below the search box, and auto-plans only exact canonical labels or unique aliases of at least 3 chars. Short/generic/ambiguous aliases (e.g. fma → two FMA entries) are never guessed: the user taps a candidate row and `submitCandidate(id)` uses `planById` instead. English type-ahead matches whole-word prefixes (so fma no longer matches "of magic"/"of massacre" substrings); CJK queries still match anywhere in a title. Unknown words still pass through raw. Data attribution lives in each asset's `sources` metadata, the generator scripts, and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md); no synopsis, images, user data or machine translation is included.
- **Segmented unified search (v0.11)**: real server-side pagination for all three sources. JMComic3 returns up to 80 works per segment, Pixiv up to 30 per HibiAPI page, and Bika follows its `pages` field. Scrolling near the grid end auto-loads the next segment; a footer button loads more manually. Loaded cards stay on screen if a later segment fails, with per-segment retry.
- **Compact search/home UI (v0.11.1)**: the search page has no heading or explanatory cards — just the search field, then compact source tabs + a larger-poster grid. Search intro keeps only recent-search and suggestion chips. Result cards use tighter padding and a taller poster ratio; the bottom dock is 50 dp high with smaller margins/icons. Source tabs no longer repeat a separate query/count header row.
- **One native detail template for all three sources (v0.8)**: Bika search results now open the same Kotlin detail shell as JM/Pixiv instead of pushing into Bika's native navigation graph. Bika adds a native chapter catalogue to the shared template (chapter cards, selected state, resume label), while JM/Pixiv keep their source-specific metadata. Back from a reader returns to this detail; back again returns to the search result tab — never to Bika's native home.
- **Shared native manga reader (v0.7+, now also Bika chapters)** for JM comics, Bika chapters and Pixiv manga items, brought much closer to Bika's own reading surface:
  - edge-to-edge dark page canvas, keep-screen-on, immersive system bars that show/hide together with the reader chrome;
  - tap-zone controls: centre toggles the controls, left/right areas turn pages (direction-aware for RTL); a floating page badge appears while the controls are hidden;
  - four layouts: **条漫 / webtoon continuous vertical**, **single page LTR**, **single page RTL**, **single page top-to-bottom**;
  - bottom scrubber slider, previous/next page buttons, jump-to-page dialog with validation, and a reading-settings bottom sheet;
  - reading mode, eye-care dim level and auto-scroll speed are persisted; auto-scroll (1–10 speed, removable HUD) is available in webtoon mode and pauses automatically at the end;
  - per-work/per-chapter reading progress is saved and resumed for JM albums, Bika chapters and Pixiv manga;
  - decoded pages use a memory-bounded LRU cache and adjacent pages are prefetched, with in-flight request deduplication and per-page retry;
  - JM page-slice descrambling ported from the web client's own `scramble_image` algorithm.
- **Pixiv gallery mode** for illustrations (`type=illust`): separate left/right paging viewer instead of the manga reader.
- **Native settings hub** (`我的 → 设置中心`):
  - the former 10/20/30 result cap is replaced by segmented loading (v0.11); each source tab shows “loaded/total” (Pixiv shows `loaded/?` while a next page exists, because its public nodes do not expose a total);
  - **Bika content preference**: edit the shared Bika blocked-tag list natively (add/remove chips). Those tags are applied to unified Bika search results and remain the same list used by Bika's own feeds;
  - **Pixiv content preferences**: R-18 / R-18G / AI-generated visibility with age confirmation for restricted switches, plus native tag blacklist and artist-ID blacklist fields. The same preferences are applied to native Pixiv search and mirrored into the bundled viewer's own local-storage keys when it is open;
  - **Bika local settings (full source only)**: Bika's own night mode, font size, screenshot protection, download limits, logs, DNS and blocked-tag screens remain available inside the full Bika source. In the unified shell, the shared controls and the embedded Bika DNS card live in the native settings centre.
- **Routing centre** (`设置中心 → 线路与分流中心`):
  - all three sources share the same `SourceSettingsCard` layout, current-selection summary, action row and collapsed candidate list;
  - JM host list (auto or manual, persisted, used by native search/detail/pages and synced to the WebView);
  - Pixiv HibiAPI node list (auto or manual, persisted, used by native search/detail and synced to the WebView);
  - Bika DNS direct/split-routing is embedded in its own source card: refresh/test candidates, apply the lowest-latency paired API/image IPs, restore defaults, or manually choose an IP. It no longer jumps to Bika's old DNS screen from the unified routing centre;
  - **one-shot latency tests (v0.11, embedded Bika DNS since local UI-parity build)**: one real request per candidate JM host / Pixiv node is sent concurrently; each row shows milliseconds or timeout/unavailable and the fastest successful line is highlighted as a text hint. Since v0.15.0-beta.1 JM/Pixiv/Bika all use automatic health-based routing; the latency button remains an explicit advisory test, while manual priority is still available.
- **Unified storage centre (local UI-parity build)**: `设置中心 → 缓存与下载 → 存储与缓存` opens the app-level native `UnifiedStorageScreen`; it combines Coil cache, Bika's native download tasks and `UnifiedDownloads` page files in one overview and lets each group or individual task be removed after confirmation. The old Bika `StorageManagerScreen` remains only for the full Bika app.
- **GitHub update checker and in-app installer (v0.11, beta-aware since v0.13, in-app download since v0.14.1)**: `设置中心 → 应用与关于 → 应用更新` compares the app version with the latest GitHub Release, shows release notes excerpt and device ABI. Version ordering follows `alpha < beta < rc < stable` and numeric beta identifiers (`beta.2 < beta.10`). On a user tap of “下载更新”, `UnifiedUpdateViewModel` streams the matching ABI APK from a trusted GitHub release URL into the app's external files directory, shows a progress bar/percentage/bytes, verifies the API-reported size and SHA-256 digest when present, then changes the button to “安装” and opens the Android package installer through the existing FileProvider (including the Android 8+ unknown-apps permission flow). No token and no silent download; installation still needs the user's confirmation in the system installer.
- **Pure tricolor launcher icon (v0.9.0-alpha, kept in v0.10)**: radial clock-style 120° thirds (12/4/8 o’clock) in red/yellow/blue with only the three colours and thin cream separators. The launcher, round icon, adaptive layers and splash mark contain no upstream source-logo artwork. **Inside the app**, the original Bika / JMComic3 / Pixiv Viewer icons are shown on the source hub, native detail pages and unified history rows to identify each app/source; they are not used as the Sanyuanse launcher identity. Those names and logo artwork remain the property of their respective owners; this is an unofficial project with no endorsement.
- **Unified brand mark and launch screen (local dev)**: home, launcher layers and the Android/compat splash now use one cream-backed three-petal tricolor mark (blue/pink/yellow); the system splash background is neutral light/dark instead of Bika pink/black, and a brief Compose launch overlay shows the mark, 三原色 title and source line while the app loads. Redundant explanatory copy was removed from Discover, source settings, routing, storage and reader settings.
- **In-app declaration screen (v0.6.0-alpha)**: 我的 → 关于 card / 设置中心 → 关于与开源声明; includes hobby/non-commercial/unofficial statement, source/license credits, DeepSeek human–AI collaboration disclosure, adult-content notice and clickable upstream links.
- **In-app feedback & diagnostics (v0.14.1)**: 设置 → 应用与关于 → 反馈与支持 provides direct GitHub Issue-form links (问题反馈 / 功能建议) and a 复制诊断信息 button. Diagnostics contain only app version/versionCode/versionName/build type, package name, device manufacturer/model, Android release/API, supported ABIs, locale and the selected public JM/Pixiv route hosts; no account names, tokens, cookies, history, downloads or content titles.
- **Suggested search keywords (v0.6.0-alpha)**: quick chips on the empty search screen start a unified search immediately.

<a id="known-gaps"></a>

### Known gaps / roadmap

- Bika's unified detail is reading-focused: source-account likes, favourites and comments remain in Bika's full native source tab. Local favourites and downloads are separate unified features and do not sync with Bika's account favourites.
- JM's cross-cutting native preference is currently routing/host selection. Its web language, dark mode and dynamic image-source settings are source-page appearance/transport controls and are not duplicated in native settings yet; Pixiv's language/proxy/quality controls likewise stay source-specific.
- Routing centre now embeds Bika's DNS direct-IP tests in the same source-card layout as JM hosts and Pixiv nodes. All three sources select healthy routes automatically; the latency button is an explicit advisory test, manual priority remains available, and automatic routing is best-effort rather than a guarantee of speed or availability.
- **Cross-source search-term synchronization is planned, not in this beta**: the offline dictionary maps a canonical title to each source's own query language, but it does not yet share one unified query state across the three source pages.
- **Unified local data is device-only**: watch history (latest 100 works), local favourites (latest 500) and the unified download queue live on this device and are not synced across devices. Downloads are stored in app-private storage and can be deleted per item from 我的 → 下载; there is no CBZ export, folder/category management for favourites, or WorkManager/foreground-service queue yet. If Android kills the app process, pending tasks resume on the next app launch.
- Pixiv novels are not part of the native reader yet; native image viewer has no pinch-zoom/save.
- The unified shell, unified discovery, source-scoped search, work-code search, local favourites/downloads, native readers, settings/storage/routing, feedback cards and update card are compile-tested and smoke-tested on the headless Android 11 x86_64 emulator on the NAS using the data-preserving development install. v0.15.1-beta.1 checks are listed below and in the changelog; physical-device gestures/performance still need a real-device pass. Pixiv *illustrations* intentionally keep the simpler gallery viewer. Reader zoom is a separate page overlay (not pinch zoom inside the pager), and tap-zone preview does not yet support drag-to-edit regions.
- R8 release builds and the separate release signing key are in place since v0.9; reproducible local asset preparation, versioned data migrations and a store-ready release pipeline are still not polished.
- No third-party web bundle is included in this repository, so a fresh clone is a *source checkout*, not an out-of-the-box full app build until you follow [docs/BUILDING.md](docs/BUILDING.md#prepare-the-web-sources).

See [ROADMAP.md](ROADMAP.md) and [CHANGELOG.md](CHANGELOG.md).

## Architecture at a glance

```mermaid
flowchart TB
    MainActivity --> UnifiedRoot
    UnifiedRoot --> Home[Home / Mine / Settings / Routing]
    UnifiedRoot --> Search[UnifiedSearchScreen]
    UnifiedRoot --> Bika[BikaApp: official native UI]
    UnifiedRoot --> JMView[Persistent JM WebView]
    UnifiedRoot --> PixivView[Persistent Pixiv WebView]
    UnifiedRoot --> Detail[NativeDetailScreen]
    Detail --> MangaReader[Shared native manga reader]
    Detail --> Gallery[Pixiv gallery viewer]
    Search --> VM[UnifiedSearchViewModel]
    VM --> BikaNet[BikaDataSource / official network stack]
    VM --> JMClient[JmSearchClient]
    VM --> PixClient[PixivSearchClient]
    JMClient --> JMDetail[JM album / comic_read / page decoder]
    PixClient --> PixDetail[Pixiv illust detail / images]
    Settings[NativeSettingsCenter] --> Routing[NativeRoutingCenter]
    Routing --> Prefs[UnifiedRouting SharedPreferences]
    Prefs --> JMClient
    Prefs --> PixClient
```

More detail: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

### Our code, in one place

Most Sanyuanse-specific code lives in `app/src/main/kotlin/com/shizq/bika/ui/`:

| File | Responsibility |
|---|---|
| `UnifiedRoot.kt` | App-level scaffold, tabs, persistent WebViews, native overlays, settings/routing entry points |
| `UnifiedHomeViewModel.kt` / `UnifiedHomeScreen.kt` | Native home feed: mixed hero, Pixiv/JM/Bika shelves, login hint and failure retry |
| `UnifiedDiscoverViewModel.kt` / `UnifiedDiscoverScreen.kt` | Three-source discovery page: ranking modes, channels, hot tags and a shared native result grid |
| `UnifiedStorageScreen.kt` | App-level native storage centre: Coil cache, Bika native downloads and unified downloads with confirmed cleanup actions |
| `BikaLoginOverlay.kt` | Bika login/registration flow hosted inside the unified shell without mounting the full Bika content graph |
| `UnifiedSearchViewModel.kt` | Concurrent three-source search orchestration, per-source state, retry and search-history state |
| `UnifiedPreferencesViewModel.kt` | Bridges Bika's persisted blocked-tag list into the unified native UI |
| `UnifiedSearchClients.kt` | Native JM and Pixiv clients plus normalized search/detail models |
| `UnifiedSearchScreen.kt` | Material 3 unified search UI |
| `NativeDetailViewModel.kt` | Native detail/reader state machine |
| `NativeDetailScreen.kt` | One native detail layout for Bika/JM/Pixiv, Bika chapter catalogue, reader dispatch and Pixiv gallery viewer |
| `UnifiedMangaReader.kt` | Shared Bika/JM/Pixiv-manga reader: immersive controls, gesture zones, modes, progress, auto-scroll, eye-care veil and page cache |
| `JmPageLoader.kt` | Native JM page download and slice-rearrangement decoder |
| `UnifiedRouting.kt` | Unified-shell preferences (routing choices, theme accent, search history, reader mode/dim/auto-speed/progress, Bika/Pixiv display filters and block lists) |
| `JmRouteHealth.kt` | Remembers successful JM hosts/latency, orders healthy routes and cools failed hosts down |
| `NativeSettingsScreen.kt` | Native settings hub: three-source settings cards, embedded routing/DNS centre, content preferences, updates, About/Legal |

Sanyuanse-specific modifications to upstream Bika are intentionally small: `MainActivity.kt`, `BikaApp.kt`, manifest/resources, plus the files above. This initial public snapshot is based on upstream tag `v1.11.28`; compare it against that tag in a fresh upstream checkout to see the exact delta. Subsequent Sanyuanse changes are in `git log`.

## Third-party assets and licensing

This repository is **not** a redistribution of the three full apps. In particular:

| Component | Included here? | License / status |
|---|---|---|
| BIKA v1.11.28 source | Yes, forked from upstream Git history | GPL-3.0. Original repository: <https://github.com/shizq123/BIKA> |
| Sanyuanse changes | Yes | GPL-3.0 (as a derivative of Bika; see [LICENSE](LICENSE)) |
| Pixiv Viewer app/source | No (only public upstream links) | **MIT**. Upstream: <https://github.com/asadahimeka/pixiv-viewer-app>, commit `3ec50be7`; copyright notice and full MIT text retained in [third_party/PixivViewer-LICENSE.txt](third_party/PixivViewer-LICENSE.txt). Obtain/build the web distribution yourself; keep the notice if you redistribute it |
| HibiAPI (public API implementation / nodes) | No | Apache-2.0 upstream: <https://github.com/mixmoe/HibiAPI>; Sanyuanse calls public community nodes of the Pixiv API family, not a Sanyuanse-operated service |
| JMComic3 web bundle | No | Third-party proprietary material; distribution rights are not granted by this repo. Bring your own legally obtained/prepared local bundle; see docs/BUILDING.md |
| Logos / brand names | The **launcher icon is original pure tricolor artwork**. Original Bika / JMComic3 / Pixiv Viewer icons are included **inside the app** to identify the respective sources. | Names and trademarks belong to their respective owners; this is an unofficial project. If you reuse the in-app icons, you are responsible for the right to redistribute them. |
| Gradle dependencies | Fetch from Maven repositories, not vendored | Their own licenses; see dependency manifests |

> If you fork and publish an APK or a repository containing third-party web bundles or logos, **you** are responsible for having the right to redistribute them and for complying with all applicable licenses (including retaining the MIT copyright notice for Pixiv Viewer if its code/distribution is included, and any permission required for JMComic3 material). This repository deliberately stays on the safe side by keeping those bundles out of Git.

<a id="preview"></a>

## Clean public developer preview (v0.15.1-beta.1)

The current development binary is attached to [Releases · v0.15.1-beta.1](https://github.com/lsz5h/sanyuanse/releases/tag/v0.15.1-beta.1). It is built by the Gradle **release** variant on a NAS from this public source only, then signed with the dedicated Sanyuanse release key. The launcher identity remains original tricolor artwork; original Bika/JMComic3/Pixiv Viewer icons appear only inside the app for source recognition. No third-party web bundles are included. This release is published as the latest GitHub release (same convention as previous alpha/beta builds); the `beta.1` tag marks it as a development build — physical-device verification, fuller native settings adapters and Pixiv novels remain open work. The earlier v0.9.0-alpha release temporarily used custom in-app badges; v0.10 restored the original in-app icons and v0.11.1 keeps that branding.

| Asset | ABI | Size | SHA-256 |
|---|---|---:|---|
| `sanyuanse-v0.15.1-beta.1-clean-arm64-v8a.apk` | arm64-v8a | 6,956,525 bytes | `747808aca6f0c635f7de6a54271be6d0f70171103bbdd6fb696d6ab38ad29ab5` |
| `sanyuanse-v0.15.1-beta.1-clean-armeabi-v7a.apk` | armeabi-v7a | 6,956,529 bytes | `935ba9dd7a7ae48caaf294740b4fd5123fcc5282a3cf25e449558be32874109b` |
| `sanyuanse-v0.15.1-beta.1-clean-x86_64.apk` | x86_64 (emulator) | 6,956,519 bytes | `a09201adde2c751c57c78637c93f303508cdc12c09201e6eab90202464899fed` |

- App label: 三原色 · package `com.shizq.bika.unified` · `versionCode 91` · `versionName 1.11.28` (inherited upstream value). In-app Sanyuanse version: `v0.15.1-beta.1`.
- Release signing certificate SHA-256: `C5:79:32:9E:37:94:1B:3C:3D:41:39:DC:02:4B:5E:00:10:47:72:C5:26:71:63:54:71:AE:20:B4:CC:B5:61:C8`. The public certificate is attached to the release; the private key is kept outside Git with an encrypted backup.
- **Signing / upgrade path:** v0.15.1-beta.1 uses the same release key as v0.9–v0.15.0, so it installs as an upgrade over any of them. That key is distinct from the development key used by earlier local debug-signed builds (and by the unlisted internal full build): uninstall an old 三原色/合漫 debug or internal build before installing this preview on the same phone.
- **What works (v0.15.1-beta.1):** everything from v0.15.0 plus multi-chapter JM series, complete Pixiv manga-series catalogues, shared chapter selection/per-chapter progress/auto-next/skip-read, current-chapter downloads for series, cover rebuild from the API host that served the album, JM image/cover mirror fallback across home/history/favourites/search, retry handling on partial-connectivity networks, Bika chapter-list fallback and a retryable Pixiv series failure. The clean release package is verified for `versionCode 91`, `versionName 1.11.28`, in-app `v0.15.1-beta.1`, release-key signature, DEX version string and the absence of JM/Pixiv web bundles (each APK contains only `assets/web/README.md`).
- **v0.15.1-beta.1 verification:** full JVM app suite **290/290** and `core:network` **61/61**, total **351/351**, with zero failures/errors. Emulator checks covered JM `1028670` (45 chapters / 514 pages), Pixiv series `340649` (35 / 200) and single work `154105794` (36 pages), plus an 11-chapter Bika work; chapter selection/resume, auto-next/skip-read, series download-current-chapter, detail/home covers and image mirror fallback. The clean build completed in **180s** (3m0s; 182s including signing) with the `8G/9G/1G` memory scope. Image mirror and cover fallback paths are covered by unit tests and real mirror probes.
- **What is intentionally missing:** JMComic3 and Pixiv Viewer web bundles are not included, so their in-app WebView login/source pages and features that require those web bundles are unavailable in this preview. They can still be explored through the project's native clients where the public APIs respond. This is a developer preview, not a Play Store or feature-complete consumer release.
- **Not yet verified on a physical phone in this pass:** real-device touch/performance, remembered-password recovery and the full authenticated Bika flow were exercised only on the NAS emulator with logged-in test data, not on physical hardware. The clean x86_64 release APK was verified but not installed over the data-bearing development emulator; live checks used the development debug build.
- **History notes:** entries are stored only in app-private preferences on the device (latest 100 works, one row per source+work). Clear/remove affect only this local list; account sessions, source favourites and the reader's saved resume positions are not deleted. Earlier v0.10–v0.15.0 smoke-test records remain in [CHANGELOG.md](CHANGELOG.md).

<a id="faq"></a>

## FAQ · 常见问题

**我该下载哪个 APK？ / Which APK should I download?**
近几年主流手机选 `arm64-v8a`；老款 32 位手机选 `armeabi-v7a`；`x86_64` 只用于模拟器和开发测试。Most modern phones need `arm64-v8a`; older 32-bit devices need `armeabi-v7a`; `x86_64` is emulator-only.

**为什么公开预览只有约 6 MB？JMComic3 / Pixiv 登录页为什么用不了？ / Why is the clean preview about 6 MB and missing some web screens?**
clean preview 只由公开源码构建，不携带第三方网页 bundle，所以 JM/Pixiv 的 WebView 登录和依赖网页 bundle 的长尾功能不可用；原生搜索、详情、阅读器在公共接口可用时仍可工作。完整本地构建需要自备合法取得的网页资源，见 [docs/BUILDING.md](docs/BUILDING.md#prepare-the-web-sources)。The clean preview is built from public source only and intentionally bundles no third-party web assets; bring your own locally prepared bundles to build the full app.

**这是官方应用吗？ / Is this an official app?**
不是。三原色是非官方、非商业的个人爱好项目，与 Bika、JMComic3、Pixiv、Pixiv Viewer 及其维护者没有关联，也不获得背书。No affiliation or endorsement.

**我的账号或历史会被上传给作者吗？ / Does the author receive my account data or history?**
不会。没有三原色服务器；各来源账号保存在各自应用/WebView 的本地存储中，统一观看历史只保存在本机应用私有 `SharedPreferences`（最多 100 条），阅读进度按来源分别保存。There is no Sanyuanse-operated server.

**安装时提示签名不一致怎么办？ / Signature mismatch when installing?**
v0.9 及以后使用同一把发布签名密钥，可互相覆盖升级。更早的本地 debug 签名版（v0.8 及以前）签名不同：先卸载旧的三原色/合漫再安装，这会清除旧应用数据。Uninstall pre-v0.9 debug builds first.

**应用内更新首次开启“安装未知应用”后会怎样？ / What happens when Android restarts the app after granting unknown-apps permission?**
Android 8+ 首次开启“安装未知应用”时会杀掉并重启应用。从 v0.14.2 起，已下载和等待安装的状态会保存；返回应用（或重新打开）后如果权限已经允许，会自动继续调起系统安装器。若想手动安装，进入 设置 → 应用与关于 → 应用更新 点“安装”即可。开发测试版与正式发布版签名不同，不能互相覆盖；公开正式版之间可以直接升级。

**发现 bug 或有想法去哪说？ / Where should I report bugs or ideas?**
请到 [GitHub Issues](https://github.com/lsz5h/sanyuanse/issues) 提交：[问题反馈](https://github.com/lsz5h/sanyuanse/issues/new?template=bug_report.yml) / [功能建议](https://github.com/lsz5h/sanyuanse/issues/new?template=feature_request.yml)。App 内也可以从 **设置 → 应用与关于 → 反馈与支持** 打开同样的 Issue 表单，并点“复制诊断信息”获取版本、设备、系统、ABI 和当前线路（不含账号、Cookie、历史或内容）。提交前请先搜索是否已有相同问题，并写明应用版本（设置 → 应用与关于）、Android 版本/机型、涉及来源、复现步骤和预期/实际结果。提交需要 GitHub 账号。

**请勿在公开 Issue 中上传账号密码、Cookie/Token、露骨封面或标题、私人收藏/历史、第三方网页资源或签名文件**；作者不会通过私信索要账号或验证码。安全问题请通过 [GitHub 私密漏洞报告](https://github.com/lsz5h/sanyuanse/security/advisories/new) 提交，详见 [SECURITY.md](SECURITY.md)。For bugs or ideas, use the GitHub Issue forms and include version, Android/device, source, steps and expected/actual results. Redact tokens, cookies, private history and explicit content.

## Getting started

### Requirements

- JDK 21
- Android SDK with platform 37 and build-tools (see [docs/BUILDING.md](docs/BUILDING.md))
- Git; Gradle Wrapper is included
- Your own local web bundles for JMComic3 and Pixiv (not in Git)

### Build in short

```bash
git clone https://github.com/lsz5h/sanyuanse.git
cd sanyuanse

# Put the two web source bundles in app/src/main/assets/web/{jm,pixiv}
# (see docs/BUILDING.md; they are git-ignored on purpose)

./gradlew :app:assembleDebug
```

The debug APK is split by ABI under `app/build/outputs/apk/debug/`.

- [Detailed build and signing guide](docs/BUILDING.md)
- [Architecture notes](docs/ARCHITECTURE.md)
- [Contributing](CONTRIBUTING.md)
- [Roadmap](ROADMAP.md)

## Repository layout

```
app/                     Android application module (Compose UI + Sanyuanse additions)
core/                    Shared data, network, domain and UI modules from Bika
feature/                 Bika feature modules (reader, settings, comic detail, …)
sync/                    Bika synchronisation/work module
build-logic/             Gradle convention plugins (from Bika)
gradle/                  Version catalog and wrapper
docs/                    Architecture, build guide, screenshots/icon
scripts/                 Local asset preparation and repository hygiene checks
.github/                 Issue templates, PR template, compile-check workflow
```

## A note on security and accounts

- No account token, password, signing key, `local.properties` or personal machine path is committed to this repository.
- Signing material is supplied locally through Gradle properties or environment variables.
- Log in to Bika/JM/Pixiv through their respective apps inside Sanyuanse; Sanyuanse does not proxy credentials to its own server (there is no Sanyuanse server).
- Please do not post account tokens, cookies, or identifying screenshots in issues. Redact usernames and device information before sharing logs.

## Disclaimer

Sanyuanse is an **unofficial**, non-commercial personal hobby project. It is not affiliated with or endorsed by Bika, JMComic3, Pixiv, Pixiv Viewer, or their maintainers. All content belongs to its respective providers; use the app in accordance with the terms and laws that apply to you. No copyrighted content is hosted by this repository. Some upstream services are intended for adults — see the notice above.

## License

Sanyuanse’s modifications to Bika are released under **GNU GPL v3.0** (see [LICENSE](LICENSE)). Third-party components retain their own licenses; read [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) before redistributing builds or assets.

## Keywords / 搜索关键词

> 便于在其他地方找到本项目；不表示官方关联、授权或内容推荐。

**中文：** 三原色、Sanyuanse、Android 漫画阅读器、漫画浏览器、插画阅读器、多源阅读器、漫画聚合、统一搜索、原生阅读器、哔咔、Pica、BIKA、JMComic3、JMComic、Pixiv、Pixiv Viewer、Jetpack Compose、Material You、个人爱好项目、非官方、DeepSeek 人机协作。

**English:** Sanyuanse, 三原色, Android manga reader, comic reader, illustration viewer, multi-source reader, unified search, open-source hobby project, Kotlin, Jetpack Compose, Material You, Bika, Pica, JMComic3, Pixiv Viewer, AI-assisted development, DeepSeek Harness.
