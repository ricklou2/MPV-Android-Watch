package com.ricklou.mpv.watch.ui.preferences

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import android.content.Context
import android.os.Environment
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import java.io.File
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import com.ricklou.mpv.watch.R
import com.ricklou.mpv.watch.preferences.AppearancePreferences
import com.ricklou.mpv.watch.preferences.FoldersPreferences
import com.ricklou.mpv.watch.preferences.preference.collectAsState
import com.ricklou.mpv.watch.presentation.Screen
import com.ricklou.mpv.watch.ui.browser.components.BrowserTopBar
import com.ricklou.mpv.watch.ui.browser.selection.SelectionState
import com.ricklou.mpv.watch.ui.browser.states.EmptyState
import com.ricklou.mpv.watch.ui.utils.LocalBackStack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
object FoldersPreferencesScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val preferences = koinInject<FoldersPreferences>()
    val backstack = LocalBackStack.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val blacklistedFolders by preferences.blacklistedFolders.collectAsState()
    val whitelistedFolders by preferences.whitelistedFolders.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var selectionState by remember { mutableStateOf(SelectionState<String>()) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var showAddWhitelistDialog by remember { mutableStateOf(false) }
    var showClearWhitelistDialog by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(pageCount = { 2 })

    val blacklistedFoldersList = remember(blacklistedFolders) { blacklistedFolders.toList() }
    val whitelistedFoldersList = remember(whitelistedFolders) { whitelistedFolders.toList() }
    val selectedTab = pagerState.currentPage

    Scaffold(
      topBar = {
        BrowserTopBar(
          title = stringResource(R.string.pref_folders_title),
          isInSelectionMode = selectionState.isInSelectionMode,
          selectedCount = selectionState.selectedCount,
          totalCount = if (selectedTab == 0) blacklistedFoldersList.size else whitelistedFoldersList.size,
          onCancelSelection = { selectionState = selectionState.clear() },
          onBackClick = backstack::removeLastOrNull,
          onDeleteClick = {
            if (selectedTab == 0) {
              val updated = blacklistedFolders.toMutableSet().apply {
                removeAll(selectionState.selectedIds)
              }
              preferences.blacklistedFolders.set(updated)
            } else {
              val updated = whitelistedFolders.toMutableSet().apply {
                removeAll(selectionState.selectedIds)
              }
              preferences.whitelistedFolders.set(updated)
            }
            selectionState = selectionState.clear()
          },
          onSelectAll = {
            selectionState = if (selectedTab == 0) {
              selectionState.selectAll(blacklistedFoldersList)
            } else {
              selectionState.selectAll(whitelistedFoldersList)
            }
          },
          onInvertSelection = {
            selectionState = if (selectedTab == 0) {
              selectionState.invertSelection(blacklistedFoldersList)
            } else {
              selectionState.invertSelection(whitelistedFoldersList)
            }
          },
          onDeselectAll = {
            selectionState = selectionState.clear()
          },
          additionalActions = {
            val showClear =
              (selectedTab == 0 && !selectionState.isInSelectionMode && blacklistedFolders.isNotEmpty()) ||
                (selectedTab == 1 && !selectionState.isInSelectionMode && whitelistedFolders.isNotEmpty())
            if (showClear) {
              IconButton(
                onClick = {
                  if (selectedTab == 0) showClearAllDialog = true else showClearWhitelistDialog = true
                },
                modifier = Modifier.padding(horizontal = 2.dp),
              ) {
                Icon(
                  Icons.Outlined.Restore,
                  contentDescription = stringResource(R.string.pref_folders_clear_all),
                  modifier = Modifier.size(28.dp),
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          },
          useRemoveIcon = true,
        )
      },
    ) { padding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(padding),
      ) {
        androidx.compose.material3.TabRow(selectedTabIndex = selectedTab) {
          androidx.compose.material3.Tab(
            selected = selectedTab == 0,
            onClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
            text = { Text(stringResource(R.string.pref_folders_tab_blacklist)) },
          )
          androidx.compose.material3.Tab(
            selected = selectedTab == 1,
            onClick = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
            text = { Text(stringResource(R.string.pref_folders_tab_whitelist)) },
          )
        }

        HorizontalPager(
          state = pagerState,
          modifier = Modifier.fillMaxSize(),
        ) { page ->
        if (page == 0) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        ) {
        if (!selectionState.isInSelectionMode) {
          // Blacklist toggle — identical UI to the whitelist tab
          // (closed-source parity). Hidden files and .nomedia folders are
          // ALWAYS scanned and shown regardless of this switch.
          val useBlacklist by preferences.useBlacklist.collectAsState()
          PreferenceSwitchRow(
            title = stringResource(R.string.pref_folders_use_blacklist_title),
            summary = stringResource(R.string.pref_folders_use_blacklist_summary),
            value = useBlacklist,
            onValueChange = preferences.useBlacklist::set,
          )

          Spacer(modifier = Modifier.height(16.dp))
        }

        if (blacklistedFolders.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
          ) {
            EmptyState(
              icon = Icons.Filled.FolderOff,
              title = stringResource(R.string.pref_folders_empty_title),
              message = stringResource(R.string.pref_folders_empty_message),
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(blacklistedFoldersList) { folderPath ->
              BlacklistedFolderItem(
                folderPath = folderPath,
                isSelected = selectionState.isSelected(folderPath),
                isInSelectionMode = selectionState.isInSelectionMode,
                onRemove = {
                  val updated = blacklistedFolders.toMutableSet().apply { remove(folderPath) }
                  preferences.blacklistedFolders.set(updated)
                },
                onLongClick = {
                  selectionState = selectionState.toggle(folderPath)
                },
                onClick = {
                  if (selectionState.isInSelectionMode) {
                    selectionState = selectionState.toggle(folderPath)
                  }
                },
              )
            }
          }
        }

        if (!selectionState.isInSelectionMode) {
          Spacer(modifier = Modifier.height(16.dp))

          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                // No full-library scan: the picker dialog browses the folder
                // tree level by level, so it can never freeze the UI.
                showAddDialog = true
              },
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Default.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Spacer(modifier = Modifier.padding(8.dp))
              Text(
                text = stringResource(R.string.pref_folders_add_folder),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }
        }
        } else {
        // Whitelist tab — visually identical to the blacklist tab (same list
        // item, same multi-select, same bottom add card); the clear action
        // lives in the top-bar icon exactly like the blacklist tab, and the
        // "enable whitelist" switch stays on top.
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        ) {
          if (!selectionState.isInSelectionMode) {
            val useWhitelist by preferences.useWhitelist.collectAsState()
            PreferenceSwitchRow(
              title = stringResource(R.string.pref_folders_use_whitelist_title),
              summary = stringResource(R.string.pref_folders_use_whitelist_summary),
              value = useWhitelist,
              onValueChange = preferences.useWhitelist::set,
            )

            Spacer(modifier = Modifier.height(16.dp))
          }

          if (whitelistedFolders.isEmpty()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            ) {
              EmptyState(
                icon = Icons.Filled.Folder,
                title = stringResource(R.string.pref_folders_whitelist_empty_title),
                message = stringResource(R.string.pref_folders_whitelist_empty_message),
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(whitelistedFoldersList) { folderPath ->
                BlacklistedFolderItem(
                  folderPath = folderPath,
                  isSelected = selectionState.isSelected(folderPath),
                  isInSelectionMode = selectionState.isInSelectionMode,
                  onRemove = {
                    val updated = whitelistedFolders.toMutableSet().apply { remove(folderPath) }
                    preferences.whitelistedFolders.set(updated)
                  },
                  onLongClick = {
                    selectionState = selectionState.toggle(folderPath)
                  },
                  onClick = {
                    if (selectionState.isInSelectionMode) {
                      selectionState = selectionState.toggle(folderPath)
                    }
                  },
                )
              }
            }
          }

          if (!selectionState.isInSelectionMode) {
            Spacer(modifier = Modifier.height(16.dp))

            Card(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  showAddWhitelistDialog = true
                },
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Default.Folder,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(modifier = Modifier.padding(8.dp))
                Text(
                  text = stringResource(R.string.pref_folders_add_whitelist_folder),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
          }
        }
        }
      }
    }

      if (showAddDialog) {
        FolderPickerDialog(
          onDismiss = { showAddDialog = false },
          onAddFolders = { folderPaths ->
            val updated = blacklistedFolders.toMutableSet().apply { addAll(folderPaths) }
            preferences.blacklistedFolders.set(updated)
            showAddDialog = false
          },
        )
      }
    }

    if (showAddWhitelistDialog) {
      FolderPickerDialog(
        onDismiss = { showAddWhitelistDialog = false },
        onAddFolders = { folderPaths ->
          val updated = whitelistedFolders.toMutableSet().apply { addAll(folderPaths) }
          preferences.whitelistedFolders.set(updated)
          showAddWhitelistDialog = false
        },
      )
    }

    if (showClearWhitelistDialog) {
      AlertDialog(
        onDismissRequest = { showClearWhitelistDialog = false },
        title = { Text(stringResource(R.string.pref_folders_clear_whitelist_confirm_title)) },
        text = { Text(stringResource(R.string.pref_folders_clear_whitelist_confirm_message)) },
        confirmButton = {
          TextButton(
            onClick = {
              preferences.whitelistedFolders.set(emptySet())
              showClearWhitelistDialog = false
            },
          ) {
            Text(stringResource(R.string.generic_confirm))
          }
        },
        dismissButton = {
          TextButton(onClick = { showClearWhitelistDialog = false }) {
            Text(stringResource(R.string.generic_cancel))
          }
        },
      )
    }

    if (showClearAllDialog) {
      AlertDialog(
        onDismissRequest = { showClearAllDialog = false },
        title = { Text(stringResource(R.string.pref_folders_clear_all_confirm_title)) },
        text = { Text(stringResource(R.string.pref_folders_clear_all_confirm_message)) },
        confirmButton = {
          TextButton(
            onClick = {
              preferences.blacklistedFolders.set(emptySet())
              showClearAllDialog = false
            },
          ) {
            Text(stringResource(R.string.generic_confirm))
          }
        },
        dismissButton = {
          TextButton(onClick = { showClearAllDialog = false }) {
            Text(stringResource(R.string.generic_cancel))
          }
        },
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BlacklistedFolderItem(
  folderPath: String,
  isSelected: Boolean,
  isInSelectionMode: Boolean,
  onRemove: () -> Unit,
  onLongClick: () -> Unit,
  onClick: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(
      containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
      } else {
        MaterialTheme.colorScheme.surfaceVariant
      },
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .combinedClickable(
          onClick = onClick,
          onLongClick = onLongClick,
        )
        .padding(16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (isInSelectionMode) {
          Checkbox(
            checked = isSelected,
            onCheckedChange = null,
            modifier = Modifier.padding(end = 8.dp),
          )
        }
        Column {
          Text(
            text = folderPath.substringAfterLast('/'),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = folderPath,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (!isInSelectionMode) {
        IconButton(onClick = onRemove) {
          Icon(
            imageVector = Icons.Default.RemoveCircle,
            contentDescription = stringResource(R.string.delete),
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }
    }
  }
}

@Composable
fun FolderPickerDialog(
  onDismiss: () -> Unit,
  onAddFolders: (Set<String>) -> Unit,
) {
  // The dialog manages its own visibility: closing (OK / Cancel / Back /
  // outside tap) sets this internal flag FIRST, then calls onDismiss as a
  // belt-and-braces. That guarantees the window disappears even if the
  // parent screen's recomposition is delayed for any reason.
  var open by remember { mutableStateOf(true) }
  val close = {
    open = false
    onDismiss()
  }
  if (!open) return

  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  // Root volumes: internal storage + any removable volumes. No full-library
  // scan anywhere — browsing lists ONE directory level at a time, so the
  // dialog is always instant and can never trigger a GC storm.
  val roots = remember {
    val volumes = runCatching {
      val sm = context.getSystemService(Context.STORAGE_SERVICE) as android.os.storage.StorageManager
      sm.storageVolumes.mapNotNull { v -> runCatching { v.directory?.absolutePath }.getOrNull() }
    }.getOrDefault(emptyList())
    val primary = runCatching { Environment.getExternalStorageDirectory().absolutePath }.getOrNull()
    (volumes + listOfNotNull(primary))
      .distinct()
      .filter { path -> runCatching { File(path).canRead() }.getOrDefault(false) }
      .ifEmpty { listOfNotNull(primary).ifEmpty { listOf("/storage/emulated/0") } }
  }

  // null = volume list (root picker)
  var currentPath by remember { mutableStateOf<String?>(null) }
  var entries by remember { mutableStateOf<List<File>>(emptyList()) }
  var loading by remember { mutableStateOf(false) }

  fun loadDir(path: String) {
    currentPath = path
    loading = true
    scope.launch(Dispatchers.IO) {
      val dirs = runCatching {
        File(path).listFiles { f -> f.isDirectory }?.toList() ?: emptyList()
      }.getOrDefault(emptyList()).sortedBy { it.name.lowercase() }
      withContext(Dispatchers.Main) {
        entries = dirs
        loading = false
      }
    }
  }

  // Hardware back always closes the dialog.
  BackHandler(onBack = close)

  Dialog(
    onDismissRequest = close,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = true,
      dismissOnBackPress = true,
      dismissOnClickOutside = true,
    ),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 6.dp,
      shadowElevation = 12.dp,
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Text(
          text = stringResource(R.string.pref_folders_select_folders),
          style = MaterialTheme.typography.titleLarge,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = currentPath ?: stringResource(R.string.pref_folders_storage_root),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (loading) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(240.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              CircularProgressIndicator()
              Spacer(modifier = Modifier.height(12.dp))
              Text(stringResource(R.string.pref_folders_loading))
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .height(360.dp),
          ) {
            val parentPath = if (currentPath != null) {
              runCatching { File(currentPath!!).parentFile?.absolutePath }.getOrNull()
            } else null
            if (parentPath != null) {
              item {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { loadDir(parentPath) }
                    .padding(vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "..",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = parentPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
            if (currentPath == null) {
              items(roots) { rootPath ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { loadDir(rootPath) }
                    .padding(vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Text(
                    text = rootPath,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            } else {
              items(entries) { dir ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { loadDir(dir.absolutePath) }
                    .padding(vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = dir.name,
                      style = MaterialTheme.typography.bodyLarge,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = dir.absolutePath,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = close) {
            Text(stringResource(R.string.generic_cancel))
          }
          Spacer(modifier = Modifier.width(8.dp))
          TextButton(
            onClick = {
              val path = currentPath
              if (path != null) {
                runCatching { onAddFolders(setOf(path)) }
              }
              close()
            },
            // Only meaningful once the user has browsed into a folder.
            enabled = currentPath != null,
          ) {
            Text(stringResource(R.string.generic_ok))
          }
        }
      }
    }
  }
}
