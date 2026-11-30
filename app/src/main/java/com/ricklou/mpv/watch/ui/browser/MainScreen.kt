package com.ricklou.mpv.watch.ui.browser


import com.ricklou.mpv.watch.R
import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.ricklou.mpv.watch.presentation.Screen
import org.koin.compose.koinInject
import com.ricklou.mpv.watch.ui.browser.folderlist.FolderListScreen
import com.ricklou.mpv.watch.ui.browser.networkstreaming.NetworkStreamingScreen
import com.ricklou.mpv.watch.ui.browser.playlist.PlaylistScreen
import com.ricklou.mpv.watch.ui.browser.recentlyplayed.RecentlyPlayedScreen
import com.ricklou.mpv.watch.ui.browser.selection.SelectionManager
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import androidx.compose.ui.res.stringResource

@Serializable
object MainScreen : Screen {
  // Use a companion object to store state more persistently
  private var persistentSelectedTab: Int = 0
  
  // Shared state that can be updated by FileSystemBrowserScreen
  @Volatile
  private var isInSelectionModeShared: Boolean = false  // Controls FAB visibility
  
  @Volatile
  private var shouldHideNavigationBar: Boolean = false  // Controls navigation bar visibility
  
  @Volatile
  private var isBrowserBottomBarVisible: Boolean = false  // Tracks browser bottom bar visibility
  
  @Volatile
  private var sharedVideoSelectionManager: Any? = null
  
  // Check if the selection contains only videos and update navigation bar visibility accordingly
  @Volatile
  private var onlyVideosSelected: Boolean = false
  
  // Track when permission denied screen is showing to hide FAB
  @Volatile
  private var isPermissionDenied: Boolean = false
  
  /**
   * Update selection state and navigation bar visibility
   * This method should be called whenever selection changes
   */
  fun updateSelectionState(
    isInSelectionMode: Boolean,
    isOnlyVideosSelected: Boolean,
    selectionManager: Any?
  ) {
    this.isInSelectionModeShared = isInSelectionMode
    this.onlyVideosSelected = isOnlyVideosSelected
    this.sharedVideoSelectionManager = selectionManager
    
    // Only hide navigation bar when videos are selected AND in selection mode
    // This fixes the issue where bottom bar disappears when only videos are selected
    this.shouldHideNavigationBar = isInSelectionMode && isOnlyVideosSelected
  }
  
  /**
   * Update permission state to control FAB visibility
   */
  fun updatePermissionState(isDenied: Boolean) {
    this.isPermissionDenied = isDenied
  }

  /**
   * Get current permission denied state
   */
  fun getPermissionDeniedState(): Boolean = isPermissionDenied

  /**
   * Update bottom navigation bar visibility based on floating bottom bar state
   */
  fun updateBottomBarVisibility(shouldShow: Boolean) {
    // Hide bottom navigation when floating bottom bar is visible
    this.shouldHideNavigationBar = !shouldShow
  }

  @Composable
  @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
  override fun Content() {
    val startupTab = koinInject<com.ricklou.mpv.watch.preferences.AppearancePreferences>().defaultStartupTab.get()
    var selectedTab by remember {
      mutableIntStateOf(if (persistentSelectedTab == 0 && startupTab != 0) startupTab else persistentSelectedTab)
    }

    val context = LocalContext.current
    val density = LocalDensity.current

    // Shared state (across the app)
    val isInSelectionMode = remember { mutableStateOf(isInSelectionModeShared) }
    val hideNavigationBar = remember { mutableStateOf(shouldHideNavigationBar) }
    val videoSelectionManager = remember { mutableStateOf<SelectionManager<*, *>?>(sharedVideoSelectionManager as? SelectionManager<*, *>) }
    
    // Check for state changes to ensure UI updates
    LaunchedEffect(Unit) {
      while (true) {
        // Update FAB visibility state
        if (isInSelectionMode.value != isInSelectionModeShared) {
          isInSelectionMode.value = isInSelectionModeShared
          android.util.Log.d("MainScreen", "Selection mode changed to: $isInSelectionModeShared")
        }
        
        // Update navigation bar visibility state - now considers if only videos are selected
        if (hideNavigationBar.value != shouldHideNavigationBar) {
          hideNavigationBar.value = shouldHideNavigationBar
          android.util.Log.d("MainScreen", "Navigation bar visibility changed to: ${!shouldHideNavigationBar}, onlyVideosSelected: $onlyVideosSelected")
        }
        
        // Update selection manager
        val currentManager = sharedVideoSelectionManager as? SelectionManager<*, *>
        if (videoSelectionManager.value != currentManager) {
          videoSelectionManager.value = currentManager
        }
        
        // Minimal delay for polling
        delay(16) // Roughly matches a frame at 60fps for responsive updates
      }
    }
    
    // Update persistent state whenever tab changes
    LaunchedEffect(selectedTab) {
      android.util.Log.d("MainScreen", "selectedTab changed to: $selectedTab (was ${persistentSelectedTab})")
      persistentSelectedTab = selectedTab
    }

    // Tablet (sw >= 600dp): the bottom bar moves to the left edge as a
    // NavigationRail (closed-source parity). Phones keep the bottom bar.
    val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600

    // Scaffold with bottom navigation bar
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      bottomBar = {
        if (!isTablet) {
          // Animated bottom navigation bar with slide animations
          AnimatedVisibility(
          visible = !hideNavigationBar.value,
          enter = slideInVertically(
            animationSpec = tween(durationMillis = 300),
            initialOffsetY = { fullHeight -> fullHeight }
          ),
          exit = slideOutVertically(
            animationSpec = tween(durationMillis = 300),
            targetOffsetY = { fullHeight -> fullHeight }
          )
        ) {
            NavigationBar(
              modifier = Modifier
                // 手表分支：水平内收，让四个图标间隙更紧凑
                .padding(horizontal = 44.dp)
                .clip(
                  RoundedCornerShape(
                    topStart = 28.dp,
                    topEnd = 28.dp,
                    bottomStart = 0.dp,
                    bottomEnd = 0.dp
                  )
                )
            ) {
            BrowserNavBarItem(0, selectedTab, { selectedTab = it }, Icons.Filled.Home, stringResource(R.string.home))
            BrowserNavBarItem(1, selectedTab, { selectedTab = it }, Icons.Filled.History, stringResource(R.string.recents))
            BrowserNavBarItem(2, selectedTab, { selectedTab = it }, Icons.AutoMirrored.Filled.PlaylistPlay, stringResource(R.string.playlists))
            BrowserNavBarItem(3, selectedTab, { selectedTab = it }, Icons.Filled.Language, stringResource(R.string.network))
            }
        }
        }
      }
    ) { paddingValues ->
      val tabContent: @Composable BoxScope.() -> Unit = {
        // Always use 80dp bottom padding regardless of navigation bar visibility
        val fabBottomPadding = 80.dp

        AnimatedContent(
          targetState = selectedTab,
          transitionSpec = {
            // Material 3 Expressive slide-in-fade animation (like Google Phone app)
            val slideDistance = with(density) { 48.dp.roundToPx() }
            val animationDuration = 250
            
            if (targetState > initialState) {
              // Moving forward: slide in from right with fade
              (slideInHorizontally(
                animationSpec = tween(
                  durationMillis = animationDuration,
                  easing = FastOutSlowInEasing
                ),
                initialOffsetX = { slideDistance }
              ) + fadeIn(
                animationSpec = tween(
                  durationMillis = animationDuration,
                  easing = FastOutSlowInEasing
                )
              )) togetherWith (slideOutHorizontally(
                animationSpec = tween(
                  durationMillis = animationDuration,
                  easing = FastOutSlowInEasing
                ),
                targetOffsetX = { -slideDistance }
              ) + fadeOut(
                animationSpec = tween(
                  durationMillis = animationDuration / 2,
                  easing = FastOutSlowInEasing
                )
              ))
            } else {
              // Moving backward: slide in from left with fade
              (slideInHorizontally(
                animationSpec = tween(
                  durationMillis = animationDuration,
                  easing = FastOutSlowInEasing
                ),
                initialOffsetX = { -slideDistance }
              ) + fadeIn(
                animationSpec = tween(
                  durationMillis = animationDuration,
                  easing = FastOutSlowInEasing
                )
              )) togetherWith (slideOutHorizontally(
                animationSpec = tween(
                  durationMillis = animationDuration,
                  easing = FastOutSlowInEasing
                ),
                targetOffsetX = { slideDistance }
              ) + fadeOut(
                animationSpec = tween(
                  durationMillis = animationDuration / 2,
                  easing = FastOutSlowInEasing
                )
              ))
            }
          },
          label = "tab_animation"
        ) { targetTab ->
          CompositionLocalProvider(
            LocalNavigationBarHeight provides fabBottomPadding
          ) {
            when (targetTab) {
              0 -> FolderListScreen.Content()
              1 -> RecentlyPlayedScreen.Content()
              2 -> PlaylistScreen.Content()
              3 -> NetworkStreamingScreen.Content()
            }
          }
        }
      }

      if (isTablet) {
        Row(modifier = Modifier.fillMaxSize()) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            // Vertically center the 4 tabs on tablets (closed-source parity).
            Spacer(modifier = Modifier.weight(1f))
            BrowserRailItem(0, selectedTab, { selectedTab = it }, Icons.Filled.Home, stringResource(R.string.home))
            BrowserRailItem(1, selectedTab, { selectedTab = it }, Icons.Filled.History, stringResource(R.string.recents))
            BrowserRailItem(2, selectedTab, { selectedTab = it }, Icons.AutoMirrored.Filled.PlaylistPlay, stringResource(R.string.playlists))
            BrowserRailItem(3, selectedTab, { selectedTab = it }, Icons.Filled.Language, stringResource(R.string.network))
            Spacer(modifier = Modifier.weight(1f))
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight(),
          ) {
            tabContent()
          }
        }
      } else {
        Box(modifier = Modifier.fillMaxSize()) {
          tabContent()
        }
      }
    }
  }
}

// CompositionLocal for navigation bar height
val LocalNavigationBarHeight = compositionLocalOf { 0.dp }

/**
 * Phone bottom-bar entry. NavigationBarItem is a RowScope extension, so this
 * must be invoked from inside NavigationBar { }.
 */
@Composable
private fun RowScope.BrowserNavBarItem(
  index: Int,
  selectedTab: Int,
  onSelect: (Int) -> Unit,
  icon: ImageVector,
  label: String,
) {
  NavigationBarItem(
    icon = { Icon(icon, contentDescription = null) },
    label = { Text(label) },
    selected = selectedTab == index,
    onClick = { onSelect(index) },
  )
}

/**
 * Tablet (sw >= 600dp) left-rail entry.
 */
@Composable
private fun BrowserRailItem(
  index: Int,
  selectedTab: Int,
  onSelect: (Int) -> Unit,
  icon: ImageVector,
  label: String,
) {
  NavigationRailItem(
    icon = { Icon(icon, contentDescription = null) },
    label = { Text(label) },
    selected = selectedTab == index,
    onClick = { onSelect(index) },
  )
}