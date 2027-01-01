package com.eslainter.bluva.data

/**
 * Canonicalizes user-entered library paths so equivalent paths are grouped together.
 * Empty paths represent the library root. Dot segments are discarded rather than
 * allowing confusing traversal-like folder names.
 */
object RigFolderPath {
    fun normalize(path: String): String {
        return path
            .replace('\\', '/')
            .split('/')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "." && it != ".." }
            .joinToString("/")
    }
}
