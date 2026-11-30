# 更新记录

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
