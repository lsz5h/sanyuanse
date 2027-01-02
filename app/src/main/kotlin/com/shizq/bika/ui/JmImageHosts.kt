package com.shizq.bika.ui

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Rotating image hosts for JM. `comic_read` URLs point at whichever CDN
 * mirror the answering API host is currently configured with; that hostname
 * can disappear while the same path and query still work on another mirror.
 * The mirror table comes from JM's own `setting` endpoint (the same source
 * the bundled web client uses for its image shunts).
 */
internal object JmImageHosts {
    @Volatile
    private var mirrors: List<String> = emptyList()

    @Volatile
    private var preferred: String? = null

    fun update(baseUrls: List<String>) {
        val hosts = baseUrls.mapNotNull { it.toHttpUrlOrNull()?.host }.distinct()
        if (hosts.isEmpty()) return
        mirrors = hosts
        if (preferred !in hosts) preferred = null
    }

    fun isJmImage(url: HttpUrl): Boolean {
        val path = url.encodedPath
        return path.startsWith("/media/photos/") || path.startsWith("/media/albums/")
    }

    fun candidatesFor(url: HttpUrl): List<HttpUrl> {
        if (mirrors.isEmpty() || !isJmImage(url)) return listOf(url)
        val hosts = buildList {
            preferred?.takeIf { it != url.host }?.let(::add)
            add(url.host)
            addAll(mirrors)
        }.distinct()
        return hosts.map { url.newBuilder().host(it).build() }
    }

    /** A second host for a cover URL whose original host may have expired. */
    fun coverFallbackUrl(rawUrl: String?): String? {
        val url = rawUrl?.trim()?.toHttpUrlOrNull() ?: return null
        if (!url.encodedPath.startsWith("/media/albums/")) return null
        val host = preferred?.takeIf { it != url.host }
            ?: mirrors.firstOrNull { it != url.host }
            ?: return null
        return url.newBuilder().host(host).build().toString()
    }

    fun remember(host: String) {
        if (host in mirrors) preferred = host
    }

    fun rememberBaseUrl(baseUrl: String) {
        remember(baseUrl.toHttpUrlOrNull()?.host ?: return)
    }

    fun forget(host: String) {
        if (preferred == host) preferred = null
    }

    internal fun reset() {
        mirrors = emptyList()
        preferred = null
    }
}
