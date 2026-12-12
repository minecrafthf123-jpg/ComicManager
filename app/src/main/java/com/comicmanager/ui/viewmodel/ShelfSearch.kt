package com.comicmanager.ui.viewmodel

import com.comicmanager.model.Comic
import com.comicmanager.util.JmIdParser

private val jmIdQuery = Regex("""(?:JM[\s_#：:\-]*)?([0-9]+)""", RegexOption.IGNORE_CASE)
private val closingBrackets = mapOf('[' to ']', '【' to '】', '(' to ')', '（' to '）')

internal fun List<Comic>.matchingShelfQuery(query: String): List<Comic> {
    val term = query.trim()
    if (term.isEmpty()) return this

    val idTerm = if (term.length >= 2 && closingBrackets[term.first()] == term.last()) {
        term.substring(1, term.lastIndex).trim()
    } else {
        term
    }
    val jmId = JmIdParser.normalize(jmIdQuery.matchEntire(idTerm)?.groupValues?.get(1))
    return filter { comic ->
        comic.name.contains(term, ignoreCase = true) ||
            (jmId != null && JmIdParser.normalize(comic.jmId) == jmId)
    }
}
