# 俄罗斯方块 (OfflineTetris)

[![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024--35)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Offline](https://img.shields.io/badge/Offline-100%25%20No%20Internet-0F766E)](#纯离线与零权限说明)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

一款手感扎实、**零网络权限、纯离线运行**的 Android 原生俄罗斯方块游戏（Kotlin + Jetpack Compose）。内置规范 SRS 旋转踢墙与 7-Bag 发牌引擎、离线合成复古音效、三套视觉主题，并提供完整的**卸载重装留存与换机迁移**对战数据保存方案。

**[下载 Android 安装包（APK，约 10.3 MB）](https://github.com/myh1203142548-alt/Android-OfflineTetris/releases/download/v1.0.0/OfflineTetris-1.0.0.apk)**

支持 Android 7.0 及以上设备，无需登录 GitHub 即可下载。

---

## 界面预览

| 首页与模式选择 | 对局与幽灵投影 | 暂停遮罩与实时统计 |
| :---: | :---: | :---: |
| ![首页与模式选择](docs/screenshots/home.png) | ![对局与幽灵投影](docs/screenshots/game_active.png) | ![暂停遮罩与实时统计](docs/screenshots/pause_overlay.png) |

| 本地对战记录 | 数据备份与换机迁移 | 恢复预览与智能合并 |
| :---: | :---: | :---: |
| ![本地对战记录](docs/screenshots/match_history.png) | ![数据备份与换机迁移](docs/screenshots/backup_migration.png) | ![恢复预览与智能合并](docs/screenshots/restore_preview.png) |

---

## 核心特性

### 1. 纯本地现代规范俄罗斯方块引擎
- **三种玩法模式**：经典无尽（速度随消行提升，支持 1–15 级起始难度）、40 行竞速（最快速度消除 40 行）、2 分钟限时（120 秒内挑战极限得分）。
- **规范随机与旋转**：采用 **7-Bag 公平随机发牌器**与完整 **SRS 旋转及踢墙偏移表**（含 I 型方块与左右墙踢墙），避免极端卡手。
- **进阶操作与计分**：支持暂存（Hold）、幽灵落点投影、延迟锁定（最多 15 次移动/旋转重置）、硬降光束轨迹，以及 **T-Spin、四连消（Tetris）、背靠背（B2B）、连击（Combo）与全消（Perfect Clear）** 计分与 20 级速度曲线。

### 2. 舒适操控与离线视听体验
- **双模式触控 + 外接键盘**：底部街机按钮支持长按连发（DAS/ARR）与轻微触感震动；棋盘支持轻点旋转、左右滑移动、下滑软降、快划硬降；外接键盘支持方向键 / `WASD` / `Z` / `X` / `Space` / `C` / `P`。
- **三套视觉主题**：深空霓虹（深色霓虹质感）、经典掌机（复古 LCD 绿屏方块）、极简日间（清爽浅色），状态栏与导航栏图标明暗随主题自动适配。
- **离线合成音效与自动续玩**：通过 `AudioTrack` 静态缓冲实时合成 16-bit PCM 复古音效，无需任何音频资源文件；切后台自动暂停并保存当前棋盘进度，重启应用后在主页显示「继续上次对局」。

### 3. 三重离线对战数据保存与换机迁移
确保玩家在**卸载重装**或**更换新手机**时保留完整对战数据（包含各模式最高纪录、累计统计、最近 200 局对战历史记录、主题与偏好设置、当前未完成对局）：
1. **系统级自动备份与换机直传规则**：已配置 `backup_rules.xml` 与 `data_extraction_rules.xml`，纳入 `offline_tetris_prefs.xml`，支持 Android 云备份与官方换机工具（`<device-transfer>`）。
2. **本地存档文件导出 / 分享 / 导入（SAF + FileProvider）**：无需存储权限，通过系统文件选择器导出带时间戳的 `.json` 存档文件，或一键分享发送至新手机后导入恢复。
3. **离线迁移码（`TETRIS1:`）**：基于纯 Kotlin Base64 + GZIP 压缩 + CRC32 校验编码为纯文本迁移码，可复制保存到备忘录或微信文件传输助手，卸载重装或换机后粘贴即可恢复。
4. **CRC32 完整性校验与幂等智能合并**：恢复前校验数据完整性并弹出预览窗口，支持 **智能合并（推荐，按记录 ID 自动去重并保留双方更高纪录）** 与 **完全覆盖**。

---

## 纯离线与零权限说明

俄罗斯方块不申请 `INTERNET`、`ACCESS_NETWORK_STATE` 或任何运行时存储读写权限。所有游戏计算、音效合成、对战记录保存与备份恢复均完全在设备本地完成，不收集或上传任何用户数据。

---

## 下载与安装

点击 [下载 OfflineTetris-1.0.0.apk](https://github.com/myh1203142548-alt/Android-OfflineTetris/releases/download/v1.0.0/OfflineTetris-1.0.0.apk)，支持 Android 7.0 / API 24 及以上设备，直接安装即可，下载过程无需登录 GitHub。也可以前往 [v1.0.0 Release 发布页](https://github.com/myh1203142548-alt/Android-OfflineTetris/releases/tag/v1.0.0) 下载。  
如需验证文件完整性，可比对 Release 附带的 [SHA256SUMS.txt](https://github.com/myh1203142548-alt/Android-OfflineTetris/releases/download/v1.0.0/SHA256SUMS.txt)：

```bash
shasum -a 256 OfflineTetris-1.0.0.apk
```

---

## 项目结构

```text
.
├── app/
│   ├── build.gradle.kts              # 模块构建与可选 Release 签名配置
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml   # 零网络权限 + 系统备份规则 + FileProvider
│       │   ├── java/com/offline/tetris/
│       │   │   ├── MainActivity.kt
│       │   │   ├── game/             # Tetromino, BagRandomizer, GameModels, TetrisEngine
│       │   │   ├── data/             # TetrisSettings, SimpleJson, TetrisBackupCodec, TetrisStorage, SoundEngine
│       │   │   └── ui/               # Theme, MiniPiecePreview, BoardCanvas, ControlDeck, HomeScreen, GameScreen, Dialogs, TetrisViewModel
│       │   └── res/                  # 图标（含 API 24-25 PNG 兼容图标）、主题、backup_rules.xml、data_extraction_rules.xml、file_paths.xml
│       └── test/java/com/offline/tetris/
│           ├── game/TetrisEngineTest.kt
│           └── data/TetrisBackupCodecTest.kt
├── docs/screenshots/                 # 应用运行截图
├── gradle/wrapper/
├── keystore.properties.example       # 正式签名配置模板
├── CHANGELOG.md
├── LICENSE
├── build.gradle.kts
└── settings.gradle.kts
```

---

## 本地构建与测试

### 环境要求
- JDK 17
- Android SDK（`compileSdk 35`、`minSdk 24`、`targetSdk 35`）
- Gradle 8.11.1（仓库已内置 `gradlew` Wrapper）

### 常用命令

```bash
# 运行全部 JVM 单元测试（共 22 项）
./gradlew testDebugUnitTest

# 构建 Debug 安装包
./gradlew assembleDebug

# 构建 Release 安装包（未配置 keystore.properties 时自动使用默认签名）
./gradlew assembleRelease
```

### 使用自定义正式密钥签名

1. 将 `keystore.properties.example` 复制为 `keystore.properties`（已被 `.gitignore` 忽略）。
2. 填入你的密钥文件路径、别名与密码：
   ```properties
   storeFile=release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=YOUR_KEY_ALIAS
   keyPassword=YOUR_KEY_PASSWORD
   ```
3. 执行 `./gradlew assembleRelease`，输出产物位于 `app/build/outputs/apk/release/app-release.apk`。

---

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
