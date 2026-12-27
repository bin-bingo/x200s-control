# 更新日志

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
