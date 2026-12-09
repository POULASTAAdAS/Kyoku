package com.poulastaa.common.response

data class PageResponse<T>(
    val items: List<T>,
    val nextCursor: String? = null,
    val hasMore: Boolean = nextCursor != null,
)
