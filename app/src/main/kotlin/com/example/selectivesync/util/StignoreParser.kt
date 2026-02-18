package com.example.selectivesync.util

object StignoreParser {

    // Characters that Syncthing glob patterns require escaping with backslash.
    private val CHARS_TO_ESCAPE = setOf('[', ']', '\\', '!', '*', '?', '{', '}')

    // Escape a raw folder name for use in a .stignore pattern.
    // "Dune [B0001]" -> "Dune \[B0001\]"
    fun escapeFolderName(rawName: String): String = buildString {
        for (ch in rawName) {
            if (ch in CHARS_TO_ESCAPE) append('\\')
            append(ch)
        }
    }

    // Unescape a pattern segment back to a raw folder name.
    // "Dune \[B0001\]" -> "Dune [B0001]"
    fun unescapeFolderName(pattern: String): String = buildString {
        var i = 0
        while (i < pattern.length) {
            if (pattern[i] == '\\' && i + 1 < pattern.length) {
                append(pattern[i + 1])
                i += 2
            } else {
                append(pattern[i])
                i++
            }
        }
    }

    // Returns the raw (unescaped) folder name if the line is a top-level whitelist entry,
    // or null if not a whitelist line.
    // Whitelist lines look like: !/escapedName/
    fun parseWhitelistEntry(line: String): String? {
        if (!line.startsWith("!/") || !line.endsWith("/")) return null
        val inner = line.removePrefix("!/").removeSuffix("/")
        // Skip nested paths (contain an unescaped slash)
        if (containsUnescapedSlash(inner)) return null
        return unescapeFolderName(inner)
    }

    private fun containsUnescapedSlash(s: String): Boolean {
        var i = 0
        while (i < s.length) {
            if (s[i] == '\\') { i += 2; continue }
            if (s[i] == '/') return true
            i++
        }
        return false
    }

    // Build a whitelist entry line for insertion: !/escapedName/
    fun buildWhitelistLine(rawFolderName: String): String =
        "!/${escapeFolderName(rawFolderName)}/"

    // Extract all whitelisted raw folder names from a list of ignore patterns.
    fun extractWhitelistedNames(patterns: List<String>): Set<String> =
        patterns.mapNotNull { parseWhitelistEntry(it) }.toSet()

    // Add a whitelist entry, inserting it before the first bare "*" catch-all line.
    // Returns a new list; does not mutate the input.
    fun addToWhitelist(patterns: List<String>, rawFolderName: String): List<String> {
        val newLine = buildWhitelistLine(rawFolderName)
        // Don't add duplicates
        if (patterns.any { parseWhitelistEntry(it) == rawFolderName }) return patterns

        val mutable = patterns.toMutableList()
        val catchAllIndex = mutable.indexOfFirst { it.trim() == "*" }
        if (catchAllIndex >= 0) {
            mutable.add(catchAllIndex, newLine)
        } else {
            // No catch-all found — add the catch-all and then the whitelist entry
            // (whitelist must come before catch-all or Syncthing will ignore it)
            mutable.add(0, newLine)
            mutable.add("*")
        }
        return mutable
    }

    // Remove a whitelist entry by raw folder name. Returns a new list.
    fun removeFromWhitelist(patterns: List<String>, rawFolderName: String): List<String> =
        patterns.filter { parseWhitelistEntry(it) != rawFolderName }

    // Initialize a fresh .stignore that ignores everything.
    // Call this if the current ignore list is empty or has no catch-all.
    fun buildDefaultIgnores(): List<String> = listOf("*")
}
