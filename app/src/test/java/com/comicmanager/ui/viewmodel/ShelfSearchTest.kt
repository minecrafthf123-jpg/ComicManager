package com.comicmanager.ui.viewmodel

import com.comicmanager.model.Comic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfSearchTest {
    private val imported = comic("旧版导入标题", jmId = " 0123456 ")
    private val similarId = comic("Another title", jmId = "1234567")
    private val numericTitle = comic("Chapter 123456")
    private val shelf = listOf(similarId, imported, numericTitle)

    @Test
    fun linkedComicWithADifferentLocalTitleCanBeFoundByJmId() {
        for (query in listOf("jm123456", " JM #00123456 ", "【jm：123456】", "(123456)", "[JM-123456]")) {
            assertEquals(query, listOf(imported), shelf.matchingShelfQuery(query))
        }
    }

    @Test
    fun bareNumbersMatchExactIdsAndPartialTitlesInShelfOrder() {
        assertEquals(listOf(imported, numericTitle), shelf.matchingShelfQuery("123456"))
        assertEquals(listOf(similarId), shelf.matchingShelfQuery("1234567"))
    }

    @Test
    fun titleSearchIsCaseInsensitiveAndTrimsWhitespace() {
        assertEquals(listOf(numericTitle), shelf.matchingShelfQuery(" CHAPTER "))
        assertEquals(listOf(imported), shelf.matchingShelfQuery("导入标题"))
        assertEquals(shelf, shelf.matchingShelfQuery("  "))
    }

    @Test
    fun partialOrMalformedIdsDoNotMatchLinkedComics() {
        for (query in listOf("jm12345", "jm123456 extra", "[jm123456", "jm0", "jm99999999999999999999")) {
            assertTrue(query, shelf.matchingShelfQuery(query).isEmpty())
        }
    }

    private fun comic(name: String, jmId: String = "") = Comic(
        name = name,
        coverPath = "",
        directoryPath = "",
        pageCount = 1,
        jmId = jmId
    )
}
