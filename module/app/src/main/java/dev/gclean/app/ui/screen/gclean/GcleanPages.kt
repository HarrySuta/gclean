package dev.gclean.app.ui.screen.gclean

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gclean.app.ui.GcleanPageSection
import dev.gclean.app.ui.GcleanSectionKind
import dev.gclean.app.ui.component.miuix.AppCard
import dev.gclean.app.ui.component.miuix.AppScaffold
import dev.gclean.app.ui.screen.home.SpecSheet
import dev.gclean.app.ui.theme.LocalBackgroundImagePath
import dev.gclean.app.ui.theme.LocalEnableBlur
import dev.gclean.app.ui.theme.backgroundAwareCardColors
import dev.gclean.app.ui.util.BlurredBar
import dev.gclean.app.ui.util.rememberBlurBackdrop
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * 二级页打开器（"compat" / "diag" / "ad" / "purify" / "about"）。
 * MainActivity 提供实现，设置页/两方块调用——所有详情一律进整页，不用弹窗。
 */
val LocalGcleanPageOpener = compositionLocalOf<(String) -> Unit> { {} }

/** 状态圆点配色：与服务端日志的 success/fail 语义一致（绿=已挂载，橙=未适配，蓝=已命中）。 */
private fun statusDotColor(value: String): Color = when {
    value.startsWith("已挂载") -> Color(0xFF34C759)
    value.startsWith("已命中") -> Color(0xFF3B82F6)
    value.startsWith("未适配") -> Color(0xFFF5A524)
    else -> Color(0xFF9AA0A6)
}

/**
 * 净果二级页：**上游「工具」二级页同款壳**（AppScaffold + TopAppBar 返回箭头 + 大标题 +
 * 浅灰底）+ 上游 SpecSheet 纯文本行。台账行带状态圆点，日志行按控制台式（级别标签配色）。
 * 接系统返回键回上一级。
 */
@Composable
fun GcleanSecondaryPage(
    title: String,
    sections: List<GcleanPageSection>,
    onBack: () -> Unit,
) {
    // 系统返回键 → 回上一级（否则会直接退出整个 App）
    BackHandler(onBack = onBack)

    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val hasCustomBackground = LocalBackgroundImagePath.current.isNotEmpty()
    val barColor = if (blurActive || hasCustomBackground) Color.Transparent else colorScheme.surface

    AppScaffold(
        topBar = {
            BlurredBar(backdrop) {
                TopAppBar(
                    color = barColor,
                    title = title,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            val layoutDirection = LocalLayoutDirection.current
                            Icon(
                                modifier = Modifier.graphicsLayer {
                                    if (layoutDirection == LayoutDirection.Rtl) scaleX = -1f
                                },
                                imageVector = MiuixIcons.Back,
                                contentDescription = null
                            )
                        }
                    }
                )
            }
        },
        popupHost = { },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                .fillMaxHeight()
                .scrollEndHaptic()
                .overScrollVertical()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .padding(horizontal = 12.dp),
            contentPadding = innerPadding,
            overscrollEffect = null,
        ) {
            sections.forEach { section ->
                item {
                    Column {
                        if (section.title.isNotBlank()) {
                            Text(
                                text = section.title,
                                modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 4.dp),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.primary,
                            )
                        }
                        when (section.kind) {
                            GcleanSectionKind.INFO -> SpecSheet(
                                rows = section.rows,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )

                            GcleanSectionKind.LEDGER -> LedgerSheet(
                                rows = section.rows,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )

                            GcleanSectionKind.LOG -> LogSheet(
                                lines = section.rows.map { it.first },
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 功能台账：每行「状态圆点 + 名称 + 状态」，纯展示不可点。 */
@Composable
private fun LedgerSheet(
    rows: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier = modifier.fillMaxWidth(),
        colors = backgroundAwareCardColors(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            rows.forEachIndexed { index, (label, value) ->
                if (index > 0) {
                    HorizontalDivider()
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusDotColor(value))
                    )
                    Text(
                        text = label,
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = value,
                        modifier = Modifier.weight(1f),
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        color = colorScheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
    }
}

/** 解析一行日志：`<时间戳> <优先级数字>/Gclean: <消息>`。 */
private data class LogEntry(val level: String, val color: Color, val message: String)

private fun parseLogLine(raw: String): LogEntry {
    val sep = "/Gclean: "
    val idx = raw.indexOf(sep)
    val head = if (idx >= 0) raw.substring(0, idx) else ""
    val message = if (idx >= 0) raw.substring(idx + sep.length) else raw
    return when (head.trim().split(' ').lastOrNull()?.toIntOrNull()) {
        6 -> LogEntry("ERROR", Color(0xFFE5484D), message)  // 红
        5 -> LogEntry("WARN", Color(0xFFF5A524), message)   // 橙
        3 -> LogEntry("DEBUG", Color(0xFF8A8F98), message)  // 灰
        else -> LogEntry("INFO", Color(0xFF3B82F6), message) // 蓝（默认按 INFO）
    }
}

/** 日志面板：等宽字体 + 彩色级别标签，套 AppCard 框，保持 上游观感不割裂。 */
@Composable
private fun LogSheet(
    lines: List<String>,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier = modifier.fillMaxWidth(),
        colors = backgroundAwareCardColors(),
    ) {
        LazyColumn(
            modifier = Modifier
                .heightIn(max = 260.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            // 切断过冲传导：滑到顶/底后再滑不会带动整个页面（历史缺陷 #9）
            overscrollEffect = null,
        ) {
            item {
                // 复制按钮：把当前日志全文写进剪贴板（历史缺陷 #9 的第二个诉求）
                val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Text(
                        text = "复制日志",
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colorScheme.primary.copy(alpha = 0.12f))
                            .clickable {
                                clipboard.setText(
                                    androidx.compose.ui.text.AnnotatedString(lines.joinToString("\n"))
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        color = colorScheme.primary,
                    )
                }
            }
            items(lines.size) { idx ->
                val raw = lines[idx]
                val entry = parseLogLine(raw)
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = entry.level,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(entry.color.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = entry.color,
                    )
                    Text(
                        text = entry.message,
                        modifier = Modifier.weight(1f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
