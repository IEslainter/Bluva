package com.eslainter.bluva.data

/**
 * Canonicalizes user-entered library paths so equivalent paths are grouped together.
 * Empty paths represent the library root. Parent segments resolve against the
 * preceding folder and cannot escape above the library root.
 */
object RigFolderPath {
    fun normalize(path: String): String {
        val segments = mutableListOf<String>()
        path.replace('\\', '/').split('/').forEach { raw ->
            when (val segment = raw.trim()) {
                "", "." -> Unit
                ".." -> if (segments.isNotEmpty()) segments.removeAt(segments.lastIndex)
                else -> segments.add(segment)
            }
        }
        return segments.joinToString("/")
    }
}
