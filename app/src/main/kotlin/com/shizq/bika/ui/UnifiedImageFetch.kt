package com.shizq.bika.ui

import android.graphics.BitmapFactory
import com.shizq.bika.core.network.plugin.BikaImageHosts
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.io.IOException

private const val UNIFIED_IMAGE_UA =
    "Mozilla/5.0 (Linux; Android 11) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
private const val UNIFIED_IMAGE_ACCEPT = "image/avif,image/webp,image/apng,image/*,*/*;q=0.8"

/**
 * Shared image fetch path for online readers and unified downloads. Bika uses
 * the same domain table and last-known-good memory as its Coil fallback; JM
 * uses the mirror table from its image-shunt setting. Other sources keep
 * their original URL only.
 */
internal object UnifiedImageFetch {
    fun fetch(url: String, referer: String = ""): ByteArray {
        val httpUrl = url.toHttpUrlOrNull() ?: throw IOException("图片地址无效")
        val candidates = candidatesFor(httpUrl)
        var lastError: IOException? = null
        for (candidate in candidates) {
            try {
                val started = System.nanoTime()
                val bytes = fetchOnce(candidate, referer)
                val elapsed = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
                BikaImageHosts.remember(candidate.host, elapsed)
                JmImageHosts.remember(candidate.host)
                return bytes
            } catch (e: PermanentImageException) {
                throw IOException(e.message ?: "图片请求失败", e)
            } catch (e: IOException) {
                lastError = e
                BikaImageHosts.forget(candidate.host)
                JmImageHosts.forget(candidate.host)
            }
        }
        throw lastError ?: IOException("图片下载失败")
    }

    private fun candidatesFor(url: HttpUrl): List<HttpUrl> {
        val host = url.host
        if (host in BikaImageHosts.managedHosts) {
            val orderedHosts = buildList {
                val best = BikaImageHosts.bestHost()
                if (!best.isNullOrBlank() && best != host) add(best)
                add(host)
                addAll(BikaImageHosts.orderedManagedHosts())
            }.distinct()
            return orderedHosts.map { hostName -> url.newBuilder().host(hostName).build() }
        }
        return JmImageHosts.candidatesFor(url)
    }

    private fun fetchOnce(url: HttpUrl, referer: String): ByteArray {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", UNIFIED_IMAGE_UA)
            .header("Accept", UNIFIED_IMAGE_ACCEPT)
            .get()
        if (referer.isNotBlank()) builder.header("Referer", referer)
        UnifiedImageHttp.client().newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                val code = response.code
                if (code == 404 || code >= 500) throw IOException("图片 HTTP $code")
                throw PermanentImageException("图片 HTTP $code")
            }
            val bytes = response.body.bytes()
            if (bytes.isEmpty()) throw IOException("图片为空")
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            if (options.outWidth <= 0 || options.outHeight <= 0) {
                throw IOException("图片格式不正确")
            }
            return bytes
        }
    }

    private class PermanentImageException(message: String) : IOException(message)
}
