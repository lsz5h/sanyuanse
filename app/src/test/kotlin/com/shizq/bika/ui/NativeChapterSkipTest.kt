package com.shizq.bika.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NativeChapterSkipTest {
    private val chapters = listOf(
        NativeChapter(id = "1028670", order = 1, title = "第 1 话", pageCount = 18),
        NativeChapter(id = "1028671", order = 2, title = "第 2 话", pageCount = 16),
        NativeChapter(id = "1028672", order = 3, title = "第 3 话", pageCount = 16),
        NativeChapter(id = "1468886", order = 4, title = "第 4 话", pageCount = 11),
    )

    private fun next(
        order: Int,
        skipRead: Boolean,
        progress: Map<String, Int>,
        totals: Map<String, Int>,
        prefix: String = "jm:1028670",
    ): NativeChapter? = nextNativeChapterForReader(
        chapters = chapters,
        currentOrder = order,
        skipRead = skipRead,
        progressKeyFor = { "$prefix:${it.id}" },
        progressOf = { progress[it] ?: 0 },
        totalPagesOf = { totals[it] ?: 0 },
    )

    @Test
    fun nextChapterFollowsSeriesOrder() {
        assertEquals(2, next(order = 1, skipRead = false, progress = emptyMap(), totals = emptyMap())?.order)
    }

    @Test
    fun skipReadSkipsOnlyFullyReadNextChapter() {
        val next = next(
            order = 1,
            skipRead = true,
            progress = mapOf(
                "jm:1028670:1028671" to 16,
                "jm:1028670:1028672" to 4,
            ),
            totals = mapOf(
                "jm:1028670:1028671" to 16,
                "jm:1028670:1028672" to 16,
            ),
        )

        assertEquals(3, next?.order)
    }

    @Test
    fun skipReadDoesNotSkipChapterWithUnknownTotal() {
        val next = next(
            order = 1,
            skipRead = true,
            progress = mapOf(
                "jm:1028670:1028671" to 16,
                "jm:1028670:1028672" to 16,
            ),
            totals = mapOf("jm:1028670:1028672" to 16),
        )

        assertEquals(2, next?.order)
    }

    @Test
    fun skipReadReturnsNullAfterLastChapter() {
        assertNull(next(order = 4, skipRead = true, progress = emptyMap(), totals = emptyMap()))
    }

    @Test
    fun unknownCurrentOrderReturnsNull() {
        assertNull(next(order = 99, skipRead = false, progress = emptyMap(), totals = emptyMap()))
    }

    @Test
    fun pixivPrefixKeepsProgressIndependentFromJm() {
        val next = next(
            order = 1,
            skipRead = true,
            progress = mapOf("jm:1028670:1028671" to 16),
            totals = mapOf("jm:1028670:1028671" to 16),
            prefix = "pixiv:340649",
        )

        assertEquals(2, next?.order)
    }

    @Test
    fun unsortedChaptersUseOrderForNavigation() {
        val shuffled = listOf(
            NativeChapter(id = "b", order = 2, title = "B"),
            NativeChapter(id = "a", order = 1, title = "A"),
            NativeChapter(id = "c", order = 3, title = "C"),
        )
        val next = nextNativeChapterForReader(
            chapters = shuffled,
            currentOrder = 1,
            skipRead = false,
            progressKeyFor = { "k:${it.id}" },
            progressOf = { 0 },
            totalPagesOf = { 0 },
        )
        assertEquals("b", next?.id)
    }
}
