package com.x200s.smartgov.control

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.x200s.smartgov.control.core.BasicSnapshot
import com.x200s.smartgov.control.core.BuiltinApps
import com.x200s.smartgov.control.core.DaemonState
import com.x200s.smartgov.control.core.ModeProfile
import com.x200s.smartgov.control.core.OtaClient
import com.x200s.smartgov.control.core.SchedulerPolicy
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

private data class XPalette(
    val bg: Color, val panel: Color, val panelHi: Color, val outline: Color,
    val text: Color, val muted: Color, val blue: Color, val green: Color,
    val amber: Color, val red: Color, val purple: Color, val hairline: Color,
    val labelSoft: Color,
)

private val DarkPalette = XPalette(
    bg = Color(0xFF0A0F18), panel = Color(0xFF111923), panelHi = Color(0xFF182535), outline = Color(0xFF2A3B50),
    text = Color(0xFFEAF1FA), muted = Color(0xFF8C9CB0), blue = Color(0xFF4C8DF6), green = Color(0xFF3DD69E),
    amber = Color(0xFFD98B2B), red = Color(0xFFF26D6D), purple = Color(0xFFA78BFA),
    hairline = Color(0xFF203043), labelSoft = Color(0xFFC4D0DF),
)

private val LightPalette = XPalette(
    bg = Color(0xFFF1F5F9), panel = Color(0xFFFFFFFF), panelHi = Color(0xFFE7EEF6), outline = Color(0xFFCCD8E5),
    text = Color(0xFF112033), muted = Color(0xFF56667A), blue = Color(0xFF1F5FD0), green = Color(0xFF0E7F5C),
    amber = Color(0xFF9A5A00), red = Color(0xFFC03434), purple = Color(0xFF5B3AB8),
    hairline = Color(0xFFDCE4EE), labelSoft = Color(0xFF46556A),
)

private val XPaletteState = mutableStateOf(DarkPalette)

private object XColors {
    val Bg: Color get() = XPaletteState.value.bg
    val Panel: Color get() = XPaletteState.value.panel
    val PanelHi: Color get() = XPaletteState.value.panelHi
    val Outline: Color get() = XPaletteState.value.outline
    val Text: Color get() = XPaletteState.value.text
    val Muted: Color get() = XPaletteState.value.muted
    val Blue: Color get() = XPaletteState.value.blue
    val Green: Color get() = XPaletteState.value.green
    val Amber: Color get() = XPaletteState.value.amber
    val Red: Color get() = XPaletteState.value.red
    val Purple: Color get() = XPaletteState.value.purple
    val Hairline: Color get() = XPaletteState.value.hairline
    val LabelSoft: Color get() = XPaletteState.value.labelSoft
}

private fun modeColor(mode: String): Color = when (mode) {
    "powersave" -> XColors.Green
    "balance" -> XColors.Blue
    "performance" -> XColors.Amber
    "fast" -> XColors.Red
    else -> XColors.Purple
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { X200sTheme { AppRoot() } }
    }
}

@Composable
private fun X200sTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    XPaletteState.value = if (dark) DarkPalette else LightPalette
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = XColors.Bg.toArgb()
            window.navigationBarColor = XColors.Panel.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    val scheme = if (dark) darkColorScheme(
        primary = XColors.Blue, onPrimary = XColors.Bg, primaryContainer = XColors.PanelHi,
        onPrimaryContainer = XColors.Text, secondary = XColors.Amber, tertiary = XColors.Purple,
        background = XColors.Bg, onBackground = XColors.Text, surface = XColors.Panel,
        onSurface = XColors.Text, surfaceVariant = XColors.PanelHi, onSurfaceVariant = XColors.Muted,
        outline = XColors.Outline, error = XColors.Red,
    ) else lightColorScheme(
        primary = XColors.Blue, onPrimary = Color.White, primaryContainer = XColors.PanelHi,
        onPrimaryContainer = XColors.Text, secondary = XColors.Amber, tertiary = XColors.Purple,
        background = XColors.Bg, onBackground = XColors.Text, surface = XColors.Panel,
        onSurface = XColors.Text, surfaceVariant = XColors.PanelHi, onSurfaceVariant = XColors.Muted,
        outline = XColors.Outline, error = XColors.Red,
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

private val TAB_NAMES = listOf("运行概览", "调度策略", "应用策略", "曲线")
private val TAB_ICONS = listOf(R.drawable.ic_tab_overview, R.drawable.ic_tab_policy, R.drawable.ic_tab_apps, R.drawable.ic_tab_curve)

@Composable
fun AppRoot() {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val vm = remember { AppViewModel(context) }
    val state = vm.state
    var tab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(state.rootAvailable) {
        while (true) {
            delay(1000)
            if (state.rootAvailable) vm.refreshState() else vm.refreshBasic()
        }
    }

    Scaffold(
        containerColor = XColors.Bg,
        bottomBar = {
            NavigationBar(containerColor = XColors.Panel) {
                TAB_NAMES.forEachIndexed { i, name ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(painter = painterResource(id = TAB_ICONS[i]), contentDescription = name, modifier = Modifier.size(22.dp)) },
                        label = { Text(name) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = XColors.Bg,
                            selectedTextColor = XColors.Blue,
                            indicatorColor = XColors.Blue,
                            unselectedIconColor = XColors.Muted,
                            unselectedTextColor = XColors.Muted,
                        ),
                    )
                }
            }
        },
    ) { inner ->
        Column(Modifier.fillMaxSize().background(XColors.Bg).padding(inner).padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("X200s 调度", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = XColors.Text, letterSpacing = 0.3.sp)
                    Text("性能调度控制台  ·  v${state.appVersion.ifBlank { "—" }}", fontSize = 10.sp, color = XColors.Muted, letterSpacing = 0.4.sp)
                }
                val connected = state.rootAvailable && state.connected
                StatusPill(
                    text = when { !state.rootChecked -> "检测中…"; !state.rootAvailable -> "基础模式"; connected -> "ROOT · 在线"; else -> "ROOT · 等待守护" },
                    color = when { !state.rootChecked -> XColors.Muted; !state.rootAvailable -> XColors.Muted; connected -> XColors.Green; else -> XColors.Amber },
                )
            }
            state.message?.let { Notice(it, XColors.Green) { vm.dismissMessage() } }
            state.errorMsg?.let { Notice(it, XColors.Red) { vm.dismissMessage() } }
            key(tab) {
                when (tab) {
                    0 -> OverviewScreen(vm)
                    1 -> PolicyScreen(vm)
                    2 -> AppPolicyScreen(vm)
                    else -> PowerScreen(vm)
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Surface(color = color.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(6.dp))
            Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun Notice(text: String, color: Color, dismiss: () -> Unit) {
    Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, color = color, modifier = Modifier.weight(1f), fontSize = 13.sp)
            TextButton(onClick = dismiss) { Text("关闭", color = color) }
        }
    }
}

@Composable
private fun PageHeader(kicker: String, title: String, subtitle: String = "", trailing: (@Composable () -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp)) {
        Text(kicker, color = XColors.Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = XColors.Text, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                if (subtitle.isNotBlank()) Text(subtitle, color = XColors.Muted, fontSize = 12.sp)
            }
            trailing?.invoke()
        }
    }
}

@Composable
private fun LogViewport(text: String, maxHeight: Int) {
    val scroll = remember { ScrollState(0) }
    Box(
        Modifier.fillMaxWidth().height(maxHeight.dp).clip(RoundedCornerShape(10.dp))
            .background(XColors.PanelHi).verticalScroll(scroll).padding(10.dp)
    ) {
        Text(text, color = XColors.Text, fontSize = 11.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = XColors.Panel),
        border = BorderStroke(1.dp, XColors.Outline),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(3.dp).height(13.dp).clip(RoundedCornerShape(2.dp)).background(XColors.Blue))
                Spacer(Modifier.width(7.dp))
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = XColors.Text, letterSpacing = 0.4.sp)
            }
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun KeyValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, color = XColors.Muted, modifier = Modifier.width(110.dp), fontSize = 13.sp)
        Text(value, modifier = Modifier.weight(1f), color = XColors.Text, fontSize = 13.sp)
    }
}

private fun mhz(k: Long): String = if (k <= 0) "--" else "%.0f MHz".format(k / 1000.0)
private fun mhzList(v: List<Long>): String = v.joinToString(" / ") { mhz(it) }
private fun gb(v: Long): String = if (v <= 0) "--" else "%.2f GB".format(v / 1073741824.0)
private fun powerText(mw: Long): String = "%+.2f W".format(mw / 1000.0)
private fun powerLabel(mw: Long): String = when { mw > 0 -> "充电"; mw < 0 -> "放电"; else -> "静置" }
private fun statusLabel(s: String): String = when (s) { "Charging" -> "充电中"; "Discharging" -> "放电中"; "Full" -> "已充满"; "Not charging" -> "未充电"; else -> s.ifBlank { "--" } }
private val osVersionLabel: String by lazy {
    val keys = listOf("ro.vivo.os.build.display.id", "ro.vivo.os.version")
    val value = keys.firstNotNullOfOrNull { key ->
        try {
            val p = ProcessBuilder("getprop", key).start()
            val text = p.inputStream.bufferedReader().use { it.readText() }.trim()
            p.waitFor()
            text.takeIf { it.isNotBlank() }
        } catch (_: Exception) { null }
    } ?: ""
    when {
        value.isBlank() -> ""
        value.startsWith("OriginOS", ignoreCase = true) -> value
        else -> "OriginOS $value"
    }
}
private fun systemVersionLabel(): String =
    "Android ${android.os.Build.VERSION.RELEASE}" + if (osVersionLabel.isBlank()) "" else "\n$osVersionLabel"
private fun hhmmss(ms: Long): String = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.ROOT).format(java.util.Date(ms))
private fun stampDay(ms: Long): String = java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.ROOT).format(java.util.Date(ms))

private fun durationText(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return when {
        total >= 3600 -> "%02dh%02dm%02ds".format(total / 3600, total % 3600 / 60, total % 60)
        total >= 60 -> "%dm%02ds".format(total / 60, total % 60)
        else -> "${total}s"
    }
}

private fun mhzRange(min: Long, max: Long): String =
    if (min <= 0 && max <= 0) "--" else "${min / 1000}–${max / 1000} MHz"

@Composable
private fun RingGauge(progress: Float, color: Color, size: Int = 80, stroke: Float = 7f, content: @Composable () -> Unit) {
    Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.dp.toPx()
            drawArc(XColors.Outline, -90f, 360f, false, style = Stroke(w, cap = StrokeCap.Round))
            drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, style = Stroke(w, cap = StrokeCap.Round))
        }
        content()
    }
}

@Composable
private fun RingStat(label: String, value: String, progress: Float, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RingGauge(progress, color, size = 78) { Text(value, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = color) }
        Spacer(Modifier.height(3.dp))
        Text(label, fontSize = 11.sp, color = XColors.Muted)
    }
}

@Composable
private fun MetricTile(label: String, value: String, accent: Color = XColors.Text, modifier: Modifier = Modifier, valueSize: Int = 16, maxLines: Int = 1) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(XColors.PanelHi).padding(12.dp)) {
        Text(label, color = XColors.LabelSoft, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp)
        Spacer(Modifier.height(3.dp))
        Text(value, color = accent, fontSize = valueSize.sp, fontWeight = FontWeight.SemiBold, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DashboardRings(snap: DaemonState) {
    val ratios = (0..2).map { i ->
        val cur = snap.cpuCurKHz.getOrElse(i) { 0 }
        val max = snap.cpuMaxKHz.getOrElse(i) { 0 }
        if (max > 0) (cur.toFloat() / max).coerceIn(0f, 1f) else 0f
    }
    val avg = ratios.average().toFloat()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        RingStat("电量", "${snap.batteryPct}%", snap.batteryPct / 100f, XColors.Blue)
        RingStat("平均占档", "${(avg * 100).toInt()}%", avg, modeColor(snap.effectiveMode))
        RingStat("电池温度", if (snap.batteryTempC >= 0) "%.1f°".format(snap.batteryTempC) else "--", (snap.batteryTempC / 60f).coerceIn(0f, 1f), XColors.Amber)
        RingStat("SoC 温度", if (snap.socTempMilliC >= 0) "%.1f°".format(snap.socTempMilliC / 1000.0) else "--", (snap.socTempMilliC / 100000f).coerceIn(0f, 1f), XColors.Red)
    }
}

@Composable
private fun HeroCard(snap: DaemonState, onSelect: (String) -> Unit) {
    val accent = modeColor(snap.effectiveMode)
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = XColors.PanelHi),
    ) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(accent.copy(alpha = 0.20f), XColors.PanelHi))).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("当前生效档位", color = XColors.Muted, fontSize = 12.sp)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(SchedulerPolicy.displayName(snap.effectiveMode), color = accent, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(10.dp))
                        Text(snap.effectiveMode, color = accent.copy(alpha = 0.75f), fontSize = 13.sp, modifier = Modifier.padding(bottom = 7.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(if (snap.enabled) "调度已开启" else "调度已关闭", if (snap.enabled) XColors.Green else XColors.Red)
                        Spacer(Modifier.width(8.dp))
                        Text("前台 ${snap.foregroundPackage ?: "—"}", color = XColors.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("快速切换档位", color = XColors.Muted, fontSize = 11.sp)
            Spacer(Modifier.height(2.dp))
            ModeSelector(snap.activeMode, onSelect)
        }
    }
}

@Composable
private fun CpuClusterBars(snap: DaemonState) {
    val labels = listOf("CPU0", "CPU4", "CPU7")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 0..2) {
            val cur = snap.cpuCurKHz.getOrElse(i) { 0 }
            val max = snap.cpuMaxKHz.getOrElse(i) { 0 }
            val ratio = if (max > 0) (cur.toFloat() / max).coerceIn(0f, 1f) else 0f
            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(XColors.PanelHi).padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(labels[i] + "簇", color = XColors.Muted, fontSize = 10.sp, maxLines = 1)
                    Spacer(Modifier.weight(1f))
                    Text("${(ratio * 100).toInt()}%", color = modeColor(snap.effectiveMode), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Spacer(Modifier.height(2.dp))
                Text(mhz(cur), color = XColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                    color = modeColor(snap.effectiveMode), trackColor = XColors.Outline,
                )
                Spacer(Modifier.height(4.dp))
                Text(mhzRange(snap.cpuMinKHz.getOrElse(i) { 0 }, max), color = XColors.Muted, fontSize = 8.sp, maxLines = 1, softWrap = false)
            }
        }
    }
}

private fun gbFromMb(mb: Long): String = if (mb <= 0) "--" else "%.1f GB".format(mb / 1024.0)

private fun clusterIndexForCore(i: Int): Int = if (i < 4) 0 else if (i < 7) 1 else 2

private fun coreCurKHz(snap: DaemonState, basic: BasicSnapshot?, i: Int): Long {
    val perCore = basic?.cpuCoreCurKHz?.getOrNull(i) ?: 0L
    if (perCore > 0) return perCore
    return snap.cpuCurKHz.getOrElse(clusterIndexForCore(i)) { 0L }
}

private fun coreLoadRatio(snap: DaemonState, basic: BasicSnapshot?, i: Int): Float {
    val max = snap.cpuMaxKHz.getOrElse(clusterIndexForCore(i)) { 0L }
    return if (max > 0) (coreCurKHz(snap, basic, i).toFloat() / max).coerceIn(0f, 1f) else 0f
}

@Composable
private fun CoreRingGrid(snap: DaemonState, basic: BasicSnapshot?) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in 0..1) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in row * 4 until row * 4 + 4) {
                    val on = snap.coreOnline.getOrElse(i) { true }
                    val measured = basic?.cpuCoreLoads?.getOrNull(i) ?: -1f
                    val load = if (measured >= 0f) measured.coerceIn(0f, 100f) else coreLoadRatio(snap, basic, i) * 100f
                    val cur = coreCurKHz(snap, basic, i)
                    val ci = clusterIndexForCore(i)
                    val min = snap.cpuMinKHz.getOrElse(ci) { 0L }
                    val max = snap.cpuMaxKHz.getOrElse(ci) { 0L }
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(XColors.Panel).padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        RingGauge(if (on) load / 100f else 0f, if (on) XColors.Blue else XColors.Outline, size = 58, stroke = 5f) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(if (on) "${load.toInt()}%" else "—", color = if (on) XColors.Blue else XColors.Muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("CPU$i", color = XColors.Muted, fontSize = 8.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp))
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(if (on) mhz(cur).replace(" ", "") else "离线", color = if (on) XColors.Text else XColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(if (on) mhzRange(min, max).removeSuffix(" MHz") else "—", color = XColors.Muted, fontSize = 8.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun SceneBoard(snap: DaemonState, basic: BasicSnapshot?) {
    val memTotal = basic?.memoryTotalMb ?: -1
    val memAvail = basic?.memoryAvailMb ?: -1
    val memUsed = if (memTotal > 0 && memAvail >= 0) (memTotal - memAvail).coerceAtLeast(0) else -1
    val memRatio = if (memTotal > 0 && memUsed >= 0) (memUsed.toFloat() / memTotal).coerceIn(0f, 1f) else 0f
    val swapTotal = basic?.swapTotalMb ?: -1
    val swapUsed = basic?.swapUsedMb ?: -1
    val swapRatio = if (swapTotal > 0 && swapUsed >= 0) (swapUsed.toFloat() / swapTotal).coerceIn(0f, 1f) else 0f
    val avgRatio = (0..2).map { i ->
        val cur = snap.cpuCurKHz.getOrElse(i) { 0 }
        val max = snap.cpuMaxKHz.getOrElse(i) { 0 }
        if (max > 0) (cur.toFloat() / max).coerceIn(0f, 1f) else 0f
    }.average().toFloat()
    val cpuLoad = if ((basic?.cpuLoadPct ?: -1f) >= 0f) basic!!.cpuLoadPct.coerceIn(0f, 100f) else avgRatio * 100f

    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = XColors.Panel), border = BorderStroke(1.dp, XColors.Outline)) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RingGauge(memRatio, XColors.Amber, size = 96, stroke = 10f) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${(memRatio * 100).toInt()}%", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = XColors.Amber)
                        Text("Memory", fontSize = 11.sp, color = XColors.Muted)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("物理内存", color = XColors.LabelSoft, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.weight(1f))
                        Text("${(memRatio * 100).toInt()}% (${gbFromMb(memTotal)})", color = XColors.Text, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(progress = { memRatio }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)), color = XColors.Blue, trackColor = XColors.Outline)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("交换分区", color = XColors.LabelSoft, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.weight(1f))
                        Text("${(swapRatio * 100).toInt()}% (${gbFromMb(swapTotal)})", color = XColors.Text, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(progress = { swapRatio }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)), color = XColors.Blue, trackColor = XColors.Outline)
                    Spacer(Modifier.height(8.dp))
                    Text(if (memUsed >= 0) "已用 ${memUsed} MB · SwapCached ${basic?.swapCachedMb ?: -1} MB" else "已用 -- · SwapCached --", color = XColors.Muted, fontSize = 10.sp)
                }
            }
        }
    }

    Spacer(Modifier.height(4.dp))
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = XColors.Panel), border = BorderStroke(1.dp, XColors.Outline)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            RingGauge(if (snap.gpuLoadPct >= 0) snap.gpuLoadPct / 100f else 0f, if (snap.gpuLoadPct >= 0) XColors.Blue else XColors.Muted, size = 72, stroke = 8f) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (snap.gpuLoadPct >= 0) "${snap.gpuLoadPct}%" else "--", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = if (snap.gpuLoadPct >= 0) XColors.Blue else XColors.Muted)
                    Text("GPU", fontSize = 10.sp, color = XColors.Muted)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(mhz(snap.gpuFreqKHz), color = XColors.Text, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                Text("负载 ${if (snap.gpuLoadPct >= 0) "${snap.gpuLoadPct}%" else "--"} · 档位 ${snap.gpuCur}", color = XColors.Muted, fontSize = 11.sp)
                Text("ARM Mali-G925-Immortalis MC12", color = XColors.LabelSoft, fontSize = 11.sp)
                Text("OpenGL ES 3.2 · DDR ${gb(snap.ddrCur)}", color = XColors.Muted, fontSize = 11.sp)
            }
        }
    }

    Spacer(Modifier.height(4.dp))
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = XColors.Panel), border = BorderStroke(1.dp, XColors.Outline)) {
        Column(Modifier.padding(16.dp)) {
            Text("进程负载", color = XColors.Blue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            val procs = basic?.topProcesses ?: emptyList()
            if (procs.isEmpty()) Text("暂无采样", color = XColors.Muted, fontSize = 11.sp)
            procs.take(5).forEach { p ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(XColors.Blue))
                    Spacer(Modifier.width(5.dp))
                    Text(p.name.substringBefore(' ').let { if (it.length > 18) it.take(18) + "…" else it }, color = XColors.Text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text("%.1f%%".format(p.pct), color = XColors.Muted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("8 核占用", color = XColors.Blue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text("CPU 负载 ${cpuLoad.toInt()}%", color = XColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(6.dp))
            CoreRingGrid(snap, basic)
        }
    }

    Spacer(Modifier.height(4.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricTile("功率", powerText(snap.powerMw), if (snap.powerMw >= 0) XColors.Green else XColors.Amber, Modifier.weight(1f))
        MetricTile("系统", systemVersionLabel(), XColors.Text, Modifier.weight(1f), valueSize = 13, maxLines = 2)
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricTile("电量 · 电压", "${snap.batteryPct}% · ${"%.2f".format(snap.batteryVoltageUv / 1_000_000.0)}V", XColors.Text, Modifier.weight(1f))
        MetricTile("已开机", durationText(basic?.uptimeMs ?: snap.uptimeMs), XColors.Text, Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricTile("电池温度", if (snap.batteryTempC >= 0) "%.1f°C".format(snap.batteryTempC) else "--", XColors.Amber, Modifier.weight(1f))
        MetricTile("充电" + if (snap.batteryCurrentUa != 0L) " · ${kotlin.math.abs(snap.batteryCurrentUa) / 1000}mA" else "", statusLabel(snap.batteryStatus), XColors.Text, Modifier.weight(1f))
    }
}

@Composable
private fun OverviewScreen(vm: AppViewModel) {
    val state = vm.state
    val snap = state.snapshot
    var logExpanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(remember { ScrollState(0) })) {
        PageHeader("OVERVIEW", "运行概览", "实时性能 · 内存 · 功耗 · 8 核")
        if (!state.rootChecked) { Text("正在检测 root…", color = XColors.Muted, fontSize = 13.sp); return@Column }
        if (!state.rootAvailable) {
            SectionCard("基础模式（无 root，只读）") {
                Text("未检测到 root。调度策略与应用策略已锁定。请在 KernelSU 管理器给「X200s 调度」授权后点「重新检测」。")
                Spacer(Modifier.height(6.dp))
                Button(onClick = { vm.probe() }) { Text("重新检测") }
            }
            BasicSnapshotCard(state.basic)
            return@Column
        }
        if (snap == null) {
            SectionCard("Root 守护") {
                Text(if (state.connected) "守护已连接" else "守护未连接：先在 App 内安装调度守护。")
                Spacer(Modifier.height(6.dp))
                Row {
                    Button(onClick = { vm.installDaemon() }, enabled = !state.busy) { Text("安装调度守护") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { vm.refreshState() }) { Text("刷新") }
                }
            }
            return@Column
        }
        SectionCard("调度控制") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("调度总开关", color = XColors.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (snap.enabled) "已启用 · 每秒采样" else "已停用", color = if (snap.enabled) XColors.Green else XColors.Muted, fontSize = 12.sp)
                }
                Switch(checked = snap.enabled, onCheckedChange = { vm.setEnabled(it) }, enabled = !state.busy)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("当前生效档位", color = XColors.Muted, fontSize = 12.sp)
                Spacer(Modifier.width(8.dp))
                StatusPill("${SchedulerPolicy.displayName(snap.effectiveMode)} · ${snap.effectiveMode}", modeColor(snap.effectiveMode))
                Spacer(Modifier.weight(1f))
                Text(hhmmss(snap.ts), color = XColors.Muted, fontSize = 10.sp, maxLines = 1, softWrap = false)
            }
            Spacer(Modifier.height(10.dp))
            Text("快速切换全局档位", color = XColors.Muted, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            ModeSelector(snap.activeMode) { vm.setMode(it) }
            Spacer(Modifier.height(12.dp))
            CoreOnlineSwitches(
                snap, state.busy,
                onSet = { core, online -> vm.setCoreOnline(core, online) },
                onClear = { vm.clearCoreOverride(it) },
            )
        }
        SceneBoard(snap, state.basic)
        SectionCard("运行日志") {
            Row(
                Modifier.fillMaxWidth().clickable {
                    logExpanded = !logExpanded
                    if (logExpanded) vm.call("getLogs")
                }.padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("只读 · 折叠显示 · 最多末 200 行", color = XColors.Muted, fontSize = 12.sp)
                    Text(if (logExpanded) "点击收起" else "点击展开", color = XColors.Blue, fontSize = 11.sp)
                }
                Text(if (logExpanded) "⌄" else "›", color = XColors.Muted, fontSize = 20.sp)
            }
            if (logExpanded) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { vm.call("getLogs") }, enabled = !state.busy) { Text("读取最近 80 行 daemon.log") }
                    Spacer(Modifier.width(8.dp))
                    Text("可在框内上下滑动", color = XColors.Muted, fontSize = 11.sp)
                }
                Spacer(Modifier.height(4.dp))
                LogViewport(state.logText ?: "尚未读取。", maxHeight = 210)
            }
        }
        SectionCard("守护安装") {
            Text("安装调度守护会写 /data/adb/service.d/x200s_control.sh 并立即拉起 daemon。", color = XColors.Muted, fontSize = 12.sp)
            Row {
                Button(onClick = { vm.installDaemon() }) { Text("重新安装 / 启动守护") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { vm.refreshState() }) { Text("刷新") }
            }
        }
        OtaCard(vm)
    }
}

@Composable
private fun CoreOnlineSwitches(snap: DaemonState, busy: Boolean, onSet: (Int, Boolean) -> Unit, onClear: (Int) -> Unit) {
    Text("CPU 6 / 7 独立开关", color = XColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    Text("各自维护 override，写入后按读回 online 更新；恢复自动则跟随当前档位。", color = XColors.Muted, fontSize = 11.sp)
    Spacer(Modifier.height(4.dp))
    listOf(6, 7).forEach { core ->
        val online = snap.coreOnline.getOrElse(core) { true }
        val override = if (core == 6) snap.core6Override else snap.core7Override
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("CPU $core", color = XColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(
                    if (override == null) "跟随档位 · 当前${if (online) "在线" else "离线"}" else "手动${if (online) "在线" else "离线"} · 已在配置中覆盖",
                    color = XColors.Muted, fontSize = 11.sp,
                )
            }
            if (override != null) TextButton(onClick = { onClear(core) }, enabled = !busy) { Text("恢复自动", fontSize = 11.sp) }
            Switch(checked = online, onCheckedChange = { onSet(core, it) }, enabled = !busy)
        }
    }
}

@Composable
private fun OtaCard(vm: AppViewModel) {
    val state = vm.state
    var url by rememberSaveable { mutableStateOf(OtaClient.DEFAULT_URL) }
    var channel by rememberSaveable { mutableStateOf(OtaClient.CHANNEL_STABLE) }
    SectionCard("在线更新 (OTA)") {
        Text("更新通道", color = XColors.Muted, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = channel == OtaClient.CHANNEL_STABLE, onClick = { channel = OtaClient.CHANNEL_STABLE }, label = { Text("正式版 · 稳定推荐", fontSize = 12.sp) })
            FilterChip(selected = channel == OtaClient.CHANNEL_BETA, onClick = { channel = OtaClient.CHANNEL_BETA }, label = { Text("测试版 · 抢先体验", fontSize = 12.sp) })
        }
        val channelState = when { state.otaChecking -> "检查中…"; state.otaError != null -> "检查失败"; state.otaInfo != null -> "已获取"; else -> "" }
        if (channelState.isNotEmpty()) Text(channelState, color = if (state.otaError != null) XColors.Red else XColors.Muted, fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = url, onValueChange = { url = it }, label = { Text("update.json 地址") }, singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            Button(onClick = { vm.checkOta(url, channel) }, enabled = !state.otaChecking && url.isNotBlank()) { Text("检查更新") }
        }
        state.otaError?.let { Text(it, color = XColors.Red, fontSize = 12.sp) }
        state.otaMessage?.let { Text(it, color = XColors.Green, fontSize = 12.sp) }
        val info = state.otaInfo
        if (info != null && state.otaError == null) {
            Text("最新版本 ${info.versionName}（${info.versionCode}）", color = XColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            if (info.notes.isNotBlank()) Text(info.notes, color = XColors.Muted, fontSize = 11.sp)
            if (OtaClient.isNewer(state.appVersionCode, info)) {
                Spacer(Modifier.height(6.dp))
                Button(onClick = { vm.downloadOta() }, enabled = !state.otaDownloading) {
                    Text(if (state.otaDownloading) "正在下载并安装…" else "下载并安装")
                }
            }
        }
        Text("当前版本 v${state.appVersion}（${state.appVersionCode}） · 校验 SHA-256 后 root 安装", color = XColors.Muted, fontSize = 11.sp)
    }
}

@Composable
private fun BasicSnapshotCard(b: BasicSnapshot?) {
    SectionCard("运行概览（基础）") {
        if (b == null) { Text("正在读取…"); return@SectionCard }
        KeyValue("电量", if (b.batteryPct >= 0) "${b.batteryPct}%" else "--")
        KeyValue("电池温度", if (b.batteryTempC >= 0) "%.1f°C".format(b.batteryTempC) else "--")
        KeyValue("可用内存", if (b.memoryAvailMb >= 0) "${b.memoryAvailMb} MB" else "--")
        KeyValue("总内存", if (b.memoryTotalMb >= 0) "${b.memoryTotalMb} MB" else "--")
        KeyValue("开机时长", durationText(b.uptimeMs))
        KeyValue("CPU 当前", mhzList(b.cpuCurKHz))
    }
}

@Composable
private fun ModeCard(id: String, p: ModeProfile, selected: Boolean, onClick: () -> Unit) {
    val accent = modeColor(id)
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (selected) XColors.PanelHi else XColors.Panel),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else XColors.Outline),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(4.dp).height(52.dp).clip(RoundedCornerShape(2.dp)).background(accent))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(SchedulerPolicy.displayName(id), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = if (selected) accent else XColors.Text)
                    Spacer(Modifier.width(8.dp))
                    if (selected) StatusPill("当前", accent)
                    Text("  $id", color = XColors.Muted, fontSize = 11.sp)
                }
                Text("CPU0 ${mhz(p.cpuMin[0])}–${mhz(p.cpuMax[0])} · CPU4 ${mhz(p.cpuMin[1])}–${mhz(p.cpuMax[1])} · CPU7 ${mhz(p.cpuMin[2])}–${mhz(p.cpuMax[2])}", fontSize = 11.sp, color = XColors.Muted)
                Text("GPU≤${p.gpuMax} · DDR≥${gb(p.ddrMin)} · cpuset ${p.cpusetForeground} · core6 ${if (p.core6Online) "开" else "关"} / core7 ${if (p.core7Online) "开" else "关"}", fontSize = 11.sp, color = XColors.Muted)
            }
        }
    }
}

data class ProfileFields(
    val id: String = "myprofile",
    val c0min: String = "339000", val c0max: String = "2100000",
    val c4min: String = "622000", val c4max: String = "2500000",
    val c7min: String = "798000", val c7max: String = "2700000",
    val gpu: String = "8", val ddr: String = "2067000000",
    val fg: String = "0-7", val top: String = "0-7",
    val core6: Boolean = true, val core7: Boolean = true,
)

@Composable
private fun PolicyScreen(vm: AppViewModel) {
    val state = vm.state
    val snap = state.snapshot
    var editing by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(remember { ScrollState(0) })) {
        PageHeader("SCHEDULER", "调度策略", "全局四档 · 智能推荐 · 专项优化")
        if (!state.rootAvailable) { Text("基础模式（只读）：调度策略已锁定，请先授予 root。", color = XColors.Muted); return@Column }
        if (snap == null) { Text("守护未连接。", color = XColors.Muted); return@Column }
        val all = LinkedHashMap<String, ModeProfile>().apply { putAll(SchedulerPolicy.DEFAULT_PROFILES); putAll(snap.customProfiles) }
        SectionCard("全局档位") {
            Text("点选立即生效 · 当前选中高亮", color = XColors.Muted, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            all.forEach { (id, p) -> ModeCard(id, p, snap.activeMode == id) { vm.setMode(id) } }
        }
        StartupGuardCard(snap, state.busy) { vm.setStartupGuard(it) }
        SectionCard("自定义档") {
            if (snap.customProfiles.isEmpty()) Text("尚无自定义档位。", color = XColors.Muted)
            snap.customProfiles.keys.forEach { id ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(id, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.deleteCustomProfile(id) }) { Text("删除") }
                }
            }
            Button(onClick = { editing = !editing }) { Text(if (editing) "收起编辑器" else "新建 / 编辑自定义档") }
            Text("「恢复默认」会清空自定义档、包规则和 Activity 规则，并回到均衡档。", color = XColors.Muted, fontSize = 11.sp)
            Button(onClick = { vm.resetBaseline() }) { Text("恢复默认（清空自定义档与规则）") }
        }
        if (editing) ProfileEditor(vm)
        SchedulingReviewCard()
    }
}

@Composable
private fun SchedulingReviewCard() {
    SectionCard("调度策略体检") {
        Text("本轮按 13 号重审稿只做「定义纠错」：performance / fast 的 CPU 下限已从 700000 / 800000 统一回 339000 / 622000 / 798000，让 EAS 在高档也能落到最低 OPP。", color = XColors.Text, fontSize = 12.sp)
        Text("CPU 上限一个都没有动。scaling_max_freq 只是天花板，先做 cap-hit% 与 janky_frame% 的只读量测（桌面 / 抖音 / 王者 / 相机 / 微信，各 3 次）；只有 cap-hit% 高且 janky% 高，才考虑升 1 个 OPP 后复测。没有数据不改上限，不碰温控。", color = XColors.Muted, fontSize = 12.sp)
        Text("已接入：游戏分支、inactive 熄屏、隐藏 pedestal、bootSeedProfile —— 数值沿用原模块表，并按 13 号重审稿 §3.1 做定义纠错。", color = XColors.Muted, fontSize = 11.sp)
    }
}

@Composable
private fun RowScope.NumField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true, modifier = Modifier.weight(1f))
}

@Composable
private fun ProfileEditor(vm: AppViewModel) {
    var f by remember { mutableStateOf(ProfileFields()) }
    SectionCard("编辑自定义档（CPU 频率单位 kHz）") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = f.id, onValueChange = { f = f.copy(id = it) }, label = { Text("id") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { NumField("CPU0 min", f.c0min) { f = f.copy(c0min = it) }; NumField("CPU0 max", f.c0max) { f = f.copy(c0max = it) } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { NumField("CPU4 min", f.c4min) { f = f.copy(c4min = it) }; NumField("CPU4 max", f.c4max) { f = f.copy(c4max = it) } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { NumField("CPU7 min", f.c7min) { f = f.copy(c7min = it) }; NumField("CPU7 max", f.c7max) { f = f.copy(c7max = it) } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { NumField("GPU 上限", f.gpu) { f = f.copy(gpu = it) }; NumField("DDR 下限", f.ddr) { f = f.copy(ddr = it) } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { NumField("cpuset fg", f.fg) { f = f.copy(fg = it) }; NumField("cpuset top", f.top) { f = f.copy(top = it) } }
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(f.core6, { f = f.copy(core6 = it) }); Text("core6 online"); Checkbox(f.core7, { f = f.copy(core7 = it) }); Text("core7 online") }
        Button(onClick = {
            val p = JSONObject()
                .put("cpuMin", JSONArray().put(f.c0min.toLongOrNull() ?: 0).put(f.c4min.toLongOrNull() ?: 0).put(f.c7min.toLongOrNull() ?: 0))
                .put("cpuMax", JSONArray().put(f.c0max.toLongOrNull() ?: 0).put(f.c4max.toLongOrNull() ?: 0).put(f.c7max.toLongOrNull() ?: 0))
                .put("gpuMax", f.gpu.toIntOrNull() ?: 0)
                .put("ddrMin", f.ddr.toLongOrNull() ?: 0)
                .put("cpusetForeground", f.fg).put("cpusetTopApp", f.top)
                .put("core6Online", f.core6).put("core7Online", f.core7)
            vm.saveCustomProfile(f.id.trim(), p)
        }) { Text("保存自定义档") }
    }
}

@Composable
private fun ModeSelector(selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(remember { ScrollState(0) }), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SchedulerPolicy.MODE_ORDER.forEach { id ->
            FilterChip(selected = selected == id, onClick = { onSelect(id) }, label = { Text(SchedulerPolicy.displayName(id)) })
        }
    }
}

@Composable
private fun AppPolicyScreen(vm: AppViewModel) {
    val state = vm.state
    val snap = state.snapshot
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var filterMenu by remember { mutableStateOf(false) }
    var visibleLimit by remember { mutableIntStateOf(30) }
    var showManual by remember { mutableStateOf(false) }
    var pkg by remember { mutableStateOf("") }
    var appMode by remember { mutableStateOf("performance") }

    LaunchedEffect(state.rootAvailable) {
        if (state.rootAvailable && state.installedApps.isEmpty()) vm.loadInstalledApps()
    }

    Column(Modifier.fillMaxSize().verticalScroll(remember { ScrollState(0) })) {
        PageHeader("APPS", "应用策略", "专项优化 · 智能推荐 · 应用包规则")
        if (!state.rootAvailable) { Text("基础模式（只读）：应用策略已锁定，请先授予 root。", color = XColors.Muted); return@Column }
        if (snap == null) { Text("守护未连接。", color = XColors.Muted); return@Column }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("优先级：包规则 > 智能推荐 > 全局档位", color = XColors.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = { vm.loadInstalledApps() }) { Text("刷新", color = XColors.Blue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
        }

        SceneOptimizationCard(
            snap = snap,
            busy = state.busy,
            apps = state.installedApps,
            onToggle = { name, enabled -> vm.setSceneOptimization(name, enabled) },
            onSmart = { vm.setSmartEnabled(it) },
            onReapply = { vm.reapply() },
            onSetCategory = { pkgName, category -> vm.setAppCategory(pkgName, category) },
            onClearCategory = { vm.clearAppCategory(it) },
        )

        val allApps = state.installedApps
        val configured = allApps.count { snap.appRules.containsKey(it.packageName) }
        val gameCount = allApps.count { it.isGame }
        val systemCount = allApps.count { it.isSystem }
        if (snap.smartEnabled) {
            val smartApps = allApps.filter { snap.appRules[it.packageName] == null && SchedulerPolicy.recommendedModeFor(snap, it.packageName) != null }
            if (smartApps.isNotEmpty()) {
                Text("智能调度已开启：有 ${smartApps.size} 个未显式配置的应用会按原模块分类自动推荐（如抖音 → 省电、番茄小说 → 省电）。", color = XColors.Green, fontSize = 11.sp)
            }
        }
        SectionCard("本地已安装应用") {
            OutlinedTextField(
                value = query, onValueChange = { query = it; visibleLimit = 30 },
                label = { Text("搜索应用名 / 包名") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    FilterChip(
                        selected = filter != "all",
                        onClick = { filterMenu = true },
                        label = {
                            Text(when (filter) { "games" -> "游戏 $gameCount"; "system" -> "系统应用 $systemCount"; "configured" -> "已配置 $configured"; else -> "全部应用 ${allApps.size}" } + " ▾")
                        },
                    )
                    DropdownMenu(expanded = filterMenu, onDismissRequest = { filterMenu = false }) {
                        listOf("all" to "全部应用 ${allApps.size}", "games" to "游戏 $gameCount", "configured" to "已配置 $configured", "system" to "显示系统应用 $systemCount").forEach { (key, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { filter = key; visibleLimit = 30; filterMenu = false })
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("本机 ${allApps.size} 个", color = XColors.Muted, fontSize = 11.sp)
            }
            val needle = query.trim()
            val filtered = allApps.filter { app ->
                val hit = needle.isEmpty() || app.label.contains(needle, true) || app.packageName.contains(needle, true)
                hit && when (filter) { "games" -> app.isGame; "system" -> app.isSystem; "configured" -> snap.appRules.containsKey(app.packageName); else -> true }
            }
            Text("共 ${allApps.size} · 筛选 ${filtered.size} · 显示 ${minOf(visibleLimit, filtered.size)}", color = XColors.Muted, fontSize = 12.sp)
            if (allApps.isEmpty()) Text("尚未加载应用列表，点右上角「刷新重扫」。", color = XColors.Muted, fontSize = 12.sp)
            else if (filtered.isEmpty()) Text("没有匹配的应用", color = XColors.Muted, fontSize = 12.sp)
            filtered.take(visibleLimit).forEach { app ->
                AppPolicyRow(
                    app = app,
                    category = snap.appCategories[app.packageName] ?: BuiltinApps.categoryFor(app.packageName),
                    mode = snap.appRules[app.packageName],
                    onSet = { vm.setAppRule(app.packageName, it) },
                    onClear = { vm.clearAppRule(app.packageName) },
                )
            }
            if (filtered.size > visibleLimit) {
                TextButton(onClick = { visibleLimit += 30 }) { Text("加载更多（剩余 ${filtered.size - visibleLimit}）") }
            }
        }

        SectionCard("手动添加") {
            TextButton(onClick = { showManual = !showManual }) { Text(if (showManual) "收起手动设置" else "展开手动设置（按包名）") }
            if (showManual) {
                Text("单应用策略：包名匹配后，该应用在前台时覆盖智能推荐和全局档位（优先级最高）", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = XColors.Muted)
                OutlinedTextField(pkg, { pkg = it }, label = { Text("包名 com.example.game") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    state.lastForeground?.let { fg -> TextButton(onClick = { pkg = fg }) { Text("填入上次前台", fontSize = 12.sp) } }
                    state.lastForeground?.let { fg -> Text(fg, color = XColors.Muted, fontSize = 11.sp, modifier = Modifier.weight(1f)) }
                }
                Text("目标档位", color = XColors.Muted, fontSize = 12.sp)
                ModeSelector(appMode) { appMode = it }
                Button(onClick = { vm.setAppRule(pkg.trim(), appMode.trim()) }) { Text("添加包规则") }
            }
        }
        Text("原来的 Activity 级规则只是模块内部兜底（Activity 名易变，普通使用不用配）；现在统一按应用包名配置。", color = XColors.Muted, fontSize = 11.sp)
    }
}

@Composable
private fun StartupGuardCard(snap: DaemonState, busy: Boolean, onToggle: (Boolean) -> Unit) {
    SectionCard("冷启动保护") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("冷启动（新进程）保护 · 最长 ${snap.startupGuardMs / 1000} 秒", color = XColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("检测到新的应用进程时先撤掉省电/专项限频、以均衡档起跑；负载 ≥70% 或 2 个核触顶才升性能；首帧绘完立即退出。", color = XColors.Muted, fontSize = 11.sp)
            }
            Switch(checked = snap.startupGuard, onCheckedChange = onToggle, enabled = !busy)
        }
        if (snap.startupGuardActive) {
            val tier = if (snap.startupGuardTier >= 2) "性能档" else "均衡档"
            Text("冷启动保护中 · $tier · 剩 ${(snap.startupGuardRemainMs + 999) / 1000} 秒", color = XColors.Green, fontSize = 11.sp)
        }
    }
}

@Composable
private fun SceneToggleRow(title: String, desc: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = XColors.PanelHi)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = XColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(desc, color = XColors.Muted, fontSize = 11.sp)
            }
            Spacer(Modifier.width(8.dp))
            Text(if (checked) "开启" else "关闭", color = if (checked) XColors.Green else XColors.Muted, fontSize = 11.sp)
            Spacer(Modifier.width(4.dp))
            Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
        }
    }
}

@Composable
private fun SceneOptimizationCard(
    snap: DaemonState,
    busy: Boolean,
    apps: List<AppChoice>,
    onToggle: (String, Boolean) -> Unit,
    onSmart: (Boolean) -> Unit,
    onReapply: () -> Unit,
    onSetCategory: (String, String) -> Unit,
    onClearCategory: (String) -> Unit,
) {
    var showCategoryDialog by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = XColors.Panel), border = BorderStroke(1.dp, XColors.Outline)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("专项优化与智能调度", color = XColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Surface(color = XColors.Green.copy(alpha = 0.15f), shape = RoundedCornerShape(50)) {
                    Text("自动生效", color = XColors.Green, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
            Text("先在 应用包规则 > 智能推荐 > 全局档位 中定档，再对命中专项的应用套用专项配置。原模块按 ${BuiltinApps.categoryInfos().size} 类应用分类推荐，专项优化是其中 4 个高频专项的显式开关。", color = XColors.Muted, fontSize = 11.sp)
            Text("按前台应用自动套用；不改全局档位，离开优化范围即恢复。", color = XColors.Muted, fontSize = 11.sp)
            if (snap.sceneApplied.isNotBlank()) Text("当前已应用：${SchedulerPolicy.sceneDisplayName(snap.sceneApplied)}", color = XColors.Blue, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            SceneToggleRow("相机 / 相册 · 丝滑白名单", "8 核满血 · GPU 6 档 · DDR 2067 起步 · 2.1/2.5/2.7 GHz", snap.sceneCamera, !busy) { onToggle("camera", it) }
            Spacer(Modifier.height(8.dp))
            SceneToggleRow("抖音 / 快手 · 短视频省电", "三丛集限频 · GPU 38 档 · 后台隔离小中核", snap.sceneShortVideo, !busy) { onToggle("shortvideo", it) }
            Spacer(Modifier.height(8.dp))
            SceneToggleRow("音乐 · 后台小核化", "解码锁小核 · 降低蓝牙耗电", snap.sceneMusic, !busy) { onToggle("music", it) }
            Spacer(Modifier.height(8.dp))
            SceneToggleRow("游戏 · 专属优化", "24 个游戏包 · 五档游戏 CPU 上限 · GPU 5 · 全核", snap.sceneGame, !busy) { onToggle("game", it) }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(XColors.Outline))
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("智能调度（分类自动推荐）", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("${BuiltinApps.packageCount()} 个内置包名 · ${BuiltinApps.categoryInfos().size} 类分类；未分类跟随全局", color = XColors.Muted, fontSize = 11.sp)
                }
                Switch(checked = snap.smartEnabled, onCheckedChange = onSmart, enabled = !busy)
            }
            Text("分类推荐：短视频/视频/音乐/小说阅读/社交等 → 省电；游戏/跑分 → 性能；相机 → 均衡。", color = XColors.Muted, fontSize = 11.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (snap.appCategories.isNotEmpty()) Text("已自定义 ${snap.appCategories.size} 个应用分类", color = XColors.Green, fontSize = 11.sp)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { showCategoryDialog = true }, enabled = !busy) { Text("＋ 给分类添加应用", color = XColors.Blue, fontSize = 13.sp) }
            }
            TextButton(onClick = onReapply, enabled = !busy) { Text("立即重放当前策略") }
        }
    }
    if (showCategoryDialog) {
        CategoryAssignDialog(snap, apps, onDismiss = { showCategoryDialog = false }, onAssign = onSetCategory, onClear = onClearCategory)
    }
}

@Composable
private fun CategoryAssignDialog(
    snap: DaemonState,
    apps: List<AppChoice>,
    onDismiss: () -> Unit,
    onAssign: (String, String) -> Unit,
    onClear: (String) -> Unit,
) {
    val infos = remember { BuiltinApps.categoryInfos() }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("ShortVideo") }
    var menu by remember { mutableStateOf(false) }
    val info = infos.firstOrNull { it.category == category } ?: infos.first()
    val needle = query.trim()
    val candidates = if (needle.isBlank()) emptyList() else apps.filter {
        it.label.contains(needle, true) || it.packageName.contains(needle, true)
    }.take(12)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("给分类添加应用", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                Text("先选分类，再搜索应用点「设为」；也可直接按包名添加。自定义分类优先于内置分类。", color = XColors.Muted, fontSize = 12.sp)
                Box {
                    TextButton(onClick = { menu = true }) { Text("分类：${info.label}（推荐 → ${SchedulerPolicy.displayName(info.recommendedMode)}） ▾", color = XColors.Blue, fontSize = 13.sp) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        infos.forEach { i ->
                            DropdownMenuItem(text = { Text("${i.label} · 推荐 ${SchedulerPolicy.displayName(i.recommendedMode)}") }, onClick = { category = i.category; menu = false })
                        }
                    }
                }
                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("搜索应用名 / 包名") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (needle.isBlank()) Text("输入应用名或包名查找已安装应用", color = XColors.Muted, fontSize = 11.sp)
                candidates.forEach { app ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(app.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(app.packageName, fontSize = 10.sp, color = XColors.Muted)
                        }
                        TextButton(onClick = { onAssign(app.packageName, category); query = "" }) { Text("设为${info.label}", fontSize = 12.sp) }
                    }
                }
                if (needle.isNotBlank() && candidates.isEmpty()) {
                    Text("没有匹配到已加载的应用，可直接按包名添加到「${info.label}」。", color = XColors.Muted, fontSize = 11.sp)
                    TextButton(onClick = { onAssign(needle, category); query = "" }) { Text("按包名设为${info.label}", fontSize = 12.sp) }
                }
                if (snap.appCategories.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("已添加的自定义分类", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    snap.appCategories.forEach { (pkgName, cat) ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("$pkgName → ${BuiltinApps.categoryLabel(cat)}", fontSize = 11.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onClear(pkgName) }) { Text("移除", fontSize = 12.sp) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("完成") } },
    )
}

@Composable
private fun AppPolicyRow(app: AppChoice, category: String, mode: String?, onSet: (String) -> Unit, onClear: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val accent = if (mode != null) modeColor(mode) else XColors.Muted
    val recommended = if (category.isBlank()) null else BuiltinApps.recommendedModeForCategory(category)
    val pillColor = if (mode != null) modeColor(mode) else if (recommended != null) XColors.Green else XColors.Muted
    val pillText = when { mode != null -> SchedulerPolicy.displayName(mode); recommended != null -> "智能·${SchedulerPolicy.displayName(recommended)}"; else -> "跟随全局" }
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = XColors.PanelHi),
        border = BorderStroke(1.dp, if (mode != null) accent.copy(alpha = 0.45f) else XColors.Outline),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (app.icon != null) {
                Image(bitmap = app.icon.asImageBitmap(), contentDescription = app.label, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
            } else {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                    Text(app.label.take(1).ifEmpty { "A" }, color = accent, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(app.label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (app.isGame) { Spacer(Modifier.width(4.dp)); Text("游戏", color = XColors.Purple, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) }
                    if (app.isSystem) { Spacer(Modifier.width(4.dp)); Text("系统", color = XColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) }
                }
                Text(app.packageName, color = XColors.Muted, fontSize = 11.sp)
                if (category.isNotBlank() && recommended != null) Text("分类：${BuiltinApps.categoryLabel(category)} → ${SchedulerPolicy.displayName(recommended)}", color = XColors.Green, fontSize = 10.sp)
            }
            Box {
                TextButton(
                    onClick = { expanded = true },
                    modifier = Modifier.background(pillColor.copy(alpha = 0.14f), RoundedCornerShape(50)).height(32.dp),
                ) { Text("$pillText ▾", color = pillColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text("跟随全局", color = XColors.Muted) }, onClick = { onClear(); expanded = false })
                    SchedulerPolicy.MODE_ORDER.forEach { id ->
                        DropdownMenuItem(text = { Text(SchedulerPolicy.displayName(id), color = modeColor(id)) }, onClick = { onSet(id); expanded = false })
                    }
                }
            }
        }
    }
}

private data class SwitchEvent(val ts: Long, val mode: String, val app: String)

private fun switchEvents(hist: List<HistoryPoint>): List<SwitchEvent> {
    val out = mutableListOf<SwitchEvent>()
    var lastMode: String? = null
    var lastApp: String? = null
    for (p in hist) {
        if (lastMode != null && (p.effectiveMode != lastMode || p.foregroundPackage != lastApp)) {
            out.add(SwitchEvent(p.ts, p.effectiveMode, p.foregroundPackage))
        }
        lastMode = p.effectiveMode
        lastApp = p.foregroundPackage
    }
    return out
}

private fun dischargeTimeUnit(spanMs: Long): String = when {
    spanMs < 60_000L -> "秒"
    spanMs < 3_600_000L -> "分钟"
    else -> "小时"
}

private fun dischargeTickLabel(elapsedMs: Long, spanMs: Long): String {
    val value = when {
        spanMs < 60_000L -> elapsedMs / 1000.0
        spanMs < 3_600_000L -> elapsedMs / 60_000.0
        else -> elapsedMs / 3_600_000.0
    }
    return "%.1f".format(value).let { if (it.endsWith(".0")) it.dropLast(2) else it }
}

internal fun dischargeAxisMaxMw(hist: List<HistoryPoint>): Float {
    val peak = hist.maxOfOrNull { (-it.powerMw).coerceAtLeast(0L) } ?: 0L
    return (((peak.coerceAtLeast(500L) + 499) / 500) * 500).toFloat()
}

internal fun dischargeHeightFraction(consumptionMw: Float, maxMw: Float): Float =
    (consumptionMw.coerceAtLeast(0f) / maxMw.coerceAtLeast(1f)).coerceIn(0f, 1f) * 0.96f

@Composable
private fun PowerChart(hist: List<HistoryPoint>) {
    if (hist.size < 2) { Text("正在采样… 每秒一次，至少 2 个点后画曲线", color = XColors.Muted); return }
    val spanMs = (hist.last().ts - hist.first().ts).coerceAtLeast(1L)
    Canvas(Modifier.fillMaxWidth().height(210.dp)) {
        val leftPad = 54.dp.toPx()
        val rightPad = 18.dp.toPx()
        val topPad = 10.dp.toPx()
        val bottomPad = 30.dp.toPx()
        val plotW = size.width - leftPad - rightPad
        val plotH = size.height - topPad - bottomPad
        val maxMw = dischargeAxisMaxMw(hist)

        val labelPaint = android.graphics.Paint().apply {
            color = XColors.Muted.toArgb(); textSize = 11.sp.toPx(); isAntiAlias = true
            textAlign = android.graphics.Paint.Align.RIGHT
        }
        for (i in 0..4) {
            val y = topPad + plotH * i / 4f
            drawLine(XColors.Outline.copy(alpha = if (i == 4) 0.95f else 0.45f), androidx.compose.ui.geometry.Offset(leftPad, y), androidx.compose.ui.geometry.Offset(size.width - rightPad, y), strokeWidth = if (i == 4) 2f else 1f)
            val mw = maxMw * (4 - i) / 4f
            val label = when {
                i == 4 -> "0 W"
                mw >= 1000f -> "-%.1f W".format(mw / 1000f)
                else -> "-%.0f mW".format(mw)
            }
            drawContext.canvas.nativeCanvas.drawText(label, leftPad - 4.dp.toPx(), y + 3.5.dp.toPx(), labelPaint)
        }

        val timePaint = android.graphics.Paint().apply {
            color = XColors.Muted.toArgb(); textSize = 10.sp.toPx(); isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
        for (i in 0 until 10) {
            val t = i / 9f
            val x = leftPad + plotW * t
            drawLine(XColors.Outline.copy(alpha = 0.22f), androidx.compose.ui.geometry.Offset(x, topPad), androidx.compose.ui.geometry.Offset(x, topPad + plotH), strokeWidth = 1f)
            timePaint.textAlign = when (i) { 0 -> android.graphics.Paint.Align.LEFT; 9 -> android.graphics.Paint.Align.RIGHT; else -> android.graphics.Paint.Align.CENTER }
            val elapsed = spanMs * i / 9L
            drawContext.canvas.nativeCanvas.drawText(dischargeTickLabel(elapsed, spanMs), x, size.height - 4.dp.toPx(), timePaint)
        }

        val smoothed = FloatArray(hist.size) { i ->
            var sum = 0f
            var weight = 0f
            for (k in -2..2) {
                val j = (i + k).coerceIn(0, hist.lastIndex)
                val w = 3f - kotlin.math.abs(k.toFloat())
                sum += hist[j].powerMw.toFloat() * w
                weight += w
            }
            sum / weight
        }
        var previous: androidx.compose.ui.geometry.Offset? = null
        for (i in hist.indices) {
            val x = leftPad + plotW * (i / (hist.size - 1f))
            val consumption = (-smoothed[i]).coerceAtLeast(0f)
            val y = topPad + plotH * (1f - dischargeHeightFraction(consumption, maxMw))
            val point = androidx.compose.ui.geometry.Offset(x, y)
            previous?.let { start ->
                drawLine(
                    color = modeColor(hist[i].effectiveMode.ifBlank { "balance" }),
                    start = start,
                    end = point,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            previous = point
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        SchedulerPolicy.MODE_ORDER.forEach { mode ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(modeColor(mode)))
                Spacer(Modifier.width(4.dp))
                Text(SchedulerPolicy.displayName(mode), color = modeColor(mode), fontSize = 12.sp)
            }
        }
    }
    Text("横轴：放电时间（${dischargeTimeUnit(spanMs)}，10 个刻度） · 纵轴：耗电功率（只保留负半轴，0 W 在底部，越往上耗电越大）", color = XColors.Muted, fontSize = 12.sp)
}

@Composable
private fun TimelineChart(hist: List<HistoryPoint>) {
    if (hist.size < 2) { Text("正在采样… 每秒一次", color = XColors.Muted); return }
    Canvas(Modifier.fillMaxWidth().height(42.dp)) {
        for (i in hist.indices) {
            val mode = hist[i].effectiveMode.ifBlank { "balance" }
            val left = size.width * i / hist.size
            val right = size.width * (i + 1) / hist.size
            drawRect(modeColor(mode).copy(alpha = 0.85f), topLeft = androidx.compose.ui.geometry.Offset(left, 0f), size = androidx.compose.ui.geometry.Size(right - left, size.height))
        }
    }
    Row(Modifier.fillMaxWidth()) { Text("最早", color = XColors.Muted, fontSize = 10.sp); Spacer(Modifier.weight(1f)); Text("现在", color = XColors.Muted, fontSize = 10.sp) }
    val total = hist.size.coerceAtLeast(1)
    SchedulerPolicy.MODE_ORDER.forEach { mode ->
        val sec = hist.count { it.effectiveMode == mode }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 1.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(modeColor(mode)))
            Spacer(Modifier.width(6.dp))
            Text("${SchedulerPolicy.displayName(mode)} $mode · ${durationText(sec * 1000L)} · ${sec * 100 / total}%", color = XColors.Text, fontSize = 12.sp)
        }
    }
}

@Composable
private fun AppUsageBars(hist: List<HistoryPoint>) {
    val groups = hist.groupBy { if (it.foregroundPackage.isBlank() || it.foregroundPackage == "com.x200s.smartgov.control") "X200s 调度" else it.foregroundPackage }
    if (groups.isEmpty()) { Text("还没有前台应用采样。", color = XColors.Muted); return }
    val maxSec = groups.values.maxOf { it.size }.coerceAtLeast(1)
    groups.entries.sortedByDescending { it.value.size }.take(8).forEach { (pkg, points) ->
        val sec = points.size
        val mode = points.groupingBy { it.effectiveMode }.eachCount().maxByOrNull { it.value }?.key ?: "balance"
        Column(Modifier.padding(vertical = 3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(pkg, Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("${durationText(sec * 1000L)} · ${SchedulerPolicy.displayName(mode)}", color = modeColor(mode), fontSize = 11.sp)
            }
            LinearProgressIndicator(
                progress = { sec.toFloat() / maxSec },
                modifier = Modifier.fillMaxWidth().height(5.dp),
                color = modeColor(mode), trackColor = XColors.Outline,
            )
        }
    }
    Text("按 1s 采样的前台包名累计（最近 ${durationText(hist.size * 1000L)}）", color = XColors.Muted, fontSize = 11.sp)
}

@Composable
private fun PowerScreen(vm: AppViewModel) {
    val state = vm.state
    val hist = state.history
    val timeline = state.timeline
    val snap = state.snapshot
    Column(Modifier.fillMaxSize().verticalScroll(remember { ScrollState(0) })) {
        PageHeader("TELEMETRY", "曲线", "功率曲线 · 调度时间线 · 应用使用")
        if (!state.rootAvailable) { BasicSnapshotCard(state.basic); return@Column }
        if (snap == null) { Text("守护未连接。", color = XColors.Muted); return@Column }
        val boundary = state.powerBoundaryTs
        Text(
            if (boundary != null) "统计起点：上次充电结束 ${stampDay(boundary)} · 非充电时记录常驻 power_log.csv，充电时暂停采样，重启/升级后仍从这里开始"
            else "尚无「充电结束」节点：当前从 power_log.csv 最早的记录起算。拔线（Charging→非Charging）后自动从那一刻重新起算。",
            color = XColors.Green, fontSize = 12.sp,
        )
        TextButton(onClick = { vm.loadPowerHistory() }) { Text("重新读取功率记录") }

        SectionCard("实时功耗（电池端估算）") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(powerText(snap.powerMw), color = if (snap.powerMw >= 0) XColors.Green else XColors.Amber, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.width(10.dp))
                StatusPill(powerLabel(snap.powerMw), if (snap.powerMw >= 0) XColors.Green else XColors.Amber)
            }
            KeyValue("电池电压", if (snap.batteryVoltageUv > 0) "%.3f V".format(snap.batteryVoltageUv / 1_000_000.0) else "--")
            KeyValue("电流", if (snap.batteryCurrentUa != 0L) "${snap.batteryCurrentUa / 1000} mA" else "--")
            KeyValue("电池温度", if (snap.batteryTempC >= 0) "%.1f°C".format(snap.batteryTempC) else "--")
            KeyValue("SoC 温度", if (snap.socTempMilliC >= 0) "%.1f°C".format(snap.socTempMilliC / 1000.0) else "--")
            Text("口径：V×I 电池端估算，Charging 为正、Discharging 为负；不是墙插功耗。", color = XColors.Muted, fontSize = 12.sp)
        }

        val histSpanMs = if (hist.size >= 2) hist.last().ts - hist.first().ts else 0L
        SectionCard("功率曲线 · ${if (boundary != null) "从上次充电结束起 · " else ""}${durationText(if (histSpanMs > 0) histSpanMs else hist.size * 1000L)}") {
            PowerChart(hist)
            val avg = if (hist.isEmpty()) 0L else hist.sumOf { kotlin.math.abs(it.powerMw) } / hist.size
            val peak = hist.maxOfOrNull { kotlin.math.abs(it.powerMw) } ?: 0L
            val tempMax = hist.maxOfOrNull { it.socTempMilliC }?.takeIf { it > 0 }?.let { "%.1f°C".format(it / 1000.0) } ?: "--"
            Text("平均耗电 ${"%.2f".format(avg / 1000.0)} W · 峰值 ${"%.2f".format(peak / 1000.0)} W · 最高 SoC 温度 $tempMax · 当前 ${powerText(snap.powerMw)}", color = XColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text("重点看三点：① 只画放电段，0 W 在底部，越往上耗电越大（功率仍是负值，轴方向与原图一致）；② 横轴是上次充电结束后的放电时间，10 个刻度，单位随时长自动变 秒/分钟/小时；③ 线色 = 当时调度档位，5 点平滑。", color = XColors.Muted, fontSize = 12.sp)
        }

        SectionCard("调度策略时间线（最近 ${durationText(timeline.size * 1000L)}）") {
            TimelineChart(timeline)
        }

        SectionCard("应用使用时间") { AppUsageBars(timeline) }

        SectionCard("最近调度切换") {
            val changes = switchEvents(timeline)
            if (changes.isEmpty()) Text("暂无切换记录（切换应用或档位后这里会出现）。", color = XColors.Muted, fontSize = 12.sp)
            changes.takeLast(10).reversed().forEach { ev ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(hhmmss(ev.ts), color = XColors.Muted, fontSize = 11.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(SchedulerPolicy.displayName(ev.mode), color = modeColor(ev.mode), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(if (ev.app.isBlank() || ev.app == "com.x200s.smartgov.control") "X200s 调度" else ev.app, color = XColors.Text, fontSize = 11.sp)
                }
            }
        }

        SectionCard("功率记录（power_log.csv）") {
            Text("守护非充电时每秒 append 一行，列名同 v2.4 power-recorder.sh，保留最近 7200 行；充电中不采样，只保留一条充电开始标记。文件：/data/adb/x200s_control/power_log.csv", color = XColors.Muted, fontSize = 12.sp)
            Button(onClick = { vm.call("getPowerLog") }, enabled = !state.busy) { Text("读取最近 120 行功率记录") }
            Spacer(Modifier.height(4.dp))
            LogViewport(state.powerLogText ?: "尚未读取。", maxHeight = 210)
        }

        SectionCard("采样说明") {
            Text("数据来自守护每秒写 timeline_log.csv（策略时间线/应用使用时间/最近调度切换，充电时照常记录，滚动保留最近 7200 行）；功率档采样只在非充电时写 power_log.csv（滚动保留最近 7200 行）。功率：电池 voltage_now×current_now 估算；统计从最后一次 Charging→非Charging 的充电结束点开始，重启/升级不丢；功率曲线颜色按 effectiveMode；曲线为 5 点加权平滑；策略时间线按 effectiveMode 着色；应用使用时间按 1s 的前台包名采样累计。", color = XColors.Muted, fontSize = 12.sp)
        }
    }
}
