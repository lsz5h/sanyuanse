package com.shizq.bika.ui

/**
 * Shared chapter/series row for the native detail screen. Bika chapters,
 * JM series entries and Pixiv manga series entries all map to this shape.
 */
data class NativeChapter(
    val id: String,
    val order: Int,
    val title: String,
    val pageCount: Int? = null,
)

internal fun BikaUnifiedChapter.toNativeChapter(): NativeChapter = NativeChapter(
    id = id,
    order = order,
    title = title.ifBlank { "第 $order 话" },
)
