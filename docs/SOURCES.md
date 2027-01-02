# 资料来源与链接 · Sources & Links

更新：2026-12-27。这个页面把 Sanyuanse（三原色）的来源、参考项目和开发工具集中列出，方便用户、上游作者和后续维护者核对。

> **性质说明**：Sanyuanse 是一位学生利用课余时间制作的非商业个人爱好项目，使用 DeepSeek 通过 DeepSeek Harness 进行人机协作开发。它不是任何官方产品，也不代表上游项目的立场。
>
> **内容提示**：哔咔（BIKA/Pica）和 JMComic3/18comic 的上游服务面向成年人。下面列出网址是为了**来源归属与可追溯**，不是内容推荐；本仓库不托管、不生产、不销售任何此类内容。部分网站可能需要特定网络环境才能访问，域名也可能变化；请自行确认所在地法律和年龄要求。

## 1. 三个内容来源

| 来源 | 公开链接 | 本项目中的角色 / 实际使用内容 | 许可或权利状态 |
|---|---|---|---|
| **哔咔 BIKA / Pica** | GitHub：<https://github.com/shizq123/BIKA> · Releases：<https://github.com/shizq123/BIKA/releases> · 上游设置里链接的网页入口：<https://manhuabika.com/> · 上游 Wiki：<http://picawiki.xyz/> | **原生宿主和基础架构**。以官方仓库 tag `v1.11.28`、commit `a6fcf3b4bba8ca8567ab38f7458586b96ad8e038` 为基线；账号、阅读器、下载、DNS 分流等保留自 BIKA。 | 上游 README 和 LICENSE 为 **GPL-3.0**；BIKA 本身是第三方开源客户端，不是哔咔官方客户端。 |
| **JMComic3** | 网页入口（本机客户端 Web bundle 内出现）：<https://18comic.vip/> · 官方公开源码仓库：未找到可核实的官方仓库 | **本地准备好的第三方 Web 资源**：作者使用一份本地 JMComic3 2.0.26 客户端的资源及其 source map，去掉启动强制更新/广告后嵌入 WebView；原生搜索/详情/页还原基于同一 API 形态用 Kotlin 重新实现。 | 第三方专有/权利未明确的资源。**资源包、source map、字体、图片等均未纳入本 Git 仓库**；需要时由使用者自行合法准备。本项目不主张取得其源代码授权。 |
| **Pixiv Viewer** | GitHub：<https://github.com/asadahimeka/pixiv-viewer-app> · 固定参考提交：<https://github.com/asadahimeka/pixiv-viewer-app/commit/3ec50be7> · Releases：<https://github.com/asadahimeka/pixiv-viewer-app/releases> · 上游 Web 预览：<https://pixiv.pictures> | **Pixiv Web 客户端模块**：本机 APK 使用其 Web 发行包（Android 包装版本为 1.6；固定提交的 web 包版本为 `1.25.5`）。Sanyuanse 另写了原生搜索、详情和图片查看器。 | **MIT License**，Copyright (c) 2023 Yumine Sakura。固定提交 LICENSE 的原文保存在 [third_party/PixivViewer-LICENSE.txt](../third_party/PixivViewer-LICENSE.txt)。上游网页包/源码不包含在本仓库。 |
| **Pixiv 官方服务** | <https://www.pixiv.net/> | 只是上述第三方客户端所面向的官方内容平台；本项目不托管任何 Pixiv 内容。 | 服务条款与内容版权属于 Pixiv 及原权利人。 |

### 补充说明

- **BIKA 的上游归属**：BIKA README 将其描述为采用 Jetpack Compose/Material 3 重构的第三方「哔咔漫画（Pica Comic）」客户端，并说明接口基于公开客户端接口实现。BIKA 在自己的 README 中感谢了 `@SOCK-MAGIC`（阅读器功能）与 `@niuhuan`（体验优化）等贡献者；这些上游声明保留在其项目历史中。
- **Pixiv Viewer 的上游归属**：其 README 称其为 “Yet Another Pixiv Illustration & Novel Viewer”，技术栈包括 Vue、Capacitor、Tauri、Electron；README 还感谢了以下 API 项目。
- **JMComic3 生态里的第三方开源客户端（仅作背景参考，不是 Sanyuanse 的代码来源）**：
  - [niuhuan/jenny](https://github.com/niuhuan/jenny) — 跨平台 JMComic 浏览器；
  - [niuhuan/jasmine](https://github.com/niuhuan/jasmine) — 相关的跨平台漫画浏览器项目。
  
  本次 Sanyuanse 没有复制这两个项目的代码；JM 原生客户端的端点信息、签名与切片算法来自对上文本地 bundle/source map 的兼容实现。

## 2. API 与社区节点

| 项目/服务 | 链接 | 用途 | 备注 |
|---|---|---|---|
| **HibiAPI** | <https://github.com/mixmoe/HibiAPI> | Pixiv App API 的公开实现；Pixiv Viewer README 特别致谢该项目。 | GitHub 仓库标注 Apache-2.0；Sanyuanse 不包含其源码。 |
| HibiAPI 风格公共节点（例如 `api.cocomi.eu.org/api/pixiv` 等） | 端点列表可参见 `UnifiedSearchClients.kt` 中 `PixivSearchClient` 的候选节点，以及 Pixiv Viewer 上游配置 | 原生 Pixiv 搜索与详情，失败时按候选顺序尝试下一节点。 | 都是第三方/社区服务，可能存在限流、失效或变更，和 Sanyuanse 无隶属关系；本仓库没有运行任何 API 服务器。 |
| JM 主机与图片 CDN | 动态主机列表与图片地址来自本地 JM bundle 的接口，不在文档里硬编码全部域名 | 原生搜索、详情与阅读取图。 | 第三方服务，域名与可用性由上游控制。 |

### 搜索词库数据源（离线打包）

| 数据源 | 链接 | 用途 | 许可与说明 |
|---|---|---|---|
| **danbooru-zh-dict** | <https://github.com/wangjue520/danbooru-zh-dict> | 扩展词库 `assets/search_extra.json`：按 Danbooru 图数筛选标签、角色、作品、画师，共 2750 条，含中文译名/同义词和英日别名。 | 仓库声明 **MIT License**；上游 Danbooru 标签数据与译名的来源和许可需在再分发前进一步核对。完整上游数据不随仓库提交。 |
| **AniList** 公开 GraphQL 元数据 | <https://anilist.co> | 基础词库 `assets/search_aliases.json` 的热门动画/漫画标题和别名。 | 公开元数据按 AniList 自身条款使用；Sanyuanse 与 AniList 无隶属或背书关系。 |
| **bangumi-data** | <https://github.com/bangumi-data/bangumi-data> | 基础词库的中文/英文标题译名。 | **CC-BY-4.0**。 |

两份词库只保存标题、别名、规范标签和按来源的查询提示，不包含简介、图片、评分、用户数据或机器翻译；生成脚本为 `scripts/build_search_aliases.py` 和 `scripts/build_search_extra.py`。来源与许可说明也写入 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md) 以及各资产的 `sources` 元数据。

## 3. 设计与产品参考（只参考公开 README / 交互，不抄代码）

这些开源项目帮助确定了 Sanyuanse 的信息架构和体验方向，但**其源码没有复制进本仓库**：

| 项目 | 链接 | 参考点 |
|---|---|---|
| Kotatsu | <https://github.com/KotatsuApp/Kotatsu> | Material You、多源搜索/收藏/历史/下载的统一信息架构；README 列出的 GPL-3.0。 |
| Mihon（Tachiyomi 系） | <https://github.com/mihonapp/mihon> | library-first、各 Tab 自己保存状态/返回栈、扩展源的设计；Apache-2.0。 |
| Pix-EzViewer | <https://github.com/ultranity/Pix-EzViewer> | Pixiv 第三方客户端的 Material 主题、内容过滤、批量下载、历史/下载记录等产品想法；MIT。 |

## 4. 开发工具与 AI 协作

| 名称 | 链接 | 说明 |
|---|---|---|
| **DeepSeek** | 官网：<https://www.deepseek.com/> · GitHub 组织：<https://github.com/deepseek-ai> | 通过 DeepSeek Harness 使用 DeepSeek 驱动的编码智能体，参与实现、调试、测试、文档与图标制作。DeepSeek 不是本项目的权利人、出资方或官方背书方。 |
| Kotlin | <https://kotlinlang.org/> | 主要开发语言（包括 Sanyuanse 新增的搜索、详情、阅读器、设置等）。 |
| Android 平台 | <https://developer.android.com/> | Android SDK、Jetpack 组件。 |
| Jetpack Compose | <https://developer.android.com/jetpack/androidx/releases/compose> | 原生 UI 工具包。 |
| Material Design 3 | <https://m3.material.io/> | 界面风格与组件。 |
| Hilt | <https://dagger.dev/hilt/> | 依赖注入。 |
| Room | <https://developer.android.com/training/data-storage/room> | BIKA 的本地数据库。 |
| Ktor | <https://ktor.io/> | BIKA 的网络层。 |
| OkHttp | <https://square.github.io/okhttp/> | Sanyuanse 的 JM/Pixiv 原生请求、图片加载和上游 BIKA 网络基础之一。 |
| Coil | <https://coil-kt.github.io/coil/> | 图片加载。 |
| kotlinx.coroutines | <https://github.com/Kotlin/kotlinx.coroutines> | 并发与协程。 |
| kotlinx.serialization | <https://github.com/Kotlin/kotlinx.serialization> | JSON/模型序列化。 |
| Gradle | <https://gradle.org/> | 构建系统；版本以 `gradle/libs.versions.toml` 为准。 |

完整依赖列表和对应许可以其 Maven 构件与上游仓库为准；这里只列和项目说明有关的主要工具。

## 5. 本项目自身

- 公开仓库：<https://github.com/lsz5h/sanyuanse>。本项目新增/修改代码按 GPL-3.0 发布；上游许可见各节。仓库不包含第三方 Web bundle、APK、签名密钥或任何用户数据；需要本地准备 web 资源才能产出完整功能 APK。
- 当前源码快照版本：`v0.15.1-beta.1`；公开仓库：<https://github.com/lsz5h/sanyuanse>。桌面启动图标与启动页使用原创纯三色设计；应用内部恢复显示上游 Bika/JMComic3/Pixiv Viewer 图标以标识各来源，仅用于互通识别，不代表官方或获得背书。
- 许可：Sanyuanse 作者对 BIKA 的新增/修改代码按 **GPL-3.0** 发布，详见 [LICENSE](../LICENSE) 与 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)。
- 目前仓库**不包含**第三方 Web bundle、APK、签名密钥、账号 token 或任何用户数据。关于哪些内容不能随手转发，见 [README](../README.md) 和 [docs/BUILDING.md](BUILDING.md)。

## 6. 快速链接（方便复制）

**三个来源**

- BIKA GitHub：https://github.com/shizq123/BIKA
- BIKA Releases：https://github.com/shizq123/BIKA/releases
- 哔咔网页入口（上游源码链接）：https://manhuabika.com/
- 哔咔 Wiki（上游源码链接）：http://picawiki.xyz/
- Pixiv Viewer GitHub：https://github.com/asadahimeka/pixiv-viewer-app
- Pixiv Viewer 固定提交：https://github.com/asadahimeka/pixiv-viewer-app/commit/3ec50be7
- Pixiv Viewer Releases：https://github.com/asadahimeka/pixiv-viewer-app/releases
- Pixiv Viewer Web 预览：https://pixiv.pictures
- Pixiv 官方：https://www.pixiv.net/
- JMComic3/18comic 网页入口（bundle 内出现）：https://18comic.vip/
- HibiAPI：https://github.com/mixmoe/HibiAPI

**参考产品**

- Kotatsu：https://github.com/KotatsuApp/Kotatsu
- Mihon：https://github.com/mihonapp/mihon
- Pix-EzViewer：https://github.com/ultranity/Pix-EzViewer
- Jenny（JMComic 第三方客户端，仅参考）：https://github.com/niuhuan/jenny
- Jasmine（相关项目，仅参考）：https://github.com/niuhuan/jasmine

**AI 开发工具**

- DeepSeek：https://www.deepseek.com/
- DeepSeek GitHub：https://github.com/deepseek-ai
