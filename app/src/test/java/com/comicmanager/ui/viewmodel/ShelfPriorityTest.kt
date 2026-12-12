package com.comicmanager.ui.viewmodel

import com.comicmanager.model.Comic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShelfPriorityTest {
    @Test
    fun existingDownloadsUseTheSameSortAsLocalComics() {
        val books = listOf(
            comic("1", createdAt = 400),
            comic("20", createdAt = 200, isJmDownload = true),
            comic("100", createdAt = 300),
            comic("60", createdAt = 100, isJmDownload = true),
            comic("30", createdAt = 500, isJmDownload = true),
            comic("5", createdAt = 50)
        )

        fun titles(mode: SortMode) = sortShelfComics(books, mode).map { it.name }

        assertEquals(listOf("30", "1", "100", "20", "60", "5"), titles(SortMode.TIME_DESC))
        assertEquals(listOf("5", "60", "20", "100", "1", "30"), titles(SortMode.TIME_ASC))
        assertEquals(listOf("100", "60", "30", "20", "5", "1"), titles(SortMode.NAME_NUM_DESC))
        assertEquals(listOf("1", "5", "20", "30", "60", "100"), titles(SortMode.NAME_NUM_ASC))
    }

    @Test
    fun onlyNewDownloadsArePlacedAheadOfTheSelectedSort() {
        val existing = listOf(comic("10", 100), comic("20", 200, isJmDownload = true))
        val knownIds = existing.map { it.id }.toSet()
        assertNull(updateRecentJmDownload(existing, null, null, knownIds))
        val newDownload = comic("30", 400, isJmDownload = true)
        val newLocal = comic("40", 500)
        val books = existing + newDownload + newLocal
        val liveIds = books.map { it.id }.toSet()
        val recentId = updateRecentJmDownload(books, knownIds, null, liveIds)
        assertEquals(30L, recentId)
        assertEquals(
            listOf(30L, 10L, 20L, 40L),
            sortShelfComics(books, SortMode.NAME_NUM_ASC, recentJmId = recentId).map { it.id }
        )
        assertEquals(listOf(10L, 20L, 30L, 40L), sortShelfComics(books, SortMode.NAME_NUM_ASC).map { it.id })

        val later = books + comic("50", 600, isJmDownload = true)
        val latest = updateRecentJmDownload(later, liveIds, recentId, liveIds + 50L)
        assertEquals(
            listOf(50L, 10L, 20L, 30L, 40L),
            sortShelfComics(later, SortMode.NAME_NUM_ASC, recentJmId = latest).map { it.id }
        )
    }

    @Test
    fun manualOrderPersistsInEverySortAndNewLocalBooksKeepTheirSortedSlots() {
        val arrivals = listOf(
            comic("10", 100, isJmDownload = true),
            comic("20", 200),
            comic("30", 300, isJmDownload = true),
            comic("25", 250),
            comic("40", 500)
        )
        val saved = listOf(10L, 99L, 30L, 20L)

        assertEquals(listOf(40L, 10L, 25L, 30L, 20L), sortShelfComics(arrivals, SortMode.TIME_DESC, saved).map { it.id })
        assertEquals(listOf(10L, 30L, 25L, 20L, 40L), sortShelfComics(arrivals, SortMode.TIME_ASC, saved).map { it.id })
        assertEquals(listOf(40L, 10L, 25L, 30L, 20L), sortShelfComics(arrivals, SortMode.NAME_NUM_DESC, saved).map { it.id })
        assertEquals(listOf(10L, 30L, 25L, 20L, 40L), sortShelfComics(arrivals, SortMode.NAME_NUM_ASC, saved).map { it.id })
    }

    @Test
    fun aNewJmDownloadStartsAtTopButCanBeMovedToAnyPosition() {
        val books = listOf(comic("10", 100), comic("20", 200, isJmDownload = true), comic("30", 300, isJmDownload = true))
        val initial = sortShelfComics(books, SortMode.TIME_ASC, listOf(20L, 10L), recentJmId = 30L).map { it.id }
        assertEquals(listOf(30L, 20L, 10L), initial)
        val moved = requireNotNull(moveShelfComic(initial, 30L, 10L))
        assertEquals(listOf(20L, 10L, 30L), sortShelfComics(books, SortMode.TIME_ASC, moved).map { it.id })
        assertNull(moveShelfComic(initial, 30L, 99L))
    }

    @Test
    fun movingFilteredResultsKeepsHiddenBooksInTheirExactSlots() {
        val order = listOf(1L, 2L, 3L, 4L, 5L, 6L)
        val visible = setOf(1L, 4L, 6L)
        assertEquals(listOf(4L, 2L, 3L, 6L, 5L, 1L), moveShelfComic(order, 1L, 6L, visible))
        assertEquals(listOf(6L, 2L, 3L, 1L, 5L, 4L), moveShelfComic(order, 6L, 1L, visible))
        assertNull(moveShelfComic(order, 2L, 6L, visible))
        assertNull(moveShelfComic(order, 1L, 2L, visible))
    }

    private fun comic(name: String, createdAt: Long, isJmDownload: Boolean = false) = Comic(
        id = name.toLong(),
        name = name,
        coverPath = "",
        directoryPath = "",
        pageCount = 1,
        createdAt = createdAt,
        isJmDownload = isJmDownload
    )
}
