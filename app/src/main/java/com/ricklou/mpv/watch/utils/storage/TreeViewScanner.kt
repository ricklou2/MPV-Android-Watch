package com.ricklou.mpv.watch.utils.storage

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.util.Log
import com.ricklou.mpv.watch.R
import com.ricklou.mpv.watch.domain.media.model.Video
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Tree View Scanner - Optimized for tree/browser view
 * 
 * Includes parent folders and recursive counts
 * Used for directory navigation with hierarchical structure
 */
object TreeViewScanner {
    private const val TAG = "TreeViewScanner"
    
    // Smart cache with short TTL (30 seconds)
    private var cachedTreeViewData: Map<String, FolderData>? = null
    private var cachedTreeViewCacheKey: String? = null
    private var cacheTimestamp: Long = 0
    private const val CACHE_TTL_MS = 10_000L // 10 seconds for faster refresh
    
    /**
     * Clear cache (call when media library changes)
     */
    fun clearCache() {
        cachedTreeViewData = null
        cachedTreeViewCacheKey = null
        cacheTimestamp = 0
    }
    
    /**
     * Folder metadata with recursive counts
     */
    data class FolderData(
        val path: String,
        val name: String,
        val videoCount: Int,
        val totalSize: Long,
        val totalDuration: Long,
        val lastModified: Long,
        val hasSubfolders: Boolean = false
    )
    
    /**
     * Helper data class for video info during scanning
     */
    private data class VideoInfo(
        val size: Long,
        val duration: Long,
        val dateModified: Long
    )
    
    /**
     * Get direct child folders of a parent directory for tree view
     * Uses recursive counts with parent hierarchy
     */
    suspend fun getFoldersInDirectory(
        context: Context,
        parentPath: String,
        filter: FolderScanFilter? = null
    ): List<FolderData> = withContext(Dispatchers.IO) {
        val allFolders = getOrBuildTreeViewData(context, filter)
        
        // Filter for direct children only
        allFolders.values.filter { folder ->
            val parent = File(folder.path).parent
            parent == parentPath
        }.sortedBy { it.name.lowercase(Locale.getDefault()) }
    }
    
    /**
     * Get folder data with recursive counts for a specific path
     * Used for storage roots to show total video counts
     */
    suspend fun getFolderDataRecursive(
        context: Context,
        path: String,
        folderPath: String = path,
        filter: FolderScanFilter? = null,
    ): FolderData? = withContext(Dispatchers.IO) {
        val allFolders = getOrBuildTreeViewData(context, filter)
        
        // First try exact match
        allFolders[folderPath]?.let { return@withContext it }
        
        // If no exact match, aggregate from ALL descendants (not just immediate children)
        // This is needed for storage roots that don't have direct videos
        var totalCount = 0
        var totalSize = 0L
        var totalDuration = 0L
        var lastModified = 0L
        var hasSubfolders = false
        
        // Find all descendants (any folder that starts with this path)
        for ((path, data) in allFolders) {
            if (path.startsWith("$folderPath${File.separator}")) {
                // Check if this is a direct child (immediate subdirectory)
                val relativePath = path.substring(folderPath.length + 1)
                val isDirectChild = !relativePath.contains(File.separator)
                
                if (isDirectChild) {
                    // Direct child - its counts are already recursive, so just add them
                    totalCount += data.videoCount
                    totalSize += data.totalSize
                    totalDuration += data.totalDuration
                    if (data.lastModified > lastModified) {
                        lastModified = data.lastModified
                    }
                    hasSubfolders = true
                }
            }
        }
        
        if (totalCount > 0) {
            FolderData(
                path = folderPath,
                name = storageRootNames(context)[folderPath] ?: File(folderPath).name,
                videoCount = totalCount,
                totalSize = totalSize,
                totalDuration = totalDuration,
                lastModified = lastModified,
                hasSubfolders = hasSubfolders
            )
        } else {
            null
        }
    }
    
    /**
     * Get or build tree view data with smart caching
     */
    private suspend fun getOrBuildTreeViewData(
        context: Context,
        filter: FolderScanFilter? = null
    ): Map<String, FolderData> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()

        // Cache key includes the filter so toggling hidden / .nomedia /
        // whitelist settings invalidates the tree immediately.
        val cacheKey = ScanPathMatcher.cacheKeyPart(filter)
        
        // Return cached data if still valid
        cachedTreeViewData?.let { cached ->
            if (cacheKey == cachedTreeViewCacheKey && now - cacheTimestamp < CACHE_TTL_MS) {
                return@withContext cached
            }
        }
        
        // Build fresh data
        val data = buildTreeViewData(context, filter)
        
        // Update cache
        cachedTreeViewData = data
        cachedTreeViewCacheKey = cacheKey
        cacheTimestamp = now
        
        data
    }
    
    /**
     * Build tree view data (no caching)
     * Closed-source parity (user decision): pure filesystem scan, no MediaStore.
     * MediaStore never indexes .nomedia directories and some OEMs hide
     * dot-folders, so it cannot be the source of truth.
     */
    private suspend fun buildTreeViewData(
        context: Context,
        filter: FolderScanFilter? = null,
    ): Map<String, FolderData> = withContext(Dispatchers.IO) {
        val allFolders = mutableMapOf<String, FolderData>()

        // Friendly names for storage roots (avoids Tree nodes showing "0" / "emulated")
        val rootNames = storageRootNames(context)

        // Step 1: Scan primary storage via filesystem (bounded depth)
        try {
            val root = Environment.getExternalStorageDirectory()
            if (root.exists() && root.canRead()) {
                scanDirectoryRecursive(root, allFolders, maxDepth = 10, filter = filter, rootNames = rootNames)
            }
        } catch (_: Exception) {}

        // Step 2: Scan external volumes via filesystem (USB OTG, SD cards)
        scanExternalVolumes(context, allFolders, filter, rootNames)
        
        // Step 3: Build parent folder hierarchy
        buildParentHierarchy(allFolders, rootNames)
        
        allFolders
    }
    
    /**
     * Scan MediaStore for all videos and build folder map (recursive counts)
     */
    private fun scanExternalVolumes(
        context: Context,
        folders: MutableMap<String, FolderData>,
        filter: FolderScanFilter? = null,
        rootNames: Map<String, String> = emptyMap(),
    ) {
        try {
            val externalVolumes = StorageVolumeUtils.getExternalStorageVolumes(context)
            
            if (externalVolumes.isEmpty()) {
                return
            }
            
            for (volume in externalVolumes) {
                val volumePath = StorageVolumeUtils.getVolumePath(volume)
                if (volumePath == null) {
                    continue
                }
                
                val volumeDir = File(volumePath)
                if (!volumeDir.exists() || !volumeDir.canRead()) {
                    continue
                }
                
                scanDirectoryRecursive(volumeDir, folders, maxDepth = 20, filter = filter, rootNames = rootNames)
            }
        } catch (e: Exception) {
            Log.e(TAG, "External volume scan error", e)
        }
    }
    
    /**
     * Recursively scan directory for videos
     */
    private fun scanDirectoryRecursive(
        directory: File,
        folders: MutableMap<String, FolderData>,
        maxDepth: Int,
        currentDepth: Int = 0,
        filter: FolderScanFilter? = null,
        rootNames: Map<String, String> = emptyMap(),
    ) {
        if (currentDepth >= maxDepth) return
        if (!directory.exists() || !directory.canRead() || !directory.isDirectory) return
        
        try {
            val files = directory.listFiles() ?: return
            
            val videoFiles = mutableListOf<File>()
            val subdirectories = mutableListOf<File>()
            
            for (file in files) {
                try {
                    when {
                        file.isDirectory -> {
                            if (!FileFilterUtils.shouldSkipFolder(
                                  file,
                                  includeHidden = filter?.showHidden == true,
                                  includeNomedia = filter?.includeNomedia == true,
                                ) && ScanPathMatcher.passes(file.absolutePath, filter)) {
                                subdirectories.add(file)
                            }
                        }
                        file.isFile -> {
                            val extension = file.extension.lowercase(Locale.getDefault())
                            if (FileTypeUtils.VIDEO_EXTENSIONS.contains(extension)) {
                                videoFiles.add(file)
                            }
                        }
                    }
                } catch (e: SecurityException) {
                    continue
                }
            }
            
            // Closed-source parity: add the folder when it has videos OR
            // subdirectories, so empty / hidden / .nomedia folders still show
            // up in the directory tree (VLC behaves the same way).
            if (videoFiles.isNotEmpty() || subdirectories.isNotEmpty()) {
                val folderPath = directory.absolutePath
                
                // Skip if already from MediaStore
                if (!folders.containsKey(folderPath)) {
                    var totalSize = 0L
                    var lastModified = 0L
                    
                    for (video in videoFiles) {
                        totalSize += video.length()
                        val modified = video.lastModified()
                        if (modified > lastModified) {
                            lastModified = modified
                        }
                    }
                    
                    folders[folderPath] = FolderData(
                        path = folderPath,
                        name = rootNames[folderPath] ?: directory.name,
                        videoCount = videoFiles.size,
                        totalSize = totalSize,
                        totalDuration = 0L, // Duration not available from filesystem
                        lastModified = lastModified / 1000,
                        hasSubfolders = subdirectories.isNotEmpty()
                    )
                }
            }
            
            // Recurse into subdirectories
            for (subdir in subdirectories) {
                scanDirectoryRecursive(subdir, folders, maxDepth, currentDepth + 1, filter, rootNames)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error scanning: ${directory.absolutePath}", e)
        }
    }
    
    /**
     * Build parent folder hierarchy
     * Ensures intermediate folders (without direct videos) are included with correct recursive counts
     */
    private fun buildParentHierarchy(
        folders: MutableMap<String, FolderData>,
        rootNames: Map<String, String> = emptyMap(),
    ) {
        val rootPaths = rootNames.keys
        val allPaths = folders.keys.toSet()
        val parentsToAdd = mutableSetOf<String>()
        
        // Find all parent folders that need to be added
        for (folderPath in allPaths) {
            var currentPath = File(folderPath).parent
            while (currentPath != null) {
                if (currentPath == "/" || currentPath.length <= 1) break
                // Stop at paths that are not a storage root nor under one, so
                // fragments like "/storage" or "/storage/emulated" are never
                // created as tree nodes.
                if (rootPaths.isNotEmpty() && !isStorageRootOrUnder(currentPath, rootPaths)) break
                
                // Add parent even if it already exists - we'll recalculate its counts
                parentsToAdd.add(currentPath)
                currentPath = File(currentPath).parent
            }
        }
        
        // Process parents from deepest to shallowest to ensure correct aggregation
        val sortedParents = parentsToAdd.sortedByDescending { it.count { c -> c == File.separatorChar } }
        
        // Add/update parent folders with aggregated data
        for (parentPath in sortedParents) {
            var totalCount = 0
            var totalSize = 0L
            var totalDuration = 0L
            var lastModified = 0L
            var hasSubfolders = false
            
            // Aggregate from direct children only (their counts are already recursive)
            for ((folderPath, folderData) in folders) {
                val parent = File(folderPath).parent
                if (parent == parentPath) {
                    totalCount += folderData.videoCount
                    totalSize += folderData.totalSize
                    totalDuration += folderData.totalDuration
                    if (folderData.lastModified > lastModified) {
                        lastModified = folderData.lastModified
                    }
                    hasSubfolders = true
                }
            }
            
            if (totalCount > 0 || hasSubfolders) {
                folders[parentPath] = FolderData(
                    path = parentPath,
                    name = rootNames[parentPath] ?: File(parentPath).name,
                    videoCount = totalCount,
                    totalSize = totalSize,
                    totalDuration = totalDuration,
                    lastModified = lastModified,
                    hasSubfolders = hasSubfolders
                )
            }
        }
    }

    /** Map of storage-root absolute path -> user-facing name. */
    private fun storageRootNames(context: Context): Map<String, String> {
        val names = mutableMapOf<String, String>()
        val internalName = context.getString(R.string.storage_root_internal)
        try {
            Environment.getExternalStorageDirectory()?.absolutePath?.let { names[it] = internalName }
        } catch (_: Exception) {}
        try {
            StorageVolumeUtils.getExternalStorageVolumes(context).forEach { volume ->
                val path = StorageVolumeUtils.getVolumePath(volume) ?: return@forEach
                val description = runCatching { volume.getDescription(context) }.getOrNull()
                names[path] = description?.takeIf { it.isNotBlank() } ?: File(path).name
            }
        } catch (_: Exception) {}
        return names
    }

    private fun isStorageRootOrUnder(path: String, rootPaths: Set<String>): Boolean =
        rootPaths.any { root -> path == root || path.startsWith("$root${File.separator}") }
}
