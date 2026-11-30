package com.ricklou.mpv.watch.preferences

import com.ricklou.mpv.watch.preferences.preference.PreferenceStore

/**
 * Preferences for folder management
 */
class FoldersPreferences(
  preferenceStore: PreferenceStore,
) {
  // Set of folder paths that should be hidden from the folder list
  val blacklistedFolders = preferenceStore.getStringSet("blacklisted_folders", emptySet())

  // NOTE: hidden files (dot-prefixed) and .nomedia-marked folders are ALWAYS
  // scanned and shown (closed-source / VLC parity). The old includeHidden /
  // includeNomedia switches were removed in 1.4.10.

  /** Only scan folders added to the whitelist. */
  val useWhitelist = preferenceStore.getBoolean("folders_use_whitelist", false)

  /** When enabled, videos in blacklisted folders are not scanned/shown. */
  val useBlacklist = preferenceStore.getBoolean("folders_use_blacklist", false)

  /** Folder paths allowed by the whitelist. */
  val whitelistedFolders = preferenceStore.getStringSet("folders_whitelisted", emptySet())
}
