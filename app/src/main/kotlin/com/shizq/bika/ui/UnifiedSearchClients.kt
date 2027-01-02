package com.shizq.bika.ui

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.TimeUnit
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

internal data class JmSearchPage(
    val items: List<UnifiedSearchItem>,
    val total: Int,
    val hasMore: Boolean = false,
)

internal data class PixivSearchPage(
    val items: List<UnifiedSearchItem>,
    val total: Int,
    val hasMore: Boolean = false,
)

internal data class JmDiscoverCategory(
    val name: String,
    val slug: String,
)

data class JmAlbumDetail(
    val id: String,
    val title: String,
    val authors: List<String>,
    val tags: List<String>,
    val description: String,
    val totalPhotos: Int,
    val seriesId: String? = null,
    val chapters: List<NativeChapter> = emptyList(),
    /** Cover built from the API host that just served this album response. */
    val coverUrl: String? = null,
)

data class JmPage(val page: Int, val url: String)

data class JmReadData(
    val id: String,
    val scrambleId: String,
    val title: String,
    val totalPage: Int,
    val pages: List<JmPage>,
)

data class PixivDetail(
    val id: String,
    val title: String,
    val author: String,
    val description: String,
    val coverUrl: String?,
    val tags: List<String>,
    val mediaKind: String?,
    val pageCount: Int,
    val pageUrls: List<String>,
    /** Full-size originals. Only requested when the user opts in. */
    val pageOriginalUrls: List<String> = emptyList(),
    /** Per-page smaller images used while/if the default master1200 image is slow. */
    val pageFallbackUrls: List<String> = emptyList(),
    val seriesId: String? = null,
    val seriesTitle: String? = null,
)

data class PixivChapter(
    val chapter: NativeChapter,
    val detail: PixivDetail,
)

private val searchJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

private fun JsonElement?.asText(): String? = this?.jsonPrimitive?.contentOrNull

private fun md5Hex(value: String): String {
    val digest = MessageDigest.getInstance("MD5").digest(value.toByteArray(StandardCharsets.UTF_8))
    return digest.joinToString("") { byte -> (byte.toInt() and 0xff).toString(16).padStart(2, '0') }
}

private fun aesEcbDecrypt(data: ByteArray, key: ByteArray): ByteArray {
    val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
    cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"))
    return cipher.doFinal(data)
}

private fun searchHttpClient(): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(6, TimeUnit.SECONDS)
    .readTimeout(10, TimeUnit.SECONDS)
    .writeTimeout(10, TimeUnit.SECONDS)
    .callTimeout(14, TimeUnit.SECONDS)
    .build()

/**
 * Native JMComic3 search client, derived from the bundled source's own API
 * calls. It performs the same request signing, host discovery and AES-ECB
 * response decoding as the web app, without a WebView.
 */
internal class JmSearchClient(
    private val http: OkHttpClient = searchHttpClient(),
) {
    private val pagesHostByAlbum = ConcurrentHashMap<String, String>()
    private val coverHttp = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .build()

    private fun elapsedMsSince(startedNanos: Long): Long =
        ((System.nanoTime() - startedNanos) / 1_000_000L).coerceAtLeast(1L)

    suspend fun search(query: String, page: Int = 1): JmSearchPage = withContext(Dispatchers.IO) {
        val hosts = try {
            cachedOrDiscoverHosts()
        } catch (_: Exception) {
            FALLBACK_HOSTS
        }
        var lastError: Exception? = null
        for (host in orderedHosts(hosts)) {
            val started = System.nanoTime()
            try {
                val result = searchOnHost(host, query, page)
                JmRouteHealth.recordSuccess(host, elapsedMsSince(started))
                return@withContext try {
                    attachCovers(result, host)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    result
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                JmRouteHealth.recordFailure(host)
                lastError = e
            }
        }
        JmRouteHealth.invalidateHosts()
        throw lastError ?: IOException("JM 搜索服务暂时不可用")
    }

    /**
     * Route latency probe used by the routing centre. It performs one real
     * signed search on the given host (not a cached DNS answer) and returns the
     * end-to-end milliseconds, or null when the line failed/timed out.
     */
    suspend fun measureLatency(host: String): Long? = withContext(Dispatchers.IO) {
        try {
            val started = System.nanoTime()
            searchOnHost(host, "test", 1)
            val elapsed = elapsedMsSince(started)
            JmRouteHealth.recordSuccess(host, elapsed)
            elapsed
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            JmRouteHealth.recordFailure(host)
            null
        }
    }

    suspend fun availableHosts(): List<String> = withContext(Dispatchers.IO) {
        try {
            cachedOrDiscoverHosts().distinct()
        } catch (_: Exception) {
            FALLBACK_HOSTS
        }
    }

    private fun orderedHosts(hosts: List<String>, avoidHost: String? = null): List<String> {
        val ranked = JmRouteHealth.ordered(hosts)
        val filtered = if (avoidHost != null && ranked.size > 1) {
            ranked.filterNot { it == avoidHost }.ifEmpty { ranked }
        } else {
            ranked
        }
        val preferred = UnifiedRouting.selectedJmHost
        return if (preferred != null && preferred != avoidHost) {
            listOf(preferred) + filtered.filterNot { it == preferred }
        } else {
            filtered
        }
    }

    suspend fun album(id: String): JmAlbumDetail = withContext(Dispatchers.IO) {
        var albumHost: String? = null
        val data = requestWithFallback("album", mapOf("id" to id)) { host -> albumHost = host }
        val detailId = data["id"].asText() ?: id
        val title = data["name"].asText()?.takeIf { it.isNotBlank() } ?: "未命名作品"
        val chapters = (data["series"] as? JsonArray).orEmpty().mapIndexedNotNull { index, element ->
            val obj = element as? JsonObject ?: return@mapIndexedNotNull null
            val chapterId = obj["id"].asText()?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            val order = obj["sort"].asText()?.toIntOrNull()?.takeIf { it > 0 } ?: (index + 1)
            val name = obj["name"].asText().orEmpty().trim()
            NativeChapter(
                id = chapterId,
                order = order,
                title = name.ifBlank { "第 $order 话" },
            )
        }.sortedBy { it.order }
        // The historical cover URL may point at an image CDN that has since
        // gone away. The album response just succeeded on albumHost, and the
        // JM API hosts also serve /media/albums, so rebuild the cover there.
        val coverUrl = albumHost?.let { rawHost ->
            val host = if (rawHost.startsWith("http")) {
                rawHost.trimEnd('/')
            } else {
                "https://${rawHost.trimEnd('/')}"
            }
            "$host/media/albums/${detailId}_3x4.jpg"
        }
        JmAlbumDetail(
            id = detailId,
            title = title,
            authors = (data["author"] as? JsonArray)
                ?.mapNotNull { it.asText()?.trim()?.takeIf(String::isNotEmpty) }
                ?.takeIf { it.isNotEmpty() }
                ?: listOfNotNull(data["author"].asText()?.takeIf { it.isNotBlank() }),
            tags = (data["tags"] as? JsonArray)
                ?.mapNotNull { it.asText()?.trim()?.takeIf(String::isNotEmpty) }
                .orEmpty(),
            description = data["description"].asText()?.trim().orEmpty(),
            totalPhotos = data["total_photos"].asText()?.toIntOrNull() ?: 0,
            seriesId = data["series_id"].asText()?.takeIf { it.isNotBlank() } ?: id,
            chapters = chapters,
            coverUrl = coverUrl,
        )
    }

    /** Native detail lookup that also resolves a cover for a work-code search card. */
    suspend fun codeItem(id: String): UnifiedSearchItem = withContext(Dispatchers.IO) {
        val detail = album(id)
        UnifiedSearchItem(
            source = UnifiedSource.JM,
            id = detail.id,
            title = detail.title,
            author = detail.authors.joinToString(" / ").ifBlank { "未知作者" },
            coverUrl = detail.coverUrl,
            tags = detail.tags,
            description = detail.description,
            mediaKind = "漫画",
        )
    }

    suspend fun pages(id: String, avoidHost: String? = null): JmReadData = withContext(Dispatchers.IO) {
        val data = requestWithFallback(
            "comic_read",
            mapOf("id" to id),
            avoidHost = avoidHost,
        ) { host -> pagesHostByAlbum[id] = host }
        val pageList = (data["images"] as? JsonArray).orEmpty().mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val url = obj["image"].asText()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val page = obj["page"].asText()?.toIntOrNull() ?: return@mapNotNull null
            JmPage(page = page, url = url)
        }.sortedBy { it.page }
        JmReadData(
            id = data["id"].asText() ?: id,
            scrambleId = data["scramble_id"].asText() ?: "0",
            title = data["name"].asText()?.takeIf { it.isNotBlank() } ?: "漫画",
            totalPage = data["total_page"].asText()?.toIntOrNull() ?: pageList.size,
            pages = pageList,
        )
    }

    /** Warms the JM image mirror table without blocking detail rendering. */
    suspend fun warmImageHosts() {
        withContext(Dispatchers.IO) {
            runCatching { loadCoverHosts() }
        }
    }

    fun lastPageHost(id: String): String? = pagesHostByAlbum[id]

    /**
     * JM search returns an empty `image` field. The original web client builds
     * covers from the configured image host plus album id/update_at, and lets
     * the user pick an image shunt. We resolve the current hosts from the app
     * settings endpoint and probe an actual cover before assigning URLs.
     */
    private fun attachCovers(page: JmSearchPage, apiHost: String? = null): JmSearchPage {
        if (page.items.isEmpty()) return page
        val hosts = loadCoverHosts()
        if (hosts.isEmpty()) return page
        val now = System.currentTimeMillis()
        val sample = page.items.firstOrNull { !it.coverVersion.isNullOrBlank() } ?: page.items.first()
        var selected = sharedCoverHost?.takeIf {
            now - sharedCoverHostAt < COVER_SELECTED_TTL_MS && it in hosts
        }
        if (selected == null) {
            selected = hosts.firstOrNull { coverHostWorks(it, sample) }
            if (selected != null) {
                synchronized(JmSearchClient::class.java) {
                    sharedCoverHost = selected
                    sharedCoverHostAt = now
                }
                JmImageHosts.rememberBaseUrl(selected)
            }
        }
        val fallbackHost = apiHost?.let { rawHost ->
            if (rawHost.startsWith("http://") || rawHost.startsWith("https://")) {
                rawHost.trimEnd('/')
            } else {
                "https://${rawHost.trimEnd('/')}"
            }
        }
        val host = selected ?: fallbackHost ?: hosts.firstOrNull() ?: return page
        Log.d("SanyuanseJmCover", "hosts=${hosts.size} selected=$host items=${page.items.size}")
        return page.copy(
            items = page.items.map { item ->
                if (item.coverVersion == null) {
                    item
                } else {
                    item.copy(coverUrl = coverUrlFor(host, item))
                }
            },
        )
    }

    private fun loadCoverHosts(): List<String> {
        val now = System.currentTimeMillis()
        val cached = sharedCoverHosts
        if (cached.isNotEmpty() && now - sharedCoverHostsAt < COVER_HOSTS_TTL_MS) return cached
        val first = try {
            requestWithFallback(
                "setting",
                mapOf("app_img_shunt" to "1", "t" to (now / 1000).toString()),
            )
        } catch (_: Exception) {
            return cached
        }
        val keys = (first["app_shunts"] as? JsonArray)
            ?.mapNotNull { (it as? JsonObject)?.get("key").asText()?.toIntOrNull() }
            ?.distinct()
            ?.ifEmpty { listOf(1, 2, 3, 4) }
            ?: listOf(1, 2, 3, 4)
        val hosts = mutableListOf<String>()
        fun addHost(raw: String?) {
            val normalized = raw?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() } ?: return
            val withScheme = if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
                normalized
            } else {
                "https://$normalized"
            }
            if (withScheme !in hosts) hosts.add(withScheme)
        }
        addHost(first["img_host"].asText())
        for (key in keys) {
            if (key == 1) continue
            try {
                val setting = requestWithFallback(
                    "setting",
                    mapOf("app_img_shunt" to key.toString(), "t" to (now / 1000).toString()),
                )
                addHost(setting["img_host"].asText())
            } catch (_: Exception) {
                // One broken image shunt must not discard the working hosts.
            }
        }
        if (hosts.isEmpty()) return cached
        val result = hosts.toList()
        Log.d("SanyuanseJmCover", "resolved hosts=$result")
        JmImageHosts.update(result)
        synchronized(JmSearchClient::class.java) {
            sharedCoverHosts = result
            sharedCoverHostsAt = now
            if (sharedCoverHost !in result) {
                sharedCoverHost = null
                sharedCoverHostAt = 0L
            }
        }
        return result
    }

    private fun coverHostWorks(host: String, sample: UnifiedSearchItem): Boolean {
        val request = Request.Builder()
            .url(coverUrlFor(host, sample))
            .header("User-Agent", MOBILE_UA)
            .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
            .get()
            .build()
        return try {
            coverHttp.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use false
                val type = response.header("Content-Type").orEmpty().lowercase()
                !type.startsWith("text/") && response.body.contentLength() != 0L
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun coverUrlFor(host: String, item: UnifiedSearchItem): String =
        "${host.trimEnd('/')}/media/albums/${item.id}_3x4.jpg?v=${item.coverVersion.orEmpty()}"

    private fun itemFromJson(obj: JsonObject): UnifiedSearchItem? {
        val id = obj["id"].asText()?.takeIf { it.isNotBlank() } ?: return null
        val title = obj["name"].asText()?.takeIf { it.isNotBlank() } ?: "未命名作品"
        val category = (obj["category"] as? JsonObject)?.get("title").asText()
        val subcategory = (obj["category_sub"] as? JsonObject)?.get("title").asText()
        val tags = (obj["tags"] as? JsonArray).orEmpty().mapNotNull { element ->
            (element as? JsonPrimitive)?.contentOrNull
                ?: (element as? JsonObject)?.let { tag ->
                    tag["name"].asText() ?: tag["title"].asText() ?: tag["tag"].asText()
                }
        }.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return UnifiedSearchItem(
            source = UnifiedSource.JM,
            id = id,
            title = title,
            author = obj["author"].asText()?.ifBlank { "未知作者" } ?: "未知作者",
            coverUrl = obj["image"].asText()?.takeIf { it.isNotBlank() },
            coverVersion = obj["update_at"].asText()?.takeIf { it.isNotBlank() },
            category = listOfNotNull(category, subcategory)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString(" · ")
                .takeIf { it.isNotBlank() },
            tags = tags,
            description = obj["description"].asText()?.takeIf { it.isNotBlank() },
        )
    }

    /** JM's home "random recommend" list, used by the native home feed. */
    suspend fun randomRecommend(): List<UnifiedSearchItem> = withContext(Dispatchers.IO) {
        var apiHost: String? = null
        val data = requestArrayWithFallback("random_recommend", emptyMap()) { host -> apiHost = host }
        val items = data.mapNotNull { (it as? JsonObject)?.let(::itemFromJson) }
        if (items.isEmpty()) return@withContext items
        try {
            attachCovers(JmSearchPage(items = items, total = items.size), apiHost).items
        } catch (_: Exception) {
            items
        }
    }

    /**
     * JM's category listing. The `slug` is the `c` parameter used by
     * `categories/filter`; the first "最新A漫" entry has an empty slug.
     */
    suspend fun categories(): List<JmDiscoverCategory> = withContext(Dispatchers.IO) {
        val data = requestWithFallback("categories", emptyMap())
        (data["categories"] as? JsonArray).orEmpty().mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val name = obj["name"].asText()?.trim().orEmpty()
            if (name.isEmpty()) return@mapNotNull null
            JmDiscoverCategory(
                name = name,
                slug = obj["slug"].asText()?.trim().orEmpty(),
            )
        }.distinctBy { it.slug to it.name }
    }

    /** The short list of tags JM shows above its category list. */
    suspend fun hotTags(): List<String> = withContext(Dispatchers.IO) {
        requestElementWithFallback("hot_tags", emptyMap()).jsonArray
            .mapNotNull { it.asText()?.trim()?.takeIf(String::isNotEmpty) }
            .distinct()
    }

    /**
     * Authenticated JM discovery list. `sort` maps to the source's `o`
     * parameter (`mp_w` weekly, `mv_m` monthly, `mv` all-time) and
     * `categorySlug` maps to `c`. An empty category slug means all works.
     */
    suspend fun discover(
        sort: String,
        categorySlug: String = "",
        page: Int = 1,
    ): List<UnifiedSearchItem> = withContext(Dispatchers.IO) {
        var apiHost: String? = null
        val data = requestWithFallback(
            "categories/filter",
            mapOf(
                "page" to page.toString(),
                "o" to sort,
                "c" to categorySlug,
            ),
        ) { host -> apiHost = host }
        val items = (data["content"] as? JsonArray).orEmpty().mapNotNull { element ->
            (element as? JsonObject)?.let(::itemFromJson)
        }
        if (items.isEmpty()) return@withContext items
        try {
            attachCovers(JmSearchPage(items = items, total = items.size), apiHost).items
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            items
        }
    }

    private fun requestWithFallback(
        endpoint: String,
        params: Map<String, String>,
        avoidHost: String? = null,
        onSuccessHost: ((String) -> Unit)? = null,
    ): JsonObject = requestElementWithFallback(endpoint, params, avoidHost, onSuccessHost).jsonObject

    private fun requestArrayWithFallback(
        endpoint: String,
        params: Map<String, String>,
        avoidHost: String? = null,
        onSuccessHost: ((String) -> Unit)? = null,
    ): JsonArray = requestElementWithFallback(endpoint, params, avoidHost, onSuccessHost).jsonArray

    private fun requestElementWithFallback(
        endpoint: String,
        params: Map<String, String>,
        avoidHost: String? = null,
        onSuccessHost: ((String) -> Unit)? = null,
    ): JsonElement {
        val hosts = try {
            cachedOrDiscoverHosts()
        } catch (_: Exception) {
            FALLBACK_HOSTS
        }
        var lastError: Exception? = null
        for (host in orderedHosts(hosts, avoidHost)) {
            val started = System.nanoTime()
            try {
                val result = requestElementOnHost(host, endpoint, params)
                JmRouteHealth.recordSuccess(host, elapsedMsSince(started))
                onSuccessHost?.invoke(host)
                return result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                JmRouteHealth.recordFailure(host)
                lastError = e
            }
        }
        if (avoidHost == null) JmRouteHealth.invalidateHosts()
        throw lastError ?: IOException("JM 服务暂时不可用")
    }

    private fun requestElementOnHost(host: String, endpoint: String, params: Map<String, String>): JsonElement {
        val time = System.currentTimeMillis() / 1000
        val tokenParam = "$time,$JM_VERSION"
        val token = md5Hex(time.toString() + JM_TOKEN)
        val query = params.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        val request = Request.Builder()
            .url("https://$host/$endpoint?$query")
            .header("Tokenparam", tokenParam)
            .header("Token", token)
            .header("User-Agent", MOBILE_UA)
            .get()
            .build()
        val raw = http.newCall(request).execute().use { response ->
            val body = response.body.string()
            if (!response.isSuccessful) throw IOException("JM HTTP ${response.code}")
            body
        }
        val root = searchJson.parseToJsonElement(raw).jsonObject
        val code = root["code"].asText()?.toIntOrNull()
        if (code != null && code != 200) throw IllegalStateException("JM 返回 code=$code")
        val encrypted = root["data"].asText() ?: throw IOException("JM 返回缺少 data")
        return searchJson.parseToJsonElement(decryptSearchResponse(encrypted, time))
    }

    private fun cachedOrDiscoverHosts(): List<String> {
        JmRouteHealth.cachedHosts()?.let { return it }
        for (url in HOST_LIST_URLS) {
            try {
                val request = Request.Builder().url(url).get().build()
                val encrypted = http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("host list HTTP ${response.code}")
                    response.body.string().trim()
                }
                if (encrypted.isEmpty()) continue
                val plain = decryptHostList(encrypted)
                val root = searchJson.parseToJsonElement(plain).jsonObject
                val servers = (root["Server"] as? JsonArray)
                    ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.trimEnd('/') }
                    ?.filter { it.isNotEmpty() }
                    .orEmpty()
                if (servers.isNotEmpty()) {
                    JmRouteHealth.updateHosts(servers)
                    return servers
                }
            } catch (e: Exception) {
            }
        }
        JmRouteHealth.updateHosts(FALLBACK_HOSTS)
        return FALLBACK_HOSTS
    }

    private fun decryptHostList(encrypted: String): String {
        // Web app: CryptoJS.AES.decrypt(text, Utf8.parse(md5("diosfjckwpqpdfjkvnqQjsik")), ECB)
        val key = md5Hex("diosfjckwpqpdfjkvnqQjsik").toByteArray(StandardCharsets.UTF_8)
        val plain = aesEcbDecrypt(Base64.getDecoder().decode(encrypted), key)
        return String(plain, StandardCharsets.UTF_8)
    }

    private fun searchOnHost(host: String, query: String, page: Int = 1): JmSearchPage {
        val time = System.currentTimeMillis() / 1000
        val tokenParam = "$time,$JM_VERSION"
        val token = md5Hex(time.toString() + JM_TOKEN)
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.toString())
        val safePage = page.coerceAtLeast(1)
        val url = "https://$host/search?search_query=$encoded&o=mr&page=$safePage"
        val request = Request.Builder()
            .url(url)
            .header("Tokenparam", tokenParam)
            .header("Token", token)
            .header("User-Agent", MOBILE_UA)
            .get()
            .build()
        val raw = http.newCall(request).execute().use { response ->
            val body = response.body.string()
            if (!response.isSuccessful) throw IOException("JM HTTP ${response.code}")
            body
        }
        val root = searchJson.parseToJsonElement(raw).jsonObject
        val code = root["code"].asText()?.toIntOrNull()
        if (code != null && code != 200) {
            throw IllegalStateException("JM 返回 code=$code")
        }
        val encrypted = root["data"].asText() ?: throw IOException("JM 返回缺少 data")
        val plain = decryptSearchResponse(encrypted, time)
        val data = searchJson.parseToJsonElement(plain).jsonObject
        val content = (data["content"] as? JsonArray).orEmpty()
        val items = content.mapNotNull { element ->
            (element as? JsonObject)?.let(::itemFromJson)
        }
        val total = data["total"].asText()?.toIntOrNull() ?: items.size
        // The JM search API currently returns up to 80 works per page.
        val hasMore = items.isNotEmpty() && safePage.toLong() * JM_SEARCH_PAGE_SIZE < total.toLong()
        return JmSearchPage(items = items, total = total, hasMore = hasMore)
    }

    private fun decryptSearchResponse(encrypted: String, time: Long): String {
        val ciphertext = try {
            Base64.getDecoder().decode(encrypted)
        } catch (e: IllegalArgumentException) {
            throw IOException("JM 返回的解码数据无效", e)
        }
        var last: Exception? = null
        for (secret in JM_RESPONSE_SECRETS) {
            try {
                val key = md5Hex(time.toString() + secret).toByteArray(StandardCharsets.UTF_8)
                val text = String(aesEcbDecrypt(ciphertext, key), StandardCharsets.UTF_8)
                searchJson.parseToJsonElement(text)
                return text
            } catch (e: Exception) {
                last = e
            }
        }
        throw IOException("JM 返回解密失败", last)
    }

    private companion object {
        const val JM_VERSION = "2.0.26"
        const val JM_TOKEN = "185Hcomic3PAPP7R"
        const val JM_SEARCH_PAGE_SIZE = 80
        const val COVER_HOSTS_TTL_MS = 10 * 60 * 1000L
        const val COVER_SELECTED_TTL_MS = 3 * 60 * 1000L
        const val MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 11) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
        val JM_RESPONSE_SECRETS = listOf("185Hcomic3PAPP7R", "18comicAPPContent")
        @Volatile
        var sharedCoverHosts: List<String> = emptyList()
        @Volatile
        var sharedCoverHostsAt: Long = 0L
        @Volatile
        var sharedCoverHost: String? = null
        @Volatile
        var sharedCoverHostAt: Long = 0L
        val FALLBACK_HOSTS = listOf(
            "www.cdnbtd.net",
            "www.cdnutc.cc",
            "www.cdngwc.net",
            "www.cdngwc.club",
        )
        val HOST_LIST_URLS = listOf(
            "https://rup4a04-c02.tos-cn-hongkong.bytepluses.com/newsvr-2025.txt",
            "https://rup4a04-c01.tos-ap-southeast-1.bytepluses.com/newsvr-2025.txt",
        )
    }
}

/**
 * Native Pixiv illustration search through the same public HibiAPI family that
 * the bundled viewer uses. Tries independent public nodes so one rate-limited
 * or unavailable node does not fail the source.
 */
internal class PixivSearchClient(
    private val http: OkHttpClient = searchHttpClient(),
) {
    private fun elapsedMsSince(startedNanos: Long): Long =
        ((System.nanoTime() - startedNanos) / 1_000_000L).coerceAtLeast(1L)

    suspend fun search(query: String, page: Int = 1): PixivSearchPage = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (base in orderedBases()) {
            val started = System.nanoTime()
            try {
                val result = searchOnBase(base, query, page)
                PixivRouteHealth.recordSuccess(base, elapsedMsSince(started))
                return@withContext result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PixivRouteHealth.recordFailure(base, cooldownMs = PixivRouteHealth.cooldownFor(e))
                lastError = e
            }
        }
        throw lastError ?: IOException("Pixiv 搜索服务暂时不可用")
    }

    /** One real search against a single HibiAPI node for the routing latency test. */
    suspend fun measureLatency(base: String): Long? = withContext(Dispatchers.IO) {
        try {
            val started = System.nanoTime()
            searchOnBase(base, "test", 1)
            val elapsed = elapsedMsSince(started)
            PixivRouteHealth.recordSuccess(base, elapsed)
            elapsed
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PixivRouteHealth.recordFailure(base, cooldownMs = PixivRouteHealth.cooldownFor(e))
            null
        }
    }

    /**
     * Pixiv ranking. Home uses the default daily mode; discovery can request
     * the other modes accepted by the public HibiAPI family.
     */
    suspend fun ranking(mode: String = "day"): List<UnifiedSearchItem> = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (base in orderedBases()) {
            val started = System.nanoTime()
            try {
                val result = rankingOnBase(base, mode)
                PixivRouteHealth.recordSuccess(base, elapsedMsSince(started))
                return@withContext result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PixivRouteHealth.recordFailure(base, cooldownMs = PixivRouteHealth.cooldownFor(e))
                lastError = e
            }
        }
        throw lastError ?: IOException("Pixiv 榜单服务暂时不可用")
    }

    /** Pixiv's current trending illustration tags, used by discovery. */
    suspend fun trendingTags(): List<String> = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (base in orderedBases()) {
            val started = System.nanoTime()
            try {
                val result = trendingTagsOnBase(base)
                PixivRouteHealth.recordSuccess(base, elapsedMsSince(started))
                return@withContext result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PixivRouteHealth.recordFailure(base, cooldownMs = PixivRouteHealth.cooldownFor(e))
                lastError = e
            }
        }
        throw lastError ?: IOException("Pixiv 热门标签暂时不可用")
    }

    fun availableBases(): List<String> = BASES

    private fun orderedBases(): List<String> {
        val ranked = PixivRouteHealth.ordered(BASES)
        val preferred = UnifiedRouting.selectedPixivBase
        return if (preferred != null) listOf(preferred) + ranked.filterNot { it == preferred } else ranked
    }

    suspend fun illustDetail(id: String): PixivDetail = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (base in orderedBases()) {
            val started = System.nanoTime()
            try {
                val result = detailOnBase(base, id)
                PixivRouteHealth.recordSuccess(base, elapsedMsSince(started))
                return@withContext result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PixivRouteHealth.recordFailure(base, cooldownMs = PixivRouteHealth.cooldownFor(e))
                lastError = e
            }
        }
        throw lastError ?: IOException("Pixiv 详情服务暂时不可用")
    }

    /** Native detail lookup for a work-code search card. */
    suspend fun codeItem(id: String): UnifiedSearchItem {
        val detail = illustDetail(id)
        return UnifiedSearchItem(
            source = UnifiedSource.PIXIV,
            id = detail.id,
            title = detail.title,
            author = detail.author,
            coverUrl = detail.coverUrl,
            tags = detail.tags,
            description = detail.description,
            mediaKind = detail.mediaKind,
        )
    }

    private fun detailOnBase(base: String, id: String): PixivDetail {
        val url = "${base.trimEnd('/')}/illust?id=${URLEncoder.encode(id, "UTF-8")}"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", MOBILE_UA)
            .header("Accept", "application/json")
            .get()
            .build()
        val raw = http.newCall(request).execute().use { response ->
            val body = response.body.string()
            if (!response.isSuccessful) {
                val detail = rawError(body)
                throw IOException("Pixiv HTTP ${response.code}${detail?.let { ": $it" } ?: ""}")
            }
            body
        }
        val root = searchJson.parseToJsonElement(raw).jsonObject
        root["error"]?.let { error ->
            val message = (error as? JsonObject)?.get("message").asText() ?: error.asText() ?: "unknown"
            throw IOException("Pixiv 节点限流/出错：$message")
        }
        val obj = root["illust"] as? JsonObject ?: throw IOException("Pixiv 详情返回格式异常")
        return parsePixivDetail(obj, id)
    }

    private fun parsePixivDetail(obj: JsonObject, fallbackId: String): PixivDetail {
        val urls = obj["image_urls"] as? JsonObject
        val cover = proxyPixivUrl(
            urls?.get("large").asText() ?: urls?.get("medium").asText() ?: urls?.get("square_medium").asText()
        )
        val pageUrls = mutableListOf<String>()
        val pageOriginalUrls = mutableListOf<String>()
        val pageFallbackUrls = mutableListOf<String>()
        (obj["meta_pages"] as? JsonArray)?.forEach { element ->
            val pageObj = element as? JsonObject ?: return@forEach
            val pageUrlsObj = pageObj["image_urls"] as? JsonObject ?: return@forEach
            val original = proxyPixivUrl(pageUrlsObj["original"].asText())
            val large = proxyPixivUrl(pageUrlsObj["large"].asText())
            val medium = proxyPixivUrl(pageUrlsObj["medium"].asText())
            val square = proxyPixivUrl(pageUrlsObj["square_medium"].asText())
            val display = large ?: medium ?: original
            if (display != null) {
                pageUrls.add(display)
                pageOriginalUrls.add(original ?: display)
                pageFallbackUrls.add(medium ?: square ?: display)
            }
        }
        if (pageUrls.isEmpty()) {
            val single = obj["meta_single_page"] as? JsonObject
            val original = proxyPixivUrl(single?.get("original_image_url").asText())
            val singleMedium = proxyPixivUrl(single?.get("medium_image_url").asText())
            val medium = proxyPixivUrl(urls?.get("medium").asText())
                ?: proxyPixivUrl(urls?.get("square_medium").asText())
            val display = cover ?: singleMedium ?: original
            if (display != null) {
                pageUrls.add(display)
                pageOriginalUrls.add(original ?: display)
                pageFallbackUrls.add(singleMedium ?: medium ?: display)
            }
        }
        val kind = when (obj["type"].asText()) {
            "manga" -> "漫画"
            "illust" -> "插画"
            else -> null
        }
        val author = (obj["user"] as? JsonObject)?.get("name").asText()?.takeIf { it.isNotBlank() } ?: "未知画师"
        val tags = (obj["tags"] as? JsonArray).orEmpty().mapNotNull { tag ->
            (tag as? JsonObject)?.get("name").asText() ?: tag.asText()
        }.filter { it.isNotBlank() }
        val description = obj["caption"].asText().orEmpty()
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()
        val series = obj["series"] as? JsonObject
        return PixivDetail(
            id = obj["id"].asText() ?: fallbackId,
            title = obj["title"].asText()?.takeIf { it.isNotBlank() } ?: "无题",
            author = author,
            description = description,
            coverUrl = cover,
            tags = tags,
            mediaKind = kind,
            pageCount = obj["page_count"].asText()?.toIntOrNull() ?: pageUrls.size,
            pageUrls = pageUrls,
            pageOriginalUrls = pageOriginalUrls,
            pageFallbackUrls = pageFallbackUrls,
            seriesId = series?.get("id").asText()?.takeIf { it.isNotBlank() },
            seriesTitle = series?.get("title").asText()?.takeIf { it.isNotBlank() },
        )
    }

    private fun proxyPixivUrl(raw: String?): String? {
        return raw?.takeIf { it.isNotBlank() }
            ?.replace("i.pximg.net", "i.pixiv.re")
            ?.replace("/-/", "/")
    }

    /**
     * Resolves every work in a Pixiv manga series. HibiAPI returns pages newest
     * first; chapters are exposed to the app in chronological order.
     */
    suspend fun illustSeries(seriesId: String): List<PixivChapter> = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (base in orderedBases()) {
            val started = System.nanoTime()
            try {
                val collected = mutableListOf<Pair<PixivDetail, String>>()
                var page = 1
                while (page <= 50) {
                    val (items, hasMore) = illustSeriesOnBase(base, seriesId, page)
                    if (items.isEmpty()) break
                    collected += items
                    if (!hasMore) break
                    page += 1
                }
                if (collected.isEmpty()) throw IOException("Pixiv 系列没有章节")
                val sorted = collected
                    .distinctBy { it.first.id }
                    .sortedWith(
                        compareBy({ it.second }, { it.first.id.toLongOrNull() ?: 0L }),
                    )
                PixivRouteHealth.recordSuccess(base, elapsedMsSince(started))
                return@withContext sorted.mapIndexed { index, pair ->
                    val detail = pair.first
                    PixivChapter(
                        chapter = NativeChapter(
                            id = detail.id,
                            order = index + 1,
                            title = detail.title.ifBlank { "第 ${index + 1} 话" },
                            pageCount = detail.pageCount,
                        ),
                        detail = detail,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PixivRouteHealth.recordFailure(base, cooldownMs = PixivRouteHealth.cooldownFor(e))
                lastError = e
            }
        }
        throw lastError ?: IOException("Pixiv 系列服务暂时不可用")
    }

    private fun illustSeriesOnBase(
        base: String,
        seriesId: String,
        page: Int,
    ): Pair<List<Pair<PixivDetail, String>>, Boolean> {
        val url = "${base.trimEnd('/')}/illust_series?id=${URLEncoder.encode(seriesId, "UTF-8")}&page=$page"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", MOBILE_UA)
            .header("Accept", "application/json")
            .get()
            .build()
        val raw = http.newCall(request).execute().use { response ->
            val body = response.body.string()
            if (!response.isSuccessful) {
                val detail = rawError(body)
                throw IOException("Pixiv HTTP ${response.code}${detail?.let { ": $it" } ?: ""}")
            }
            body
        }
        val root = searchJson.parseToJsonElement(raw).jsonObject
        root["error"]?.let { error ->
            val message = (error as? JsonObject)?.get("message").asText() ?: error.asText() ?: "unknown"
            throw IOException("Pixiv 系列节点限流/出错：$message")
        }
        val items = (root["illusts"] as? JsonArray).orEmpty().mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val id = obj["id"].asText()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            parsePixivDetail(obj, id) to obj["create_date"].asText().orEmpty()
        }
        val hasMore = !root["next_url"].asText().isNullOrBlank()
        return items to hasMore
    }

    private fun searchOnBase(base: String, query: String, page: Int = 1): PixivSearchPage {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.toString())
        val safePage = page.coerceAtLeast(1)
        val url = "${base.trimEnd('/')}/search?word=$encoded&page=$safePage" +
            "&search_target=partial_match_for_tags&sort=date_desc"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", MOBILE_UA)
            .header("Accept", "application/json")
            .get()
            .build()
        val raw = http.newCall(request).execute().use { response ->
            val body = response.body.string()
            if (!response.isSuccessful) {
                val detail = rawError(body)
                throw IOException("Pixiv HTTP ${response.code}${detail?.let { ": $it" } ?: ""}")
            }
            body
        }
        val root = searchJson.parseToJsonElement(raw).jsonObject
        root["error"]?.let { error ->
            val message = (error as? JsonObject)?.get("message").asText()
                ?: error.asText()
                ?: "unknown"
            throw IOException("Pixiv 节点限流/出错：$message")
        }
        val illusts = root["illusts"] as? JsonArray
            ?: throw IOException("Pixiv 返回格式异常")
        val hasMore = !root["next_url"].asText().isNullOrBlank() && illusts.isNotEmpty()
        val items = illusts.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val id = obj["id"].asText()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val title = obj["title"].asText()?.takeIf { it.isNotBlank() } ?: "无题"
            val user = obj["user"] as? JsonObject
            val author = user?.get("name").asText()?.takeIf { it.isNotBlank() } ?: "未知画师"
            val urls = obj["image_urls"] as? JsonObject
            val rawCover = urls?.get("large").asText()
                ?: urls?.get("medium").asText()
                ?: urls?.get("square_medium").asText()
            val cover = rawCover?.replace("i.pximg.net", "i.pixiv.re")?.replace("/-/", "/")
            val kind = when (obj["type"].asText()) {
                "manga" -> "漫画"
                "illust" -> "插画"
                else -> null
            }
            val restrict = obj["x_restrict"].asText()?.toIntOrNull() ?: 0
            val aiType = obj["illust_ai_type"].asText()?.toIntOrNull() ?: 0
            val tags = (obj["tags"] as? JsonArray).orEmpty().mapNotNull { tag ->
                (tag as? JsonObject)?.get("name").asText() ?: (tag as? JsonPrimitive)?.contentOrNull
            }.filter { it.isNotBlank() }
            UnifiedSearchItem(
                source = UnifiedSource.PIXIV,
                id = id,
                title = title,
                author = author,
                coverUrl = cover,
                mediaKind = kind,
                authorId = user?.get("id").asText(),
                isR18 = restrict == 1,
                isR18g = restrict == 2,
                isAiGenerated = aiType == 2,
                tags = tags,
            )
        }.filter(::allowedByPixivPreferences)
        // HibiAPI's public search response has no numeric grand total, only a
        // next_url cursor. total is therefore the size of this raw segment;
        // the UI labels Pixiv counts as "已加载" rather than claiming a total.
        return PixivSearchPage(items = items, total = items.size, hasMore = hasMore)
    }

    private fun rankingOnBase(base: String, mode: String): List<UnifiedSearchItem> {
        val url = "${base.trimEnd('/')}/rank?mode=${URLEncoder.encode(mode, "UTF-8")}&page=1"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", MOBILE_UA)
            .header("Accept", "application/json")
            .get()
            .build()
        val raw = http.newCall(request).execute().use { response ->
            val body = response.body.string()
            if (!response.isSuccessful) {
                val detail = rawError(body)
                throw IOException("Pixiv HTTP ${response.code}${detail?.let { ": $it" } ?: ""}")
            }
            body
        }
        val root = searchJson.parseToJsonElement(raw).jsonObject
        root["error"]?.let { error ->
            val message = (error as? JsonObject)?.get("message").asText()
                ?: error.asText()
                ?: "unknown"
            throw IOException("Pixiv 节点限流/出错：$message")
        }
        val illusts = (root["illusts"] as? JsonArray)
            ?: (root["contents"] as? JsonArray)
            ?: throw IOException("Pixiv 榜单返回格式异常")
        return illusts.mapNotNull { element -> pixivItem(element) }
            .filter(::allowedByPixivPreferences)
    }

    private fun trendingTagsOnBase(base: String): List<String> {
        val url = "${base.trimEnd('/')}/tags"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", MOBILE_UA)
            .header("Accept", "application/json")
            .get()
            .build()
        val raw = http.newCall(request).execute().use { response ->
            val body = response.body.string()
            if (!response.isSuccessful) {
                val detail = rawError(body)
                throw IOException("Pixiv HTTP ${response.code}${detail?.let { ": $it" } ?: ""}")
            }
            body
        }
        val root = searchJson.parseToJsonElement(raw).jsonObject
        root["error"]?.let { error ->
            val message = (error as? JsonObject)?.get("message").asText()
                ?: error.asText()
                ?: "unknown"
            throw IOException("Pixiv 节点限流/出错：$message")
        }
        return (root["trend_tags"] as? JsonArray).orEmpty().mapNotNull { element ->
            (element as? JsonObject)?.get("tag").asText()
                ?.trim()
                ?.takeIf(String::isNotEmpty)
        }.distinct()
    }

    private fun pixivItem(element: JsonElement): UnifiedSearchItem? {
        val obj = element as? JsonObject ?: return null
        val id = obj["id"].asText()?.takeIf { it.isNotBlank() } ?: return null
        val title = obj["title"].asText()?.takeIf { it.isNotBlank() } ?: "无题"
        val user = obj["user"] as? JsonObject
        val author = user?.get("name").asText()?.takeIf { it.isNotBlank() } ?: "未知画师"
        val urls = obj["image_urls"] as? JsonObject
        val rawCover = urls?.get("large").asText()
            ?: urls?.get("medium").asText()
            ?: urls?.get("square_medium").asText()
        val cover = rawCover?.replace("i.pximg.net", "i.pixiv.re")?.replace("/-/", "/")
        val kind = when (obj["type"].asText()) {
            "manga" -> "漫画"
            "illust" -> "插画"
            else -> null
        }
        val restrict = obj["x_restrict"].asText()?.toIntOrNull() ?: 0
        val aiType = obj["illust_ai_type"].asText()?.toIntOrNull() ?: 0
        val tags = (obj["tags"] as? JsonArray).orEmpty().mapNotNull { tag ->
            (tag as? JsonObject)?.get("name").asText() ?: (tag as? JsonPrimitive)?.contentOrNull
        }.filter { it.isNotBlank() }
        return UnifiedSearchItem(
            source = UnifiedSource.PIXIV,
            id = id,
            title = title,
            author = author,
            coverUrl = cover,
            mediaKind = kind,
            authorId = user?.get("id").asText(),
            isR18 = restrict == 1,
            isR18g = restrict == 2,
            isAiGenerated = aiType == 2,
            tags = tags,
        )
    }

    /**
     * Applies the same content preferences as Pixiv Viewer's PXV_CNT_SHOW,
     * PXV_B_TAGS and PXV_B_UIDS keys. Native results and the embedded viewer
     * therefore honour one shared set of filters.
     */
    private fun allowedByPixivPreferences(item: UnifiedSearchItem): Boolean {
        if (item.isR18 && !UnifiedRouting.pixivShowR18) return false
        if (item.isR18g && !UnifiedRouting.pixivShowR18g) return false
        if (item.isAiGenerated && !UnifiedRouting.pixivShowAi) return false
        val uid = item.authorId?.trim()
        if (!uid.isNullOrEmpty() && uid in UnifiedRouting.pixivBlockedUids) return false
        if (item.tags.any { it.trim().lowercase() in UnifiedRouting.pixivBlockedTags }) return false
        return true
    }

    private fun rawError(body: String): String? {
        return try {
            val obj = searchJson.parseToJsonElement(body).jsonObject
            val error = obj["error"]
            val message = (error as? JsonObject)?.get("message").asText() ?: error.asText()
            message?.take(80)
        } catch (_: Exception) {
            null
        }
    }

    private companion object {
        const val MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 11) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
        val BASES = listOf(
            "https://hibi-nx.fly.dev/api/pixiv",
            "https://api.cocomi.eu.org/api/pixiv",
            "https://hibiapi.cocomi.eu.org/api/pixiv",
            "https://hibiapi.fly.dev/api/pixiv",
            "https://hibiapi-alt.onrender.com/api/pixiv",
            "https://api.pxve.cc/api/pixiv",
        )
    }
}
