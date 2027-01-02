package com.shizq.bika.ui

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class JmImageHostsTest {
    @Before
    fun reset() {
        JmImageHosts.reset()
    }

    @Test
    fun knownMirrorsAreUsedForJmPhotos() {
        JmImageHosts.update(listOf("https://m1.example", "https://m2.example"))
        val original = "https://dead.example/media/photos/1028672/00001.webp?t=123".toHttpUrl()
        val candidates = JmImageHosts.candidatesFor(original)

        assertEquals(
            listOf("dead.example", "m1.example", "m2.example"),
            candidates.map { it.host },
        )
        val mirrored = candidates.first { it.host == "m1.example" }
        assertEquals("/media/photos/1028672/00001.webp", mirrored.encodedPath)
        assertEquals("t=123", mirrored.encodedQuery)
    }

    @Test
    fun preferredMirrorComesFirst() {
        JmImageHosts.update(listOf("https://m1.example", "https://m2.example"))
        JmImageHosts.remember("m2.example")
        val original = "https://dead.example/media/photos/1028672/00001.webp".toHttpUrl()

        assertEquals(
            listOf("m2.example", "dead.example", "m1.example"),
            JmImageHosts.candidatesFor(original).map { it.host },
        )
    }

    @Test
    fun nonJmUrlsAreUntouched() {
        JmImageHosts.update(listOf("https://m1.example"))
        val original = "https://dead.example/media/other/foo.jpg".toHttpUrl()

        assertEquals(listOf(original), JmImageHosts.candidatesFor(original))
    }

    @Test
    fun coverFallbackUsesAnotherMirrorAndKeepsPathQuery() {
        JmImageHosts.update(listOf("https://m1.example", "https://m2.example"))
        JmImageHosts.remember("m2.example")

        val fallback = JmImageHosts.coverFallbackUrl(
            "https://dead.example/media/albums/1028670_3x4.jpg?refresh=1",
        )?.toHttpUrl()

        assertEquals("m2.example", fallback?.host)
        assertEquals("/media/albums/1028670_3x4.jpg", fallback?.encodedPath)
        assertEquals("refresh=1", fallback?.encodedQuery)
    }

    @Test
    fun coverFallbackAvoidsTheSameHostAsThePrimary() {
        JmImageHosts.update(listOf("https://m1.example", "https://m2.example"))
        JmImageHosts.remember("m1.example")

        val fallback = JmImageHosts.coverFallbackUrl(
            "https://m1.example/media/albums/1028670_3x4.jpg",
        )?.toHttpUrl()

        assertEquals("m2.example", fallback?.host)
        assertEquals(null, JmImageHosts.coverFallbackUrl("https://m1.example/media/photos/1.webp"))
    }
}
