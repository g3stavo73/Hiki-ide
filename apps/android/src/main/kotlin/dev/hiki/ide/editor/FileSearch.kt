package dev.hiki.ide.editor

/** Ranked file lookup for the quick-open dialog. */
object FileSearch {

    fun rank(query: String, files: List<String>, limit: Int = 30): List<String> {
        if (query.isBlank()) {
            return files.take(limit)
        }
        return files
            .mapNotNull { path -> score(query, path)?.let { path to it } }
            .sortedWith(compareBy<Pair<String, Int>> { it.second }.thenBy { it.first.length })
            .take(limit)
            .map { it.first }
    }

    /** Greedy subsequence score; lower is better, null when [query] does not match. */
    private fun score(query: String, path: String): Int? {
        val needle = query.lowercase()
        val haystack = path.lowercase()
        var index = 0
        var firstMatch = -1
        var gaps = 0
        for (character in needle) {
            val found = haystack.indexOf(character, index)
            if (found < 0) {
                return null
            }
            if (firstMatch < 0) {
                firstMatch = found
            } else {
                gaps += found - index
            }
            index = found + 1
        }
        val fileNameBonus = if (haystack.substringAfterLast('/').contains(needle)) 0 else 40
        return firstMatch + gaps + fileNameBonus
    }
}
