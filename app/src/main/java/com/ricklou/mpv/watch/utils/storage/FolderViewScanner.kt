package com.ricklou.mpv.watch.utils.storage

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.ricklou.mpv.watch.domain.media.model.Video
import com.ricklou.mpv.watch.domain.media.model.VideoFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Folder View Scanner - Optimized for folder list view
 * 
 * Only shows folders with immediate video children (not recursive)
 * Fast scanning using MediaStore + filesystem fallback
 */
object FolderViewScanner {
    private const val TAG = "FolderViewScanner"
    
    // Smart cache with short TTL (10 seconds)
    private var cachedFolderList: List<VideoFolder>? = null
    private var cachedCacheKey: String? = null
    private var cacheTimestamp: Long = 0
    private const val CACHE_TTL_MS = 10_000L // 10 seconds for faster refresh
    
    /**
     * Clear cache (call when media library changes)
     */
    fun clearCache() {
        cachedFolderList = null
        cacheTimestamp = 0
    }
    
    /**
     * Folder metadata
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
     * Get all video folders for folder list view
     * Only shows folders with immediate video children (not recursive)
     */
    suspend fun getAllVideoFolders(
      context: Context,
      filter: FolderScanFilter? = null,
    ): List<VideoFolder> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        
        // Cache key includes the filter so toggling hidden/.nomedia/whitelist
        // settings invalidates the cache immediately.
        val cacheKey = ScanPathMatcher.cacheKeyPart(filter)
        cachedFolderList?.let { cached ->
            if (cacheKey == cachedCacheKey && now - cacheTimestamp < CACHE_TTL_MS) {
                return@withContext cached
            }
        }
        
        // Build fresh data
        val allFolders = mutableMapOf<String, FolderData>()
        
        // Closed-source parity (user decision): do NOT rely on MediaStore —
        // MediaStore excludes .nomedia folders at the system level and some
        // OEMs hide dot-folders too. List the filesystem directly instead.
        scanAllStorageRoots(context, allFolders, filter)
        
        // Convert to VideoFolder list
        val result = allFolders.values
            .filter { data -> passesScanFilter(data.path, filter) }
            .map { data ->
            VideoFolder(
                bucketId = data.path,
                name = data.name,
                path = data.path,
                videoCount = data.videoCount,
                totalSize = data.totalSize,
                totalDuration = data.totalDuration,
                lastModified = data.lastModified
            )
        }.sortedBy { it.name.lowercase(Locale.getDefault()) }
        
        // Update cache
        cachedFolderList = result
        cachedCacheKey = cacheKey
        cacheTimestamp = now
        
        result
    }
    
    /**
     * Scan MediaStore for all videos and build folder map (immediate children only)
     */
    private fun scanMediaStoreImmediateChildren(
        context: Context,
        folders: MutableMap<String, FolderData>
    ) {
        val projection = arrayOf(
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATE_MODIFIED
        )
        
        try {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                null
            )?.use { cursor ->
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                
                // Collect videos by folder
                val videosByFolder = mutableMapOf<String, MutableList<VideoInfo>>()
                
                while (cursor.moveToNext()) {
                    val videoPath = cursor.getString(dataColumn)
                    val file = File(videoPath)
                    
                    if (!file.exists()) continue
                    
                    val folderPath = file.parent ?: continue
                    val size = cursor.getLong(sizeColumn)
                    val duration = cursor.getLong(durationColumn)
                    val dateModified = cursor.getLong(dateColumn)
                    
                    videosByFolder.getOrPut(folderPath) { mutableListOf() }.add(
                        VideoInfo(size, duration, dateModified)
                    )
                }
                
                // Build folder data - only count immediate children videos
                for ((folderPath, videos) in videosByFolder) {
                    var totalSize = 0L
                    var totalDuration = 0L
                    var lastModified = 0L
                    
                    for (video in videos) {
                        totalSize += video.size
                        totalDuration += video.duration
                        if (video.dateModified > lastModified) {
                            lastModified = video.dateModified
                        }
                    }
                    
                    // Check if this folder has subfolders with videos
                    val hasSubfolders = videosByFolder.keys.any { otherPath ->
                        otherPath != folderPath && 
                        otherPath.startsWith("$folderPath${File.separator}") &&
                        File(otherPath).parent == folderPath
                    }
                    
                    folders[folderPath] = FolderData(
                        path = folderPath,
                        name = File(folderPath).name,
                        videoCount = videos.size,
                        totalSize = totalSize,
                        totalDuration = totalDuration,
                        lastModified = lastModified,
                        hasSubfolders = hasSubfolders
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "MediaStore scan error", e)
        }
    }
    
    /**
     * Scan external volumes (USB OTG, SD cards) via filesystem
     */
    /**
     * MediaStore never returns media under .nomedia directories (system-level
     * exclusion). When the user enables "include .nomedia folders", walk the
     * storage roots on the filesystem (bounded depth) to recover them.
     */
    private fun scanAllStorageRoots(
        context: Context,
        folders: MutableMap<String, FolderData>,
        filter: FolderScanFilter?,
    ) {
        try {
            val roots = mutableListOf<String>()
            try {
                roots.add(Environment.getExternalStorageDirectory().absolutePath)
            } catch (_: Exception) {}
            for (volume in StorageVolumeUtils.getExternalStorageVolumes(context)) {
                StorageVolumeUtils.getVolumePath(volume)?.let { roots.add(it) }
            }
            for (root in roots.distinct()) {
                val rootDir = java.io.File(root)
                if (!rootDir.exists() || !rootDir.canRead()) continue
                scanDirectoryRecursive(rootDir, folders, maxDepth = 10, filter = filter)
            }
        } catch (e: Exception) {
            Log.e(TAG, "filesystem scan error", e)
        }
    }

    private fun scanExternalVolumes(
        context: Context,
        folders: MutableMap<String, FolderData>,
        filter: FolderScanFilter? = null,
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
                
                scanDirectoryRecursive(volumeDir, folders, maxDepth = 20, filter = filter)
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
                                ) && passesScanFilter(file.absolutePath, filter)) {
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
            
            // Add folder if it has videos
            if (videoFiles.isNotEmpty()) {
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
                        name = directory.name,
                        videoCount = videoFiles.size,
                        totalSize = totalSize,
                        totalDuration = 0L, // Duration not available from filesystem
                        lastModified = lastModified / 1000,
                        hasSubfolders = subdirectories.isNotEmpty()
                    )
                }
            }
            
            // Recurse into subdirectories (MUST keep passing the filter: without
            // it, every subfolder is treated as "don't include hidden/.nomedia"
            // and Movies/.nomedia-type folders silently disappear).
            for (subdir in subdirectories) {
                scanDirectoryRecursive(subdir, folders, maxDepth, currentDepth + 1, filter)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error scanning: ${directory.absolutePath}", e)
        }
    }
}


/** Scan filtering options: hidden / .nomedia / whitelist / blacklist. */
data class FolderScanFilter(
  val showHidden: Boolean,
  val includeNomedia: Boolean,
  val useWhitelist: Boolean,
  val whitelist: Set<String>,
  val useBlacklist: Boolean = false,
  val blacklist: Set<String> = emptySet(),
)

/**
 * Returns true when a folder path passes the configured scan filter.
 * Delegates to [ScanPathMatcher] so whitelist / blacklist entries match by
 * prefix (a whitelisted parent covers its children) and `.nomedia` is checked
 * along the whole ancestor chain.
 */
internal fun passesScanFilter(path: String, filter: FolderScanFilter?): Boolean =
  ScanPathMatcher.passes(path, filter)
