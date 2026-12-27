# X200s 调度（Android 原生版）

**v1.0.4** · 面向 vivo X200s（天玑 9400+ / OriginOS 6）的本地性能调度应用

一个 APK 完成 X200s 调度：Kotlin + Jetpack Compose 控制台 + 同一 APK 内的
`app_process` root 守护。不装 Scene，不读 Scene 的配置或数据库，不注册 Android Service / WorkManager。
仅申请 `INTERNET` 权限用于在线检查更新与下载 APK；调度本身完全在本机运行。

> 个人设备适配项目，非 vivo / MediaTek 官方项目。需要 KernelSU / APatch / Magisk root。

## 功能点

- **运行概览**：调度总开关、当前档位与生效档位、四档快速切换；内存 / 交换分区、
  GPU 频率与负载、进程负载 Top 5、8 个 CPU 核心的占用圆环（每核 %、当前频率、范围）、
  功率 / Android 版本 / 电量电压 / 已开机时间 / 电池温度 / 充电状态六格指标。
- **调度策略**：省电 / 均衡 / 性能 / 满血四档全局档位，自定义档位编辑，恢复默认；
  调度策略体检卡；调度控制卡下可独立开关 CPU 6 / CPU 7，也可恢复跟随档位。
- **在线更新（OTA）**：概览页底部可选择正式版 / 测试版频道，读取 `raw.githubusercontent.com` 上的 `update.json`，比较版本、下载 APK、校验 SHA-256 后通过 root 静默安装。安装包由同一域名的 `dist/` 提供（Release 附件供手动下载），避免部分移动网络能读清单却连不上 `github.com` 下载域名；下载失败会清掉等待状态，可直接重试。默认清单地址见 `OtaClient.DEFAULT_URL`。
- **冷启动保护**：新进程冷启动后最长 5 秒的分级启动窗口——先均衡档起跑，按 CPU 负载 / 核心触顶升性能档，首帧绘完立即退出。
- **应用策略**：本地已安装应用列表（搜索、分类筛选、系统应用筛选、应用图标）、
  每应用的模式下拉（跟随全局 / 智能·推荐 / 四档）、手动添加包规则。
  内置 **16 类 / 183 个包名**的智能推荐分类，可给分类添加应用（16 类下拉选分类，
  搜应用名或包名），也支持直接按包名添加；自定义分类优先于内置分类。
- **专项优化**：四张开关卡 — 相机/相册丝滑白名单、短视频省电、音乐后台小核化、
  游戏专属优化。按前台应用自动套用，不改全局档位，离开优化范围即恢复。
- **曲线**：只保留放电的负半轴，**0 W 在底部、耗电越大越往上**（按生效档位着色，5 点加权平滑）；横轴为上次充电结束后的放电时间，10 个刻度，单位随时长自动变 秒/分钟/小时；另有调度策略时间线、应用使用时间、最近调度切换、power_log 查看。
- **主题**：浅色 / 深色两套配色，随系统切换；四页统一页头、卡片和字号层级。
- **无 root 基础模式**：只读显示运行概览与曲线，调度策略 / 应用策略锁定并提示授权。

## 调度策略

### 定档顺序（effectiveMode）

1. Activity 规则（`activityRules`，兼容原模块的 Activity 级兜底）。
2. 应用包规则（`appRules`）。
3. 智能推荐（`smartEnabled` 时，按应用所属分类的推荐档位）。
4. 全局档位（`activeMode`）。

先由上面四级定出 **effectiveMode**，再由下面的专项/特殊状态选择实际刷入的配置。
专项优化不改变 `effectiveMode`——它是在定档之后叠加的一层。

### 实际配置选择顺序（tick）

1. **熄屏（inactive）**：屏幕关闭 → `INACTIVE_PROFILE`。
2. **游戏专属优化**：`sceneGame` 开启且前台是 24 个内置游戏包名之一，或分类为
   `Game` / `GenshinImpact` → 该 effectiveMode 对应的 `GAME_PROFILES`。
3. **专项优化**：`sceneProfileFor` 命中相机/相册、短视频、音乐，且 effectiveMode 为
   省电或均衡、没有显式 Activity / 应用规则 → 对应专项配置。
4. 否则：`allProfiles(activeMode)[effectiveMode]`（四档全局 / 自定义档）。

以上算出 normal 后，若冷启动保护命中（只对 effectiveMode 为省电/均衡生效），会用
`startupBoostProfile(normal, tier)` 的候选覆盖：tier 1 = 均衡档，tier 2 = 性能档；详见《冷启动保护》一节。

### 全局四档

CPU 三簇按 CPU0 / CPU4 / CPU7 分簇列值；CPU 下限四档统一为
`339000 / 622000 / 798000`（kHz）。

| 档位 | CPU 三簇上限（MHz） | GPU 上限 | DDR 下限 | cpuset 前台 | cpuset top-app | core6 / core7 |
|---|---:|---:|---:|---|---|---|
| `powersave` 省电 | 1400 / 1300 / 1400 | 36 | 754000000 | 0-5 | 0-5,7 | 关 / 开 |
| `balance` 均衡 | 1800 / 2100 / 2100 | 24 | 754000000 | 0-7 | 0-7 | 开 / 开 |
| `performance` 性能 | 2100 / 2500 / 2700 | 8 | 2067000000 | 0-7 | 0-7 | 开 / 开 |
| `fast` 满血 | 2200 / 2800 / 3100 | 6 | 2067000000 | 0-7 | 0-7 | 开 / 开 |
| `pedestal` 底座（隐藏兼容档） | 2400 / 3000 / 3200 | 6 | 2067000000 | 0-7 | 0-7 | 开 / 开 |

`pedestal` 是原模块的隐藏第五档：不在 UI 的档位选择器里显示，`setMode` 仍接受
`activeMode=pedestal`，显示名为「底座」。另支持新建/删除自定义档（自定义档不能覆盖内置档）。

### 专项优化（4 类，默认全开）

| 专项 | 命中 | CPU 三簇上限（MHz） | GPU | DDR 下限 | cpuset 前台 / top-app | core6 / core7 |
|---|---:|---:|---:|---:|---|---|
| 相机/相册丝滑白名单 | 包名 `com.android.camera` / `com.vivo.gallery` 或分类 `Camera` | 2100 / 2500 / 2700 | 6 | 2067000000 | 0-7 / 0-7 | 开 / 开 |
| 短视频省电 | 分类 `ShortVideo` | 1300 / 1300 / 1300 | 38 | 754000000 | 0-3 / 0-5 | 关 / 关 |
| 音乐后台小核化 | 分类 `Music` | 1300 / 1300 / 1300 | 38 | 754000000 | 0-3 / 0-3 | 关 / 关 |
| 游戏专属优化 | `sceneGame` 且 24 个内置游戏包名 / 分类 `Game`、`GenshinImpact` | 见下表 | 5 | 754000000 | 0-7 / 0-7 | 开 / 开 |

前三个专项的 CPU 下限均为 `339000 / 622000 / 798000`，并只在无显式规则且
effectiveMode 是省电或均衡时生效；其余情况回落普通档位表。

**游戏专属 · 按 effectiveMode 取 CPU 三簇上限（MHz）**

| effectiveMode | CPU 三簇上限（MHz） |
|---|---:|
| `powersave` | 1400 / 1800 / 2000 |
| `balance` | 1800 / 2100 / 2300 |
| `performance` | 2100 / 2500 / 2700 |
| `fast` | 2200 / 2800 / 3100 |
| `pedestal` | 2400 / 3200 / 3400 |

游戏表 CPU 下限统一 `339000 / 622000 / 798000`，GPU 上限 5、DDR 下限 754000000、
cpuset 全 0-7、core6/core7 开。24 个内置游戏包名见
`app/src/main/java/com/x200s/smartgov/control/core/ExtraProfiles.kt` 的 `GAME_PACKAGES`。

### 熄屏与启动 seed

- **inactive**：熄屏时（屏幕状态读取/回退 `dumpsys power`）不分档统一使用
  CPU 上限 `1100000 / 1100000 / 1000000`、GPU 42、DDR 754000000、cpuset 0-7。
  亮屏后自动回到当前档位。
- **boot seed**：`bootSeedProfile(config)` 按 `activeMode` 从同一张 profile 表生成，
  不另存手写数值。

### 冷启动保护（startupGuard）

- **开关**：`startupGuard` 默认开，`startupGuardMs` 默认 5000 ms。调度策略页「冷启动保护」卡片可开关并显示「冷启动保护中 · 均衡档 / 性能档 · 剩 N 秒」。
- **事件判定**：每 tick 读 `/proc` 的包名 → `ProcessIdentity(pid, startTicks)`；前台包首次出现，或同包的 pid / starttime 变了，才判为新进程冷启动（首个快照回退 `readProcessAgeMs` 的 3 秒口径），launcher 除外。
- **tier 1**：`STARTUP_WARMUP_PROFILE` = 均衡档 `DEFAULT_PROFILES["balance"]`。窗口内前 1000 ms 固定 tier 1，只在 effectiveMode 为省电 / 均衡时启用，不会把性能 / 满血档降级。
- **tier 2**：1000 ms 后，若 `readCpuLoadPct() >= 70%` 或 `startupCapHits >= 2`（当前频率 ≥ 上限 98% 的核数），用 `STARTUP_BOOST_PROFILE` = 性能档；`startupBoostProfile(normal, tier)` 只在候选 CPU 上限总和更高时采用候选。
- **首帧退场**：elapsed ≥ 200 ms 后每 tick 解析 `dumpsys activity activities` 的 topResumedActivity 同块，`allDrawn=true` 且 `nowVisible=true` 立即结束；`startupGuardMs` 到点是硬封顶。
- **状态 / API**：`sceneApplied="startup_boost"`（显示名「冷启动保护」）、`startupGuardActive`、`startupGuardTier`、`startupGuardRemainMs`；`setStartupGuard {enabled, ms 0..60000}`；`resetBaseline` 恢复 startupGuard=true / startupGuardMs=5000。

### 智能推荐分类

`BuiltinApps` 内置 16 类 183 个包名，`recommendedModeForCategory` 的映射：

- **performance（性能）**：`Game` 游戏、`GenshinImpact` 原神、`CPUBenchmark` CPU 跑分、`GPUBenchmark` GPU 跑分。
- **powersave（省电）**：`ShortVideo` 短视频、`Video` 视频、`Reader` 小说阅读、`Music` 音乐、`IM` 社交、`Launcher` 桌面、`ScrollOpt` 滑动优化、`WhiteList` 白名单。
- **balance（均衡）**：`Camera` 相机、`Nav` 地图导航、`Scanner` 扫码、`MiniProgram` 小程序。

未分类应用跟随全局档位。应用策略页的「＋ 给分类添加应用」会写入
`appCategories: { packageName: category }`，覆盖内置分类，并同时影响智能推荐和
专项优化的分类判断；也可在弹窗里移除自定义分类。

### 数值说明

- CPU 频率单位为 kHz，表中换算为 MHz；GPU 是原模块的频段档位编号；
  `ddrMin` 沿用原模块的原始整数。
- 按 13 号重审稿 §3.1 的定义纠错：`performance`、`fast`、相机专项的 CPU 下限
  从 `700000 / 800000 / 798000` 统一回 `339000 / 622000 / 798000`；
  游戏档的 CPU ceiling 修正为不低于同档 app 表；未做无实测依据的 OPP 调整。
- 数值是 static 的 `scaling_max_freq` 天花板，不代表持续性能；具体以设备 sysfs 回读为准。

## 架构

- `MainActivity.kt`、`AppViewModel.kt` — Jetpack Compose 四页 UI：运行概览 / 调度策略 / 应用策略 / 曲线。
- `core/SchedulerModels.kt`、`core/ExtraProfiles.kt` — `ModeProfile` / `ControlConfig` /
  `DaemonState` 与四档、专项、游戏、inactive、pedestal 的 profile 表、`SchedulerPolicy` 决策。
- `core/SchedulerEngine.kt` — 每秒 tick：`ForegroundResolver` → `resolveMode` → `sceneProfileFor`
  → `SysfsController.apply`；处理 `setMode` / `setAppRule` / `setAppCategory` / `setSceneOptimization` 等 IPC。
- `core/SysfsController.kt` — 读 CPU 频率、GPU `gpu_utilization`/`current_freqency`、
  DDR、电量、温度、核心在线；写各节点并在停用时还原原值。
- `core/ConfigStore.kt` — `/data/adb/x200s_control/config.json`（daemon 唯一 writer）、
  `state.json`、`original.json`、`daemon.log`、`power_log.csv`、`timeline_log.csv`。
- `core/DaemonServer.kt` / `DaemonClient.kt` / `DaemonMain.kt` — LocalSocket abstract name
  `x200s_control`，每行一个 JSON；root 守护由 `/data/adb/service.d/x200s_control.sh` 开机拉起：
  `app_process -Djava.class.path=$APK /system/bin com.x200s.smartgov.control.daemon.DaemonMain`。
- `core/BasicStateReader.kt` — `/proc/meminfo`、`/proc/stat` 差分、`top`（su）、电量电压等基础采样。

默认 1 秒 tick；`power_log.csv` 只在非充电时记录（充电中不采样，只留一条充电开始标记），
`timeline_log.csv` 每秒记录（充电时照常，滚动保留最近 7200 行）。功率是
`voltage_now × current_now` 的电池端估算，Charging 为正、Discharging 为负。

## 构建

要求：Android SDK 37、JDK 17+（本机用 JDK 21）、Gradle 9.8.0。

```powershell
# Windows PowerShell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleRelease
```

也可以在已安装 Gradle 的环境中直接执行 `gradle :app:assembleDebug`。

- 依赖版本：AGP 9.5.3（内置 Kotlin）、Compose BOM 2026.08.00、Kotlin Compose plugin 2.5.0。
- `compileSdk = 37`、`targetSdk = 37`、`minSdk = 29`，`applicationId = com.x200s.smartgov.control`。
- `release` 开启 R8（`isMinifyEnabled` / `isShrinkResources`）、`android.enableR8.fullMode=true`、
  `abiFilters += "arm64-v8a"`；当前 `release` 的 signingConfig 指向本地 debug 签名，仅作个人构建。
- 仓库包含主代码、单元测试与构建配置：`app/src/main/**`、`app/src/test/**`、Gradle 文件、`CHANGELOG.md`、`update.json`、`README.md`；`dist/` 仅保留 OTA 当前版本的已签名 APK，供 raw 线路分发，不包含历史开发文档和截图。`update.json` 的版本、大小、SHA-256 必须与 `dist/` 中同一文件一致。
- `app/proguard-rules.pro` 显式保留 `com.x200s.smartgov.control.daemon.DaemonMain`：它由 `app_process` 反射启动，不是 Android 组件，R8 不能裁掉。

## 使用

1. 安装并打开 **X200s 调度**，在 KernelSU / APatch / Magisk 管理器里给「X200s 调度」root 权限。
2. 运行概览页点「安装调度守护」，再打开「调度总开关」；停用会还原原值。
3. 在「调度策略」页选全局档位；在「应用策略」页配置智能推荐、应用包规则或专项优化。
4. 修改 sysfs 会立即影响设备；这是针对 vivo X200s / OriginOS 6 的本地个人适配项目，
   其他机型 / 内核节点可能不同，先确认再使用。本仓库未附 LICENSE；引用或再分发前请确认第三方内容各自的权利。
