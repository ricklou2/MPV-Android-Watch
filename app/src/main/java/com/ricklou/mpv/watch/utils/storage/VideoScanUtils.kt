package com.ricklou.mpv.watch.utils.storage

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import android.provider.MediaStore
import android.util.Log
import com.ricklou.mpv.watch.domain.media.model.Video
import com.ricklou.mpv.watch.utils.media.MediaInfoOps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.log10
import kotlin.math.pow

/**
 * Video Scanning Utilities
 * Handles video file scanning and metadata extraction
 */
object VideoScanUtils {
    private const val TAG = "VideoScanUtils"
    
    /**
     * Video metadata extracted from files
     */
    data class VideoMetadata(
        val duration: Long,
        val mimeType: String,
        val width: Int = 0,
        val height: Int = 0,
    )
    
    /**
     * Get all videos in a specific folder
     * MediaStore first, filesystem fallback for external devices
     */
    suspend fun getVideosInFolder(
        context: Context,
        folderPath: String,
        filter: FolderScanFilter? = null
    ): List<Video> = withContext(Dispatchers.IO) {
        val videosMap = mutableMapOf<String, Video>()
        
        // Closed-source parity (user decision): list the filesystem directly.
        // MediaStore never indexes .nomedia directories and some OEMs hide
        // dot-folders, so it cannot be the source of truth.
        val folder = File(folderPath)
        // Whitelist / blacklist are enforced here too, so a folder excluded by
        // the filter cannot leak its videos into the list or the player.
        if (folder.exists() && folder.canRead() && folder.isDirectory &&
            ScanPathMatcher.passes(folderPath, filter)
        ) {
            // .nomedia is checked along the ancestor chain inside ScanPathMatcher.
            scanVideosFromFileSystem(context, folder, videosMap, filter)
        }
        
        videosMap.values.sortedBy { it.displayName.lowercase(Locale.getDefault()) }
    }
    
    /**
     * Scan videos from MediaStore
     */
    private fun scanVideosFromMediaStore(
        context: Context,
        folderPath: String,
        videosMap: MutableMap<String, Video>
    ) {
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT
        )
        
        val selection = "${MediaStore.Video.Media.DATA} LIKE ?"
        val selectionArgs = arrayOf("$folderPath/%")
        
        try {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${MediaStore.Video.Media.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val dateModifiedColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val mimeTypeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val widthColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                
                while (cursor.moveToNext()) {
                    val path = cursor.getString(dataColumn)
                    val file = File(path)
                    
                    // Only direct children
                    if (file.parent != folderPath) continue
                    if (!file.exists()) continue
                    
                    val id = cursor.getLong(idColumn)
                    val displayName = cursor.getString(nameColumn)
                    val title = file.nameWithoutExtension
                    val size = cursor.getLong(sizeColumn)
                    val duration = cursor.getLong(durationColumn)
                    val dateModified = cursor.getLong(dateModifiedColumn)
                    val dateAdded = cursor.getLong(dateAddedColumn)
                    val mimeType = cursor.getString(mimeTypeColumn) ?: "video/*"
                    val width = cursor.getInt(widthColumn)
                    val height = cursor.getInt(heightColumn)
                    
                    val uri = Uri.withAppendedPath(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id.toString()
                    )
                    
                    videosMap[path] = Video(
                        id = id,
                        title = title,
                        displayName = displayName,
                        path = path,
                        uri = uri,
                        duration = duration,
                        durationFormatted = formatDuration(duration),
                        size = size,
                        sizeFormatted = formatFileSize(size),
                        dateModified = dateModified,
                        dateAdded = dateAdded,
                        mimeType = mimeType,
                        bucketId = folderPath,
                        bucketDisplayName = File(folderPath).name,
                        width = width,
                        height = height,
                        fps = 0f,
                        resolution = formatResolution(width, height),
                        hasEmbeddedSubtitles = false,
                        subtitleCodec = ""
                    )
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "MediaStore video scan error", e)
        }
    }
    
    /**
     * Scan videos from filesystem (fallback)
     */
    private fun scanVideosFromFileSystem(
        context: Context,
        folder: File,
        videosMap: MutableMap<String, Video>,
        filter: FolderScanFilter? = null,
    ) {
        try {
            val files = folder.listFiles() ?: return
            
            for (file in files) {
                try {
                    if (!file.isFile) continue
                    
                    // Dot-files are hidden videos: only list them when the
                    // "include hidden files" switch is on (closed-source parity).
                    if (file.name.startsWith(".") && filter?.showHidden != true) continue
                    
                    val extension = file.extension.lowercase(Locale.getDefault())
                    if (!FileTypeUtils.VIDEO_EXTENSIONS.contains(extension)) continue
                    
                    val path = file.absolutePath
                    if (videosMap.containsKey(path)) continue
                    
                    val uri = Uri.fromFile(file)
                    val displayName = file.name
                    val title = file.nameWithoutExtension
                    val size = file.length()
                    val dateModified = file.lastModified() / 1000
                    
                    // Extract metadata
                    val metadata = extractVideoMetadata(context, file)
                    
                    videosMap[path] = Video(
                        id = path.hashCode().toLong(),
                        title = title,
                        displayName = displayName,
                        path = path,
                        uri = uri,
                        duration = metadata.duration,
                        durationFormatted = formatDuration(metadata.duration),
                        size = size,
                        sizeFormatted = formatFileSize(size),
                        dateModified = dateModified,
                        dateAdded = dateModified,
                        mimeType = metadata.mimeType,
                        bucketId = folder.absolutePath,
                        bucketDisplayName = folder.name,
                        width = metadata.width,
                        height = metadata.height,
                        fps = 0f,
                        resolution = formatResolution(metadata.width, metadata.height),
                        hasEmbeddedSubtitles = false,
                        subtitleCodec = ""
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Error processing file: ${file.absolutePath}", e)
                    continue
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Filesystem video scan error", e)
        }
    }
    
    /**
     * Extracts video metadata using MediaInfo library
     */
    fun extractVideoMetadata(
        context: Context,
        file: File,
    ): VideoMetadata {
        var duration = 0L
        var mimeType = "video/*"
        var width = 0
        var height = 0
        
        try {
            val uri = Uri.fromFile(file)
            val result = runBlocking {
                MediaInfoOps.extractBasicMetadata(context, uri, file.name)
            }
            
            result.onSuccess { metadata ->
                duration = metadata.durationMs
                width = metadata.width
                height = metadata.height
                mimeType = FileTypeUtils.getMimeTypeFromExtension(file.extension.lowercase())
            }.onFailure { e ->
                Log.w(TAG, "Could not extract metadata for ${file.absolutePath}, using fallback", e)
                mimeType = FileTypeUtils.getMimeTypeFromExtension(file.extension.lowercase())
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not extract metadata for ${file.absolutePath}, using fallback", e)
            mimeType = FileTypeUtils.getMimeTypeFromExtension(file.extension.lowercase())
        }
        
        return VideoMetadata(duration, mimeType, width, height)
    }
    
    // Formatting utilities
    
    private fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0) return "0s"
        
        val seconds = durationMs / 1000
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        
        return when {
            hours > 0 -> String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, secs)
            minutes > 0 -> String.format(Locale.getDefault(), "%d:%02d", minutes, secs)
            else -> "${secs}s"
        }
    }
    
    private fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()
        return String.format(
            Locale.getDefault(),
            "%.1f %s",
            bytes / 1024.0.pow(digitGroups.toDouble()),
            units[digitGroups]
        )
    }
    
    private fun formatResolution(width: Int, height: Int): String {
        if (width <= 0 || height <= 0) return "--"
        
        return when {
            width >= 7680 || height >= 4320 -> "4320p"
            width >= 3840 || height >= 2160 -> "2160p"
            width >= 2560 || height >= 1440 -> "1440p"
            width >= 1920 || height >= 1080 -> "1080p"
            width >= 1280 || height >= 720 -> "720p"
            width >= 854 || height >= 480 -> "480p"
            width >= 640 || height >= 360 -> "360p"
            width >= 426 || height >= 240 -> "240p"
            else -> "${height}p"
        }
    }
}

/**
 * File Type Utilities
 * Handles file type detection
 */
object FileTypeUtils {

  // Video file extensions
    val VIDEO_EXTENSIONS = setOf(
        "mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "m4v", "3gp", "3g2",
        "mpg", "mpeg", "m2v", "ogv", "ts", "mts", "m2ts", "vob", "divx", "xvid",
        "f4v", "rm", "rmvb", "asf"
    )

  /**
     * Checks if a file is a video based on extension
     */
    fun isVideoFile(file: File): Boolean {
        val extension = file.extension.lowercase(Locale.getDefault())
        return VIDEO_EXTENSIONS.contains(extension)
    }

  /**
     * Gets MIME type from file extension
     */
    fun getMimeTypeFromExtension(extension: String): String =
        when (extension.lowercase()) {
            "mp4" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "avi" -> "video/x-msvideo"
            "mov" -> "video/quicktime"
            "webm" -> "video/webm"
            "flv" -> "video/x-flv"
            "wmv" -> "video/x-ms-wmv"
            "m4v" -> "video/x-m4v"
            "3gp" -> "video/3gpp"
            "mpg", "mpeg" -> "video/mpeg"
            else -> "video/*"
        }
}

/**
 * File Filter Utilities
 * Handles file and folder filtering logic
 */
object FileFilterUtils {
    private const val TAG = "FileFilterUtils"

    /**
     * Checks if a folder contains a .nomedia file
     */
    fun hasNoMediaFile(folder: File): Boolean {
        if (!folder.isDirectory || !folder.canRead()) {
            return false
        }

        return try {
            val noMediaFile = File(folder, ".nomedia")
            noMediaFile.exists()
        } catch (e: Exception) {
            Log.w(TAG, "Error checking for .nomedia file in: ${folder.absolutePath}", e)
            false
        }
    }

    /**
     * Checks if a folder should be skipped during scanning.
     *
     * Hidden (dot-prefixed) folders and .nomedia-marked folders are ALWAYS
     * scanned and shown (closed-source / VLC parity — the two toggles were
     * removed in 1.4.10), so this default never skips them; only app-scoped
     * Android/data and Android/obb are excluded.
     */
    fun shouldSkipFolder(folder: File): Boolean =
        shouldSkipFolder(folder, includeHidden = true, includeNomedia = true)

    /** Parameterized variant used by scans that honor the closed-source
     *  "include hidden folders" / "include .nomedia folders" preferences. */
    fun shouldSkipFolder(
        folder: File,
        includeHidden: Boolean,
        includeNomedia: Boolean,
    ): Boolean {
        val name = folder.name.lowercase()
        val isHidden = name.startsWith(".")
        if (isHidden && !includeHidden) return true
        val lowerPath = folder.absolutePath.lowercase()
        // A .nomedia marker excludes the folder from listing unless the
        // "include .nomedia folders" switch is on. This applies to EVERY
        // directory (not only Android scoped paths) so the switch actually
        // controls whether .nomedia-marked folders (e.g. /Movies/.nomedia)
        // are shown — matching closed-source NeoPlayer and VLC, which list
        // such folders.
        if (!includeNomedia && FileFilterUtils.hasNoMediaFile(folder)) return true
        // Android/data and Android/obb are app-scoped on Android 11+ and not
        // directly readable via File API; recursing into them yields nothing.
        if (lowerPath.endsWith("/android/data") || lowerPath.endsWith("/android/obb")) return true
        return false
    }

    /** Whether a path sits under the app-scoped Android/data, Android/obb
     *  (or Android/media) storage areas. */
    fun isAndroidScopedPath(lowerPath: String): Boolean =
        lowerPath.contains("/android/data/") ||
            lowerPath.contains("/android/obb/") ||
            lowerPath.contains("/android/media/") ||
            lowerPath.endsWith("/android/data") ||
            lowerPath.endsWith("/android/obb") ||
            lowerPath.endsWith("/android/media")

    /**
     * Checks if a file should be skipped during file listing
     */
    fun shouldSkipFile(file: File): Boolean {
        return file.name.startsWith(".")
    }
}

/**
 * Storage Volume Utilities
 * Handles storage volume detection and management
 */
object StorageVolumeUtils {
    private const val TAG = "StorageVolumeUtils"

    // Resolving a volume path through hidden APIs is slow and on several OEM
    // ROMs fails intermittently. Cache the successful result per volume UUID.
    private val volumePathCache = ConcurrentHashMap<String, String>()

    /**
     * Gets all mounted storage volumes
     */
    fun getAllStorageVolumes(context: Context): List<StorageVolume> =
        try {
            val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
            storageManager.storageVolumes.filter { volume ->
                volume.state == Environment.MEDIA_MOUNTED ||
                    (getVolumePath(volume)?.let { path -> File(path).exists() } == true)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting storage volumes", e)
            emptyList()
        }

    /**
     * Gets non-primary (external) storage volumes (SD cards, USB OTG).
     *
     * Do NOT rely on `isPrimary` alone: some OEM ROMs report an inserted SD
     * card as primary, which previously made the card disappear from the
     * volume list. Prefer comparing the resolved path with the real primary
     * storage path, and fall back to `isPrimary` only when no path is known.
     */
    fun getExternalStorageVolumes(context: Context): List<StorageVolume> {
        val primaryPath = try {
            Environment.getExternalStorageDirectory()?.absolutePath
        } catch (_: Exception) {
            null
        }
        return getAllStorageVolumes(context).filter { volume ->
            val path = getVolumePath(volume)
            when {
                path != null && primaryPath != null && path == primaryPath -> false
                path != null -> true
                else -> !volume.isPrimary
            }
        }
    }

    /**
     * Gets the physical path of a storage volume.
     * Resolution order: public API -> hidden APIs -> UUID mount points ->
     * primary storage fallback. Results are cached per UUID.
     */
    fun getVolumePath(volume: StorageVolume): String? {
        val cacheKey = volume.uuid?.takeIf { it.isNotBlank() }?.let { "uuid:$it" }
        if (cacheKey != null) {
            volumePathCache[cacheKey]?.let { cached ->
                if (File(cached).exists()) return cached
                volumePathCache.remove(cacheKey)
            }
        }

        val resolved = resolveVolumePath(volume)
        if (resolved != null && cacheKey != null) {
            volumePathCache[cacheKey] = resolved
        }
        return resolved
    }

    /** Clears the cached volume paths (e.g. after a card is re-inserted). */
    fun clearVolumePathCache() = volumePathCache.clear()

    private fun resolveVolumePath(volume: StorageVolume): String? {
        // 1) Public API: StorageVolume.getDirectory() (API 30+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                volume.directory?.absolutePath?.takeIf { it.isNotBlank() }?.let { return it }
            } catch (e: Exception) {
                Log.w(TAG, "volume.directory unavailable", e)
            }
        }

        // 2) Hidden API getPath() (API < 30, still present on many ROMs)
        try {
            val method = volume.javaClass.getMethod("getPath")
            (method.invoke(volume) as? String)?.takeIf { it.isNotBlank() }?.let { return it }
        } catch (e: Exception) {
            Log.w(TAG, "hidden getPath() unavailable", e)
        }

        // 3) Hidden API getDirectory() (some 30+ ROMs expose it via reflection)
        try {
            val method = volume.javaClass.getMethod("getDirectory")
            (method.invoke(volume) as? File)?.absolutePath?.takeIf { it.isNotBlank() }?.let { return it }
        } catch (_: Exception) {
            // ignore
        }

        // 4) UUID mount point fallback
        volume.uuid?.takeIf { it.isNotBlank() }?.let { uuid ->
            val possiblePaths = listOf(
                "/storage/$uuid",
                "/mnt/media_rw/$uuid",
                "/storage/media/$uuid",
            )
            for (possiblePath in possiblePaths) {
                if (File(possiblePath).exists()) {
                    return possiblePath
                }
            }
        }

        // 5) Primary volume fallback, so the internal storage entry never vanishes
        if (volume.isPrimary) {
            try {
                Environment.getExternalStorageDirectory()?.absolutePath
                    ?.takeIf { it.isNotBlank() }
                    ?.let { return it }
            } catch (_: Exception) {
                // ignore
            }
        }

        return null
    }
}
