package com.x200s.smartgov.control.core

/** 原模块 v2.4.1 的 game/inactive/pedestal 表；数值按 13 号重审稿 §3.1 的定义纠错。 */
object ExtraProfiles {
    val GAME_PROFILES: Map<String, ModeProfile> = linkedMapOf(
        "powersave" to ModeProfile(
            cpuMin = listOf(339000, 622000, 798000),
            cpuMax = listOf(1400000, 1800000, 2000000),
            gpuMax = 5, ddrMin = 754000000,
            cpusetForeground = "0-7", cpusetTopApp = "0-7",
            core6Online = true, core7Online = true,
        ),
        "balance" to ModeProfile(
            cpuMin = listOf(339000, 622000, 798000),
            cpuMax = listOf(1800000, 2100000, 2300000),
            gpuMax = 5, ddrMin = 754000000,
            cpusetForeground = "0-7", cpusetTopApp = "0-7",
            core6Online = true, core7Online = true,
        ),
        "performance" to ModeProfile(
            cpuMin = listOf(339000, 622000, 798000),
            cpuMax = listOf(2100000, 2500000, 2700000),
            gpuMax = 5, ddrMin = 754000000,
            cpusetForeground = "0-7", cpusetTopApp = "0-7",
            core6Online = true, core7Online = true,
        ),
        "fast" to ModeProfile(
            cpuMin = listOf(339000, 622000, 798000),
            cpuMax = listOf(2200000, 2800000, 3100000),
            gpuMax = 5, ddrMin = 754000000,
            cpusetForeground = "0-7", cpusetTopApp = "0-7",
            core6Online = true, core7Online = true,
        ),
        "pedestal" to ModeProfile(
            cpuMin = listOf(339000, 622000, 798000),
            cpuMax = listOf(2400000, 3200000, 3400000),
            gpuMax = 5, ddrMin = 754000000,
            cpusetForeground = "0-7", cpusetTopApp = "0-7",
            core6Online = true, core7Online = true,
        ),
    )

    val PEDESTAL_PROFILE = ModeProfile(
        cpuMin = listOf(339000, 622000, 798000),
        cpuMax = listOf(2400000, 3000000, 3200000),
        gpuMax = 6, ddrMin = 2067000000,
        cpusetForeground = "0-7", cpusetTopApp = "0-7",
        core6Online = true, core7Online = true,
    )

    val INACTIVE_PROFILE = ModeProfile(
        cpuMin = listOf(339000, 622000, 798000),
        cpuMax = listOf(1100000, 1100000, 1000000),
        gpuMax = 42, ddrMin = 754000000,
        cpusetForeground = "0-7", cpusetTopApp = "0-7",
        core6Online = true, core7Online = true,
    )

    val GAME_PACKAGES: Set<String> = setOf(
        "com.garena.game.fctw", "com.garena.game.kgtw", "com.levelinfinite.sgameGlobal.midaspay",
        "com.miHoYo.GenshinImpact", "com.miHoYo.Yuanshen", "com.miHoYo.ys.bilibili", "com.miHoYo.ys.mi",
        "com.netease.dwrg", "com.netease.dwrg.mi", "com.netease.dwrg.nearme.gamecenter", "com.netease.moba.aligames",
        "com.pubg.imobile", "com.tencent.ig", "com.tencent.lolm", "com.tencent.tmgp.dfm",
        "com.tencent.tmgp.pubgmhd", "com.tencent.tmgp.pubgmhdce", "com.tencent.tmgp.sgame",
        "com.tencent.tmgp.speedmobile", "com.xiaoji.gamesirnsemulator", "org.ppsspp.ppsspp",
        "org.ppsspp.ppssppgold", "skyline.emu", "xyz.aethersx2.android",
    )

    fun isGamePackage(packageName: String): Boolean = packageName in GAME_PACKAGES
}
