# MPV-Android-Watch (MPVwatch)

An **mpv player built for round Android watches**.
Languages: **[English](#english) · [简体中文](#简体中文) · [繁體中文](#繁體中文)**

---

# English

**MPVwatch** is an mpv player purpose-built for round Android watches. It is based on [mpvExtended](https://github.com/marlboro-advance/mpvex) (the mpv-android branch) and adapted for a **466×466 @320 dpi** round display.

- Package: `com.ricklou.mpv.watch` · Version: **1.0.1**
- Licensed under **Apache License 2.0**.

<p align="center">
  <img src="docs/screenshot.jpg" width="360" alt="MPVwatch interface">
</p>

## Highlights

### mpv engine

- Decodes mainstream audio/video formats, with subtitles, multiple audio tracks, playback speed, chapters, filters, background playback and network streaming.
- Prebuilt libmpv is bundled as `app/libs/mpv-android-lib-v0.0.1.aar`, so there is no need to compile native code yourself.

### Round-screen hard adaptation

- The root container is clipped with `CircleShape` plus a 12 dp safe margin, and the player control layer is inset by 20 dp, so nothing is hidden behind the watch edge.
- The top bar drops the title / path / folder name and centers the action buttons inside the curved safe area.
- Global density ×0.65 and font scale ×0.85 keep text and icons inside the 466×466 round screen.
- Defaults to dark theme, portrait orientation and the standard progress bar.

### Media library and storage

- Tree view / folder view, sorting, hidden files, `.nomedia` and whitelist browsing.
- Fixed storage-flow stability: multi-volume recognition, SD card / USB drive entries, the folder picker and volume-list performance.
- Blacklist/whitelist now actually work: both match by path prefix across every view, and adding a blacklist entry enables it automatically. Version 1.0.1 fixes eight structural problems (see [CHANGELOG.md](CHANGELOG.md)).

## If file access cannot be granted

If you cannot grant file access, the grant fails, or the permission is lost again later (some Wear OS ROMs reset it periodically), run the following commands through `adb shell`:

```bash
adb shell pm disable com.google.android.wearable.frameworkpackagestubs
adb shell appops set com.ricklou.mpv.watch 87 allow
adb shell appops set com.ricklou.mpv.watch 92 allow
adb shell appops set com.ricklou.mpv.watch 59 allow
adb shell appops set com.ricklou.mpv.watch 60 allow
adb shell appops set com.ricklou.mpv.watch 97 ignore
adb shell appops set com.ricklou.mpv.watch 98 ignore
```

## Building

Requires JDK 17 and Android SDK 36 (build-tools 36.0.0).

```bash
# Point to your local SDK
echo "sdk.dir=/path/to/android-sdk" > local.properties

# Optional signing; without it the release falls back to the debug key
cp keystore.properties.example keystore.properties
# Edit keystore.properties: storeFile / storePassword / keyAlias / keyPassword

# Build the standard release (three ABIs + universal)
./gradlew :app:assembleStandardRelease
```

Signing can also be supplied through environment variables for CI: `MPV_KEYSTORE_FILE`, `MPV_KEYSTORE_PASSWORD`, `MPV_KEY_ALIAS`, `MPV_KEY_PASSWORD`. No signing key is included in this repository.

## License and acknowledgments

- Upstream: [mpvExtended](https://github.com/marlboro-advance/mpvex) / [mpv-android](https://github.com/mpv-android/mpv-android) / [libmpv](https://github.com/mpv-player/mpv).
- This project keeps the upstream license, see [LICENSE](LICENSE) (Apache License 2.0), and retains the original copyright notices.

---

# 简体中文

**MPVwatch** 是专为安卓圆形手表打造的 mpv 播放器。它基于 [mpvExtended](https://github.com/marlboro-advance/mpvex)（mpv-android 分支）改造，面向 **466×466 @320dpi** 圆形表盘适配。

- 包名：`com.ricklou.mpv.watch` · 版本：**1.0.1**
- 许可证：**Apache License 2.0**。

<p align="center">
  <img src="docs/screenshot.jpg" width="360" alt="MPVwatch 界面">
</p>

## 亮点

### mpv 内核

- 解码主流音视频格式，支持字幕、多音轨、倍速、章节、滤镜、后台播放、网络串流。
- 预编译 libmpv 已打包为 `app/libs/mpv-android-lib-v0.0.1.aar`，无需自行编译 native。

### 圆屏硬适配

- 根容器以 `CircleShape` 裁切并加 12dp 安全边距，播放器控件层内缩 20dp，四周不被表盘边缘遮挡。
- 顶栏去掉标题 / 路径 / 文件夹名，操作按钮顶部居中，贴合圆弧安全区。
- 全局密度 ×0.65、字体 ×0.85，466×466 圆屏下文字与图标不溢出。
- 默认深色主题、默认竖屏、默认标准进度条。

### 媒体库与存储

- 支持树视图 / 文件夹视图、排序、隐藏文件、`.nomedia`、白名单等浏览能力。
- 修复存储流程稳定性：多卷识别、SD 卡 / U 盘入口、目标文件夹选择器、卷列表性能。
- 黑白名单真正生效：按路径前缀匹配、覆盖所有视图，添加黑名单后自动启用。1.0.1 修复了八类结构性问题（见 [CHANGELOG.md](CHANGELOG.md)）。

## 无法授权文件访问时

如果无法授权文件访问、授权失败，或授权后又定时丢失（部分 Wear OS 系统会周期性重置权限），请通过 `adb shell` 执行以下命令：

```bash
adb shell pm disable com.google.android.wearable.frameworkpackagestubs
adb shell appops set com.ricklou.mpv.watch 87 allow
adb shell appops set com.ricklou.mpv.watch 92 allow
adb shell appops set com.ricklou.mpv.watch 59 allow
adb shell appops set com.ricklou.mpv.watch 60 allow
adb shell appops set com.ricklou.mpv.watch 97 ignore
adb shell appops set com.ricklou.mpv.watch 98 ignore
```

## 构建

需要 JDK 17 与 Android SDK 36（build-tools 36.0.0）。

```bash
# 指向本地 SDK
echo "sdk.dir=/path/to/android-sdk" > local.properties

# 可选签名；缺省时 release 回退到 debug 签名
cp keystore.properties.example keystore.properties
# 编辑 keystore.properties：storeFile / storePassword / keyAlias / keyPassword

# 编译标准发行版（三架构 + universal）
./gradlew :app:assembleStandardRelease
```

签名也可通过环境变量提供，适合 CI：`MPV_KEYSTORE_FILE`、`MPV_KEYSTORE_PASSWORD`、`MPV_KEY_ALIAS`、`MPV_KEY_PASSWORD`。仓库内不包含任何签名密钥。

## 许可与致谢

- 上游：[mpvExtended](https://github.com/marlboro-advance/mpvex) / [mpv-android](https://github.com/mpv-android/mpv-android) / [libmpv](https://github.com/mpv-player/mpv)。
- 本项目沿用上游许可证，见 [LICENSE](LICENSE)（Apache License 2.0），并保留原有版权声明。

---

# 繁體中文

**MPVwatch** 是專為 Android 圓形手錶打造的 mpv 播放器。它基於 [mpvExtended](https://github.com/marlboro-advance/mpvex)（mpv-android 分支）改造，針對 **466×466 @320dpi** 圓形錶盤進行支援。

- 套件名稱：`com.ricklou.mpv.watch` · 版本：**1.0.1**
- 授權條款：**Apache License 2.0**。

<p align="center">
  <img src="docs/screenshot.jpg" width="360" alt="MPVwatch 介面">
</p>

## 亮點

### mpv 核心

- 解碼主流音訊/視訊格式，支援字幕、多音軌、播放速度、章節、濾鏡、背景播放、網路串流。
- 預先編譯的 libmpv 已打包為 `app/libs/mpv-android-lib-v0.0.1.aar`，無需自行編譯 native 程式。

### 圓屏硬體支援

- 根容器以 `CircleShape` 裁切並加上 12dp 安全邊距，播放器控制層內縮 20dp，四周不會被手錶邊緣遮蔽。
- 頂端列移除標題 / 路徑 / 資料夾名稱，將操作按鈕置頂居中，貼合圓弧安全區域。
- 全局密度 ×0.65、字型 ×0.85，在 466×466 圓屏下文字與圖示不會溢出。
- 預設採用深色主題、直向螢幕與標準進度列。

### 媒體庫與儲存空間

- 支援樹狀檢視 / 資料夾檢視、排序、隱藏檔案、`.nomedia`、白名單等瀏覽功能。
- 修復儲存流程穩定性：多卷辨識、SD 卡 / USB 隨身碟入口、目標資料夾選擇器、卷清單效能。
- 黑名單/白名單真正生效：依路徑前綴比對、涵蓋所有檢視，新增黑名單後自動啟用。1.0.1 修復了八類結構性問題（見 [CHANGELOG.md](CHANGELOG.md)）。

## 無法授權檔案存取時

如果無法授權檔案存取、授權失敗，或授權後又定時遺失（部分 Wear OS 系統會週期性重設權限），請透過 `adb shell` 執行下列指令：

```bash
adb shell pm disable com.google.android.wearable.frameworkpackagestubs
adb shell appops set com.ricklou.mpv.watch 87 allow
adb shell appops set com.ricklou.mpv.watch 92 allow
adb shell appops set com.ricklou.mpv.watch 59 allow
adb shell appops set com.ricklou.mpv.watch 60 allow
adb shell appops set com.ricklou.mpv.watch 97 ignore
adb shell appops set com.ricklou.mpv.watch 98 ignore
```

## 建置

需要 JDK 17 與 Android SDK 36（build-tools 36.0.0）。

```bash
# 指向本機 SDK
echo "sdk.dir=/path/to/android-sdk" > local.properties

# 選擇性簽章；未設定時 release 退回 debug 金鑰
cp keystore.properties.example keystore.properties
# 編輯 keystore.properties：storeFile / storePassword / keyAlias / keyPassword

# 建置標準發行版（三種 ABI + universal）
./gradlew :app:assembleStandardRelease
```

簽章亦可透過環境變數提供，適合 CI：`MPV_KEYSTORE_FILE`、`MPV_KEYSTORE_PASSWORD`、`MPV_KEY_ALIAS`、`MPV_KEY_PASSWORD`。repository 內不含任何簽章金鑰。

## 授權與致謝

- 上游：[mpvExtended](https://github.com/marlboro-advance/mpvex) / [mpv-android](https://github.com/mpv-android/mpv-android) / [libmpv](https://github.com/mpv-player/mpv)。
- 本專案沿用上游授權，見 [LICENSE](LICENSE)（Apache License 2.0），並保留原始版權聲明。

---

## Donate

**English:** If you would like to donate to me:

**简体中文：** 如果你想捐赠支持我：

**繁體中文：** 如果你想捐贈支持我：

- USDT (BEP20): `0xf411865df639a6c39ba628856c4b193a3f7779a0`
- USDT (TRC20): `TCcHxQaE9As3a2nUBPYXXgue4HsPeHot8s`
- USDT (ERC20): `0xf411865df639a6c39ba628856c4b193a3f7779a0`
- HKD (FPS): Bank `930 EPAYLINKS TECHNOLOGY CO., LIMITED`; Account `ricklou2@outlook.com`
