package com.shizq.bika.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BikaChapterFallbackTest {
    @Test
    fun realChaptersAreKeptWhenAvailable() {
        val real = listOf(
            BikaUnifiedChapter(id = "a", order = 1, title = "第一话", updatedAt = ""),
        )

        assertEquals(real, bikaChaptersOrFallback(real, episodeCount = 5))
    }

    @Test
    fun failedChapterLoadFallsBackToEpisodeCount() {
        val chapters = bikaChaptersOrFallback(chapters = null, episodeCount = 3)

        assertEquals(listOf(1, 2, 3), chapters.map { it.order })
        assertEquals("第 1 话", chapters.first().title)
        assertEquals("fallback-3", chapters.last().id)
    }

    @Test
    fun emptyChapterListWithKnownCountUsesTheSameFallback() {
        val chapters = bikaChaptersOrFallback(chapters = emptyList(), episodeCount = 2)

        assertEquals(2, chapters.size)
    }

    @Test
    fun zeroEpisodeCountStaysEmpty() {
        assertTrue(bikaChaptersOrFallback(chapters = null, episodeCount = 0).isEmpty())
    }
}
