package com.comicmanager.ui.viewmodel

import androidx.annotation.StringRes
import com.comicmanager.R
import com.comicmanager.model.Comic

enum class SortMode(@StringRes val labelRes: Int) {
    TIME_DESC(R.string.sort_recent),
    TIME_ASC(R.string.sort_oldest),
    NAME_NUM_DESC(R.string.sort_number_desc),
    NAME_NUM_ASC(R.string.sort_number_asc)
}

internal fun sortShelfComics(
    comics: List<Comic>,
    mode: SortMode,
    manualOrder: List<Long> = emptyList(),
    recentJmId: Long? = null
): List<Comic> {
    val sorted = when (mode) {
        SortMode.TIME_DESC -> comics.sortedByDescending { it.createdAt }
        SortMode.TIME_ASC -> comics.sortedBy { it.createdAt }
        SortMode.NAME_NUM_DESC -> comics.sortedByDescending { parseNameNumber(it.name) }
        SortMode.NAME_NUM_ASC -> comics.sortedBy { parseNameNumber(it.name) }
    }
    // New books keep their slots in the chosen sort. Only reorder the slots of previously arranged books.
    val arranged = if (manualOrder.isEmpty()) sorted else {
        val comicsById = sorted.associateBy { it.id }
        val ranked = manualOrder.distinct().mapNotNull(comicsById::get)
        val rankedIds = ranked.mapTo(hashSetOf()) { it.id }
        val next = ranked.iterator()
        sorted.map { if (it.id in rankedIds) next.next() else it }
    }
    if (recentJmId == null) return arranged
    val recentIndex = arranged.indexOfFirst { it.id == recentJmId }
    if (recentIndex <= 0) return arranged
    return arranged.toMutableList().apply { add(0, removeAt(recentIndex)) }
}

internal fun moveShelfComic(
    currentOrder: List<Long>,
    sourceId: Long,
    destinationId: Long,
    visibleIds: Set<Long>? = null
): List<Long>? {
    if (sourceId == destinationId) return null
    val movable = if (visibleIds == null) currentOrder else currentOrder.filter { it in visibleIds }
    val sourceIndex = movable.indexOf(sourceId)
    val targetIndex = movable.indexOf(destinationId)
    if (sourceIndex == -1 || targetIndex == -1) return null
    val moved = movable.toMutableList().apply {
        removeAt(sourceIndex)
        add(targetIndex, sourceId)
    }
    if (visibleIds == null) return moved
    val next = moved.iterator()
    return currentOrder.map { if (it in visibleIds) next.next() else it }
}

internal fun updateRecentJmDownload(
    comics: List<Comic>,
    previouslySeenIds: Set<Long>?,
    recentJmId: Long?,
    liveIds: Set<Long>
): Long? {
    if (previouslySeenIds == null) return null
    val newestArrival = comics.asSequence()
        .filter { it.isJmDownload && it.id !in previouslySeenIds }
        .minWithOrNull(newestFirst)
    return newestArrival?.id ?: recentJmId?.takeIf { it in liveIds }
}

private val newestFirst = compareByDescending<Comic> { it.createdAt }.thenByDescending { it.id }

private fun parseNameNumber(name: String): Long =
    name.toLongOrNull() ?: name.filter { it.isDigit() }.toLongOrNull() ?: Long.MAX_VALUE
