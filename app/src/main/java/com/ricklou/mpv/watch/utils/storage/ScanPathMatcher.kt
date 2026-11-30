package com.ricklou.mpv.watch.utils.storage

import android.os.Environment
import java.io.File

/**
 * Single source of truth for whitelist / blacklist / hidden / .nomedia decisions.
 *
 * Two rules that were previously missing and caused real bugs:
 *  - Folder-list entries must match by path prefix, not by exact string equality.
 *    Whitelisting `/Movies` has to cover `/Movies/2024`, blacklisting `/Movies`
 *    has to cover its children as well.
 *  - Paths are compared after normalization (trailing slash, case, legacy
 *    `/sdcard` and `/storage/self/primary` aliases) so the same folder is not
 *    recognized twice under different spellings.
 */
object ScanPathMatcher {

    private val legacyAliases = listOf("/sdcard", "/mnt/sdcard", "/storage/self/primary")

    /** Normalizes a path so different spellings of the same folder compare equal. */
    fun normalize(path: String): String {
        var normalized = path.trim().replace('\\', '/')
        if (normalized.isEmpty()) return ""

        val primary = try {
            Environment.getExternalStorageDirectory()?.absolutePath
        } catch (_: Exception) {
            null
        }
        if (primary != null) {
            for (alias in legacyAliases) {
                when {
                    normalized.equals(alias, ignoreCase = true) -> {
                        normalized = primary
                        break
                    }
                    normalized.startsWith("$alias/", ignoreCase = true) -> {
                        normalized = primary + normalized.substring(alias.length)
                        break
                    }
                }
            }
        }

        while (normalized.length > 1 && normalized.endsWith("/")) {
            normalized = normalized.dropLast(1)
        }
        return normalized
    }

    /** True when [path] is [root] itself or lives inside it. */
    fun isSameOrUnder(path: String, root: String): Boolean {
        val normalizedPath = normalize(path)
        val normalizedRoot = normalize(root)
        if (normalizedPath.isEmpty() || normalizedRoot.isEmpty()) return false
        if (normalizedPath.equals(normalizedRoot, ignoreCase = true)) return true
        val prefix = if (normalizedRoot.endsWith("/")) normalizedRoot else "$normalizedRoot/"
        return normalizedPath.startsWith(prefix, ignoreCase = true)
    }

    fun matchesAny(path: String, roots: Set<String>): Boolean =
        roots.any { it.isNotBlank() && isSameOrUnder(path, it) }

    /**
     * True when the folder itself or any ancestor (up to the storage root)
     * carries a `.nomedia` marker. Checking only the current folder used to
     * leak videos from `.nomedia`-marked parents.
     */
    fun hasNomediaInAncestors(path: String): Boolean {
        var dir: File? = File(normalize(path))
        var depth = 0
        while (dir != null && depth < 16) {
            if (runCatching { File(dir, ".nomedia").exists() }.getOrDefault(false)) return true
            val parent = dir.parentFile ?: break
            if (parent.path == "/" || !parent.canRead()) break
            dir = parent
            depth++
        }
        return false
    }

    /**
     * Decides whether a folder may be scanned / shown / read.
     *
     * An enabled but empty whitelist means "nothing configured yet" and is
     * treated as no restriction; treating it as "block everything" used to
     * blank the entire folder list as soon as the switch was turned on.
     */
    fun passes(path: String, filter: FolderScanFilter?): Boolean {
        if (filter == null) return true
        val normalized = normalize(path)
        if (normalized.isEmpty()) return true

        val segments = normalized.split('/').filter { it.isNotBlank() }
        if (!filter.showHidden && segments.any { it.startsWith(".") }) return false

        if (!filter.includeNomedia && hasNomediaInAncestors(normalized)) return false

        if (filter.useBlacklist && filter.blacklist.isNotEmpty() && matchesAny(normalized, filter.blacklist)) {
            return false
        }

        if (filter.useWhitelist && filter.whitelist.isNotEmpty()) {
            // Allowed when the path is whitelisted, or when it is a container
            // (ancestor) of a whitelisted folder — otherwise the user could not
            // even navigate down to the whitelisted folder.
            val isWhitelisted = matchesAny(normalized, filter.whitelist)
            val isContainerOfWhitelist = filter.whitelist.any { isSameOrUnder(it, normalized) }
            if (!isWhitelisted && !isContainerOfWhitelist) return false
        }

        return true
    }

    /** Cache key fragment so any whitelist / blacklist edit invalidates caches. */
    fun cacheKeyPart(filter: FolderScanFilter?): String =
        filter?.let {
            val whitelist = if (it.useWhitelist) it.whitelist.map(::normalize).sorted().joinToString(",") else ""
            val blacklist = if (it.useBlacklist) it.blacklist.map(::normalize).sorted().joinToString(",") else ""
            "${it.showHidden}|${it.includeNomedia}|${it.useWhitelist}|$whitelist|${it.useBlacklist}|$blacklist"
        } ?: "nofilter"
}
