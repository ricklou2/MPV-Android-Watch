# Changelog

**Languages:** [English](#english) · [简体中文](#简体中文) · [繁體中文](#繁體中文)

---

# English

## 1.0.1

Fixed the whitelist / blacklist filtering logic. The mechanism previously had four structural problems, and in practice the switches "existed but did nothing".

1. **Whitelist matched by exact equality** → now matches by path prefix: a whitelist entry `/Movies` covers `/Movies/2024`; ancestor directories of whitelist entries are also treated as "navigable containers", otherwise the user could never enter a whitelisted directory.
2. **Whitelist only worked in the folder view** → `FolderScanFilter` is now the single criterion at the scan layer; the tree view, folder view, file browser, video list and volume counting all use the same decision logic.
3. **Blacklist only filtered the displayed list, not the scan** → `FolderScanFilter` now has `useBlacklist` / `blacklist` and prunes during recursive scanning; blacklisted directories are not scanned, do not appear in any list, and cannot be pulled into the play queue by "Play all".
4. **Blacklist matched exactly** → like the whitelist, it now matches by prefix; a blacklisted parent covers its subdirectories.
5. **Blacklist did not take effect after being added** → adding a directory to the blacklist now automatically turns on the "Enable blacklist" switch (off by default).
6. **4 call sites passed `useWhitelist` with an empty set** → all now pass the real `whitelistedFolders` / `blacklistedFolders`, preventing the list from being cleared once a whitelist was set.
7. **`.nomedia` was only checked in the current directory** → now checked along the ancestor chain; a `.nomedia` in a parent directory also hides subdirectories.
8. **Paths were not normalized** → trailing `/` is removed, case is ignored, and `/sdcard`, `/mnt/sdcard` and `/storage/self/primary` are normalized to the real primary storage path.

Also: when the whitelist is enabled but the list is empty, it is treated as "no restriction" instead of showing a blank page.

Version `1.0.1`, versionCode 1540/1541/1542/1544 (universal / v7a / arm64 / x86_64); it can be installed directly over 1.0.0 and 1.4.13.

## 1.0.0

First official release. Rebuilt as a watch-specific edition on top of the phone version mpvExtended 1.4.13, with a batch of defects in the file scanning / browsing / folder selection chain fixed.

### Watch adaptation

1. Package `com.ricklou.mpv` → `com.ricklou.mpv.watch` (namespace, applicationId, Java package and manifest updated together).
2. App name `MPVnext` → `MPVwatch`.
3. Added `uses-feature android.hardware.type.watch` to the manifest.
4. The player defaults to portrait orientation.
5. The top bar of non-playback pages (`BrowserTopBar`) no longer shows the title / path / folder name; action buttons are centered at the top.
6. Hard round-screen adaptation: root container `clip(CircleShape)` + 12dp safe margin; player control layers inset by 20dp; every screen is treated as round regardless of screen type or DPI.
7. Global density ×0.65, font ×0.85.
8. Default theme changed to dark (does not follow the system).
9. Default progress bar style changed to standard.
10. All `PlayerSheet` panels (audio track / subtitles / decoder / chapters / playback speed) get a 20dp round-screen safe margin.
11. Maximum height of the "Now playing list" changed from 0.5 to 0.95, so it can fill the round screen.
12. The sort dialog is scaled overall (density ×0.65 / fontScale ×0.5), width capped at 230dp, icon container reduced from 44 to 28dp.
13. View mode and layout selection changed from side-by-side to stacked, each taking the full width; narrow screens no longer truncate them.
14. The bottom bar restores the original 1.4.13 full-width edge-to-edge style, with only the icon gaps narrowed (`padding(horizontal = 44.dp)`).

### File scanning / browsing / folder selection fixes

**Volume identification**

15. `StorageVolumeUtils.getVolumePath` rewritten as tiered resolution: public `directory` → hidden `getPath()` → hidden `getDirectory()` → UUID mount points (`/storage/{uuid}`, `/mnt/media_rw/{uuid}`, `/storage/media/{uuid}`) → primary storage fallback; successful results are cached by UUID, so reflection failures are no longer paid on every call.
16. `getExternalStorageVolumes` no longer filters only by `isPrimary`; it now decides by "whether the resolved path equals the primary storage path", preventing some ROMs from misreporting an SD card as primary and having it dropped.

**Navigation behavior**

17. Removed "auto-drill-down when only one volume remains": the browse page, file picker and folder picker always show the volume list first (except when `initialPath` / `currentPath` is passed explicitly).
18. `FolderPickerDialog` now really uses `currentPath`: if the path exists and is readable, that directory is opened directly instead of always starting from internal storage; the default of `currentPath` is now empty, and the volume list is shown when it is not passed.
19. The Home button of both pickers changed from a hardcoded internal storage path back to the volume list; the "go up one level" logic converges to the volume list at the volume root or at path fragments.

**Performance and display**

20. The volume list no longer recursively counts the whole disk (primary storage depth 10 / external depth 20) and returns lightweight results; counting is enabled explicitly via `getStorageRoots(..., withCounts = true)`, so opening the volume list no longer stays blank for long.
21. `"Internal Storage"` moved into `strings.xml`; added `storage_root_internal` and `select_storage_location`, with all four text sets completed: en / zh-CN / zh-TW / zh-SG.
22. Root nodes of the tree view and volume list now use friendly names (internal storage / volume description) instead of path fragments such as `0` or `emulated`; `buildParentHierarchy` no longer generates nodes for `/storage` or `/storage/emulated`.
23. External volume scanning now passes the same `FolderScanFilter` as primary storage, with consistent rules for whitelist / `.nomedia` / hidden files.
24. When primary storage is unreadable or volume enumeration fails, the internal storage entry is still returned, eliminating the blank white screen with an empty list.

### Engineering

25. Version name unified as `1.0.0`; versionCode uses a base of 153 with an ABI suffix (universal 1530, v7a 1531, arm64 1532, x86_64 1534), higher than the old 1.4.13 range of 1521–1524, so it can be installed directly as an upgrade.
26. Signing configuration now reads from `keystore.properties` or the `MPV_KEYSTORE_*` environment variables, falling back to the debug signature; the repository no longer contains keys or absolute paths.

---

# 简体中文

## 1.0.1

修复白名单 / 黑名单过滤逻辑。此前这套机制有四类结构性问题，实际效果接近"开关存在但不管用"。

1. **白名单按完全相等匹配** → 改为按路径前缀匹配：白名单 `/Movies` 覆盖 `/Movies/2024`；同时把白名单条目的祖先目录视为"可导航容器"，否则用户根本进不去被白名单的目录。
2. **白名单只在文件夹视图生效** → `FolderScanFilter` 现在是扫描层唯一判据，树视图、文件夹视图、文件浏览、视频列表、卷计数都走同一套判定。
3. **黑名单只过滤列表展示、不过滤扫描** → `FolderScanFilter` 增加 `useBlacklist` / `blacklist`，在递归扫描时剪枝，黑名单里的目录不会被扫描、不会出现在任何列表、也不可被"全部播放"带进播放队列。
4. **黑名单精确匹配** → 与白名单一致改为前缀匹配，黑名单父目录覆盖其子目录。
5. **添加黑名单后不生效** → 添加目录到黑名单时自动打开 "启用黑名单" 开关（该开关默认关闭）。
6. **4 处调用传 `useWhitelist` 却配空集合** → 全部改为传入真实的 `whitelistedFolders` / `blacklistedFolders`，避免补上白名单后列表被清空。
7. **`.nomedia` 只查当前目录** → 改为沿祖先链检查，父目录的 `.nomedia` 也能屏蔽子目录。
8. **路径未规范化** → 统一去掉尾部 `/`、忽略大小写，并把 `/sdcard`、`/mnt/sdcard`、`/storage/self/primary` 归一为主存储真实路径。

附带：白名单已开启但列表为空时，按"暂不限制"处理，不再整页空白。

版本号 `1.0.1`，versionCode 1540/1541/1542/1544（universal / v7a / arm64 / x86_64），可直接覆盖 1.0.0 与 1.4.13 安装。

## 1.0.0

首个正式发布版本。在手机版 mpvExtended 1.4.13 基础上重建为手表专用版，并集中修复了文件扫描 / 浏览 / 文件夹选择链路的一批缺陷。

### 手表适配

1. 包名 `com.ricklou.mpv` → `com.ricklou.mpv.watch`（namespace、applicationId、Java 包、manifest 同步）。
2. 应用名 `MPVnext` → `MPVwatch`。
3. manifest 增加 `uses-feature android.hardware.type.watch`。
4. 播放器默认竖屏。
5. 非播放页面顶栏（`BrowserTopBar`）去掉标题 / 路径 / 文件夹名，操作按钮顶部居中。
6. 圆屏硬适配：根容器 `clip(CircleShape)` + 12dp 安全边距；播放器控件层 20dp 内缩；不区分屏幕类型与 DPI，统一按圆屏处理。
7. 全局密度 ×0.65、字体 ×0.85。
8. 默认主题改为深色（不跟随系统）。
9. 默认进度条样式改为标准。
10. `PlayerSheet` 全系列面板（音轨 / 字幕 / 解码器 / 章节 / 倍速）加 20dp 圆屏安全边距。
11. 「正在播放列表」最大高度 0.5 → 0.95，圆屏可全屏展示。
12. 排序弹窗整体缩放（density ×0.65 / fontScale ×0.5），宽度上限 230dp，图标容器 44 → 28dp。
13. 视图模式与布局选择由左右并排改为上下堆叠、各占全宽，窄屏不再截断。
14. 底栏恢复 1.4.13 原始全宽贴底样式，仅收窄图标间隙（`padding(horizontal = 44.dp)`）。

### 文件扫描 / 浏览 / 文件夹选择修复

**卷识别**

15. `StorageVolumeUtils.getVolumePath` 重写为分级解析：公有 `directory` → 隐藏 `getPath()` → 隐藏 `getDirectory()` → UUID 挂载点（`/storage/{uuid}`、`/mnt/media_rw/{uuid}`、`/storage/media/{uuid}`）→ 主存储兜底；成功结果按 UUID 缓存，不再每次调用都吃反射失败。
16. `getExternalStorageVolumes` 不再只按 `isPrimary` 过滤，改为「解析出的路径是否等于主存储路径」判定，避免部分 ROM 把 SD 卡误报为 primary 而被剔除。

**导航行为**

17. 去掉「只剩一个卷就自动下钻」：浏览页、文件选择器、文件夹选择器一律先展示卷列表（显式传入 `initialPath` / `currentPath` 时除外）。
18. `FolderPickerDialog` 真正使用 `currentPath`：路径存在且可读则直接打开该目录，不再永远从内部存储开始；`currentPath` 默认值改为空，未传时展示卷列表。
19. 两个选择器的 Home 按钮由硬编码内部存储改为返回卷列表；返回上一级的逻辑在卷根或路径碎片处收敛到卷列表。

**性能与显示**

20. 卷列表不再递归全盘统计（主存储深度 10 / 外置深度 20），改为轻量返回；需要计数时通过 `getStorageRoots(..., withCounts = true)` 显式开启，打开卷列表不再长时间空白。
21. `"Internal Storage"` 进入 `strings.xml`，新增 `storage_root_internal` 与 `select_storage_location`，补齐 en / zh-CN / zh-TW / zh-SG 四套文案。
22. 树视图与卷列表的根节点改用友好名称（内部存储 / 卷描述），不再显示 `0`、`emulated` 这类路径碎片；`buildParentHierarchy` 也不再为 `/storage`、`/storage/emulated` 生成节点。
23. 外置卷扫描与主存储统一传 `FolderScanFilter`，白名单 / `.nomedia` / 隐藏文件口径一致。
24. 主存储不可读或卷枚举失败时仍返回内部存储入口，不再出现空列表白屏。

### 工程

25. 版本名统一为 `1.0.0`，versionCode 取基数 153 按 ABI 追加（universal 1530、v7a 1531、arm64 1532、x86_64 1534），高于旧版 1.4.13 的 1521–1524，可直接覆盖升级。
26. 签名配置改为从 `keystore.properties` 或 `MPV_KEYSTORE_*` 环境变量读取，缺省回退 debug 签名，仓库内不再包含密钥与绝对路径。

---

# 繁體中文

## 1.0.1

修復白名單 / 黑名單過濾邏輯。此前這套機制有四類結構性問題，實際效果接近「開關存在但不管用」。

1. **白名單按完全相等比對** → 改為按路徑前綴比對：白名單 `/Movies` 覆蓋 `/Movies/2024`；同時把白名單條目的祖先目錄視為「可導覽容器」，否則使用者根本進不去被白名單的目錄。
2. **白名單只在資料夾檢視生效** → `FolderScanFilter` 現在是掃描層唯一判據，樹檢視、資料夾檢視、檔案瀏覽、影片清單、卷計數都走同一套判定。
3. **黑名單只過濾清單展示、不過濾掃描** → `FolderScanFilter` 增加 `useBlacklist` / `blacklist`，在遞迴掃描時剪枝，黑名單裡的目錄不會被掃描、不會出現在任何清單、也不可被「全部播放」帶進播放佇列。
4. **黑名單精確比對** → 與白名單一致改為前綴比對，黑名單父目錄覆蓋其子目錄。
5. **加入黑名單後不生效** → 加入目錄到黑名單時自動開啟「啟用黑名單」開關（該開關預設關閉）。
6. **4 處呼叫傳 `useWhitelist` 卻配空集合** → 全部改為傳入真實的 `whitelistedFolders` / `blacklistedFolders`，避免補上白名單後清單被清空。
7. **`.nomedia` 只查當前目錄** → 改為沿祖先鏈檢查，父目錄的 `.nomedia` 也能遮蔽子目錄。
8. **路徑未正規化** → 統一去掉尾部 `/`、忽略大小寫，並把 `/sdcard`、`/mnt/sdcard`、`/storage/self/primary` 歸一為主儲存真實路徑。

附帶：白名單已開啟但清單為空時，按「暫不限制」處理，不再整頁空白。

版本號 `1.0.1`，versionCode 1540/1541/1542/1544（universal / v7a / arm64 / x86_64），可直接覆蓋 1.0.0 與 1.4.13 安裝。

## 1.0.0

首個正式發布版本。在手機版 mpvExtended 1.4.13 基礎上重建為手錶專用版，並集中修復了檔案掃描 / 瀏覽 / 資料夾選擇鏈路的一批缺陷。

### 手錶適配

1. 套件名 `com.ricklou.mpv` → `com.ricklou.mpv.watch`（namespace、applicationId、Java 套件、manifest 同步）。
2. 應用名 `MPVnext` → `MPVwatch`。
3. manifest 增加 `uses-feature android.hardware.type.watch`。
4. 播放器預設直屏。
5. 非播放頁面頂欄（`BrowserTopBar`）去掉標題 / 路徑 / 資料夾名，操作按鈕頂部置中。
6. 圓屏硬適配：根容器 `clip(CircleShape)` + 12dp 安全邊距；播放器控制層 20dp 內縮；不區分螢幕類型與 DPI，統一按圓屏處理。
7. 全域密度 ×0.65、字體 ×0.85。
8. 預設主題改為深色（不跟隨系統）。
9. 預設進度條樣式改為標準。
10. `PlayerSheet` 全系列面板（音軌 / 字幕 / 解碼器 / 章節 / 倍速）加 20dp 圓屏安全邊距。
11. 「正在播放清單」最大高度 0.5 → 0.95，圓屏可全螢幕展示。
12. 排序彈窗整體縮放（density ×0.65 / fontScale ×0.5），寬度上限 230dp，圖示容器 44 → 28dp。
13. 檢視模式與布局選擇由左右並排改為上下堆疊、各占全寬，窄屏不再截斷。
14. 底欄恢復 1.4.13 原始全寬貼底樣式，僅收窄圖示間隙（`padding(horizontal = 44.dp)`）。

### 檔案掃描 / 瀏覽 / 資料夾選擇修復

**卷識別**

15. `StorageVolumeUtils.getVolumePath` 重寫為分級解析：公有 `directory` → 隱藏 `getPath()` → 隱藏 `getDirectory()` → UUID 掛載點（`/storage/{uuid}`、`/mnt/media_rw/{uuid}`、`/storage/media/{uuid}`）→ 主儲存兜底；成功結果按 UUID 快取，不再每次呼叫都承擔反射失敗。
16. `getExternalStorageVolumes` 不再只按 `isPrimary` 過濾，改為「解析出的路徑是否等於主儲存路徑」判定，避免部分 ROM 把 SD 卡誤報為 primary 而被剔除。

**導覽行為**

17. 去掉「只剩一個卷就自動下鑽」：瀏覽頁、檔案選擇器、資料夾選擇器一律先展示卷清單（顯式傳入 `initialPath` / `currentPath` 時除外）。
18. `FolderPickerDialog` 真正使用 `currentPath`：路徑存在且可讀則直接開啟該目錄，不再永遠從內部儲存開始；`currentPath` 預設值改為空，未傳時展示卷清單。
19. 兩個選擇器的 Home 按鈕由硬編碼內部儲存改為返回卷清單；返回上一級的邏輯在卷根或路徑碎片處收斂到卷清單。

**效能與顯示**

20. 卷清單不再遞迴全盤統計（主儲存深度 10 / 外置深度 20），改為輕量返回；需要計數時透過 `getStorageRoots(..., withCounts = true)` 顯式開啟，開啟卷清單不再長時間空白。
21. `"Internal Storage"` 進入 `strings.xml`，新增 `storage_root_internal` 與 `select_storage_location`，補齊 en / zh-CN / zh-TW / zh-SG 四套文案。
22. 樹檢視與卷清單的根節點改用友善名稱（內部儲存 / 卷描述），不再顯示 `0`、`emulated` 這類路徑碎片；`buildParentHierarchy` 也不再為 `/storage`、`/storage/emulated` 生成節點。
23. 外置卷掃描與主儲存統一傳 `FolderScanFilter`，白名單 / `.nomedia` / 隱藏檔案口徑一致。
24. 主儲存不可讀或卷列舉失敗時仍返回內部儲存入口，不再出現空清單白屏。

### 工程

25. 版本名統一為 `1.0.0`；versionCode 取基數 153 按 ABI 追加（universal 1530、v7a 1531、arm64 1532、x86_64 1534），高於舊版 1.4.13 的 1521–1524，可直接覆蓋升級。
26. 簽章配置改為從 `keystore.properties` 或 `MPV_KEYSTORE_*` 環境變數讀取，缺省回退 debug 簽章，倉庫內不再包含密鑰與絕對路徑。
