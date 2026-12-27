# 更新日志

## v1.0.4 — 2026-12-27

### 修复 · OTA 移动网络可达性与失败重试

- **安装包改走可达线路**：`update.json` 的 `apkUrl` 改为与清单同域的 `raw.githubusercontent.com/.../dist/app-release-r8-v1.0.4.apk`，同时保留 Release 附件供手动下载。真机实测能读到 v1.0.3 清单，但 `github.com:443` 下载连接 8 秒超时；v1.0.4 调整分发域名。
- **下载失败可重试**：`downloadOta` 失败时清除残留的“正在下载”提示；`OtaCard` 检查成功后即使下载或安装报错，也保留版本信息、错误原因与「下载并安装」按钮，不再误显示“检查失败”。
- 承接 v1.0.3 的功率曲线方向修正：0 W 底部，耗电越大越往上；OTA 下载仍强制 SHA-256 一致后才通过 root 安装。

### 验证

- versionCode 106 / versionName 1.0.4；48/48 单元测试通过，Android lint 0 errors；R8 release 2,264,135 bytes，SHA-256 `41938930878B6E293FCBAC63402E75BB71B7E28EC2472BDB6D38AE61DE317FB4`，v2 签名验证通过。

## v1.0.3 — 2026-12-27

### 修复 · 功率曲线方向与 OTA 部署

- **功率曲线改为向上表示耗电**：去掉正半轴后，纵轴从上到下为 `-最大耗电 → … → 0 W`，`0 W` 固定在底部，耗电越大曲线越往上；充电正功率点不再影响量程。对应“只去掉下半部分，保留上半部分负功率”的原意。
- 横轴保持 10 个刻度，标签按真实采样跨度计算，单位随时长自动用秒 / 分钟 / 小时；曲线说明同步改写。
- 发布仓库补齐 `update.json`（正式版 / 测试版），客户端能检查到 1.0.3（105）并校验安装包。**已知问题**：Release 的 `github.com` 下载域名在真机移动网络连接超时，且下载失败后界面残留等待状态；已在 v1.0.4 修复。
- 新增 `PowerChartGeometryTest`：验证 0 W 在底、耗电增大向上、正功率点不挤占放电量程、量程下限与越界钳制。

### 包含 v1.0.2 的全部改动

- **CPU 6 / CPU 7 独立开关**：调度控制卡下可分别开关，写入后回读 sysfs；显示跟随档位或手动覆盖，可一键恢复自动。
- **界面微调**：指标卡文字不截断，系统版本分两行显示 Android 与 OriginOS 版本，核心占用百分比居中，GPU 频率缩小，运行日志默认折叠、点击才读取，OTA 状态独占一行避免按钮折行。
- **R8 构建修复**：保留 `DaemonMain` 反射入口，防止压缩后的 release 启动守护时报 `ClassNotFoundException`。

### 验证

- versionCode 105 / versionName 1.0.3；48/48 单元测试通过，Android lint 0 errors；debug 与 R8 release 均构建成功。
- 真机确认功率曲线方向、0 W 底部基线、10 个时间刻度与完整说明文字。

## v1.0.2 — 2026-12-27

### 新增 · 在线更新与控制增强

- **在线更新（OTA）**：概览页底部新增更新卡，支持正式版 / 测试版频道、检查更新、下载并安装；下载内容按 `update.json` 的 SHA-256 校验，成功后将 APK 临时复制到 `/data/local/tmp` 并通过 root 执行 `pm install -r`。
- **CPU 6 / CPU 7 独立在线开关**：新增 `core6Override` / `core7Override`；未覆盖时跟随档位，手动覆盖时仅改对应核心在线状态，不改变 CPU / GPU 频率上限。
- **界面更新**：指标卡字号与行数调整，系统值改成两行显示，圆环百分比居中，GPU 频率字号调整，运行日志默认折叠，功率曲线横轴 10 个刻度、动态单位，OTA 控件与错误状态布局优化。
- **权限与压缩修复**：仅增加 OTA 所需的 `INTERNET` 权限；`proguard-rules.pro` 保留 `DaemonMain`，修复 R8 裁剪守护入口的问题。

### 已知问题（已在 v1.0.3 修复）

- 首次发布的 `update.json` 未部署，检查更新返回 HTTP 404。
- 功率曲线误把 0 W 放在顶部、耗电向下；v1.0.3 已按预期反向修正。

## v1.0.1 — 2026-12-27

### 新增 · 冷启动保护（startupGuard）

解决应用冷启动的几秒被省电档或专项优化限频、导致启动卡顿的问题。

- **事件判定**：`SchedulerEngine` 每个 tick 读取 `/proc` 的包名 → `ProcessIdentity(pid, startTicks)`；前台包首次出现，或同包 pid / starttime 变化，才判为新进程冷启动（首个快照回退 `readProcessAgeMs` 的 3 秒口径），launcher 不触发。
- **tier 1 均衡起跑**：`STARTUP_WARMUP_PROFILE` 取 `DEFAULT_PROFILES["balance"]`（CPU 1800/2100/2100、GPU 24）。只在 effectiveMode 为省电 / 均衡时启用（不会把性能 / 满血档降级），窗口前 1000 ms 固定 tier 1。
- **tier 2 条件升频**：1000 ms 后，全系统 CPU 负载 ≥70% 或至少 2 个核的当前频率 ≥ 上限 98%，改用 `STARTUP_BOOST_PROFILE`（性能档：CPU 2100/2500/2700、GPU 8）。
- **首帧退场**：elapsed ≥200 ms 后每 tick 解析 `dumpsys activity activities` 的 topResumedActivity 同块，`allDrawn=true` 且 `nowVisible=true` 立即结束；`startupGuardMs` 默认 5000 ms 封顶。
- **开关 / API**：`startupGuard` 默认 true，`startupGuardMs` 默认 5000；`setStartupGuard {enabled, ms 0..60000}`；`resetBaseline` 恢复默认。`DaemonState` 新增 `startupGuardActive` / `startupGuardTier` / `startupGuardRemainMs`，`sceneApplied="startup_boost"` 显示「冷启动保护」。
- **UI**：调度策略页新增「冷启动保护」卡片，可开关，并显示「冷启动保护中 · 均衡档 / 性能档 · 剩 N 秒」。

### 验证

- 41/41 单元测试通过，lint 0，`:app:assembleRelease` 构建成功。
- versionCode 101 / versionName 1.0.1。

## v1.0.0 — 2026-12-26

首个独立公开发布版本：Jetpack Compose 控制台 + 同包 `app_process` root 守护，四档调度、专项优化、智能推荐、应用包规则与运行曲线。详见 v1.0.0 Release 与 README。
