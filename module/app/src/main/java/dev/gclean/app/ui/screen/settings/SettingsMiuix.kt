package dev.gclean.app.ui.screen.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.gclean.app.ui.buildGcleanSettingsState
import dev.gclean.app.ui.screen.gclean.LocalGcleanPageOpener
import dev.gclean.app.ui.gcleanRequestClearCache
import dev.gclean.app.ui.gcleanRequestResetDefaults
import dev.gclean.app.ui.gcleanVerboseEnabled
import dev.gclean.app.ui.component.miuix.AppCard
import dev.gclean.app.ui.component.miuix.AppScaffold
import dev.gclean.app.ui.theme.LocalBackgroundImagePath
import dev.gclean.app.ui.theme.LocalEnableBlur
import dev.gclean.app.ui.theme.backgroundAwareCardColors
import dev.gclean.app.ui.util.BlurredBar
import dev.gclean.app.ui.util.CustomTextKey
import dev.gclean.app.ui.util.customText
import dev.gclean.app.ui.util.rememberBlurBackdrop
import dev.gclean.app.ui.viewmodel.MainPageRequest
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.time.Duration.Companion.milliseconds

/**
 * @author weishu
 * @date 2023/1/1.
 */
@Composable
fun SettingPagerMiuix(
    uiState: SettingsUiState,
    actions: SettingsScreenActions,
    bottomInnerPadding: Dp,
    sectionRequest: MainPageRequest? = null,
    onSectionConsumed: (Long) -> Unit = {},
) {
    val scrollBehavior = MiuixScrollBehavior()
    val anchorRequesters = remember { mutableMapOf<String, BringIntoViewRequester>() }
    fun requester(anchor: String): BringIntoViewRequester =
        anchorRequesters.getOrPut(anchor) { BringIntoViewRequester() }

    LaunchedEffect(sectionRequest?.token) {
        val request = sectionRequest ?: return@LaunchedEffect
        delay(120.milliseconds)
        val anchor = SettingsSection.normalize(request.section)
        val target = anchorRequesters[SettingsSection.cardFor(anchor)]
            ?: anchorRequesters[SettingsSection.GENERAL]
        target?.bringIntoView()
        onSectionConsumed(request.token)
    }

    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val hasCustomBackground = LocalBackgroundImagePath.current.isNotEmpty()

    AppScaffold(
        containerColor = if (hasCustomBackground) Color.Transparent else colorScheme.surface,
        topBar = {
            BlurredBar(backdrop = backdrop, scrollBehavior = scrollBehavior) {
                TopAppBar(
                    color = Color.Transparent,
                    title = customText(CustomTextKey.PAGE_SETTINGS),
                    scrollBehavior = scrollBehavior
                )
            }
        },
        popupHost = { },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .padding(horizontal = 12.dp),
                contentPadding = innerPadding,
                overscrollEffect = null,
            ) {
                item {
                    val ctx = LocalContext.current
                    val data = buildGcleanSettingsState(ctx)
                    val pageOpener = LocalGcleanPageOpener.current
                    val verbose = remember(data.verboseEnabled) {
                        mutableStateOf(data.verboseEnabled)
                    }
                    // 「功能总览」卡已删：功能在红果面板里直接可见，设置里不再放重复入口

                    // 状态与诊断
                    AppCard(
                        modifier = Modifier
                            .bringIntoViewRequester(requester(SettingsSection.DIAGNOSTICS))
                            .padding(top = 12.dp)
                            .fillMaxWidth(),
                        colors = backgroundAwareCardColors(),
                    ) {
                        ArrowPreference(
                            title = "兼容性检查",
                            summary = data.compatSummary,
                            startAction = {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Rule,
                                    modifier = Modifier.padding(end = 6.dp),
                                    contentDescription = "兼容性检查",
                                    tint = colorScheme.onBackground
                                )
                            },
                            onClick = { pageOpener("compat") }
                        )
                        ArrowPreference(
                            title = "诊断工具箱",
                            summary = data.diagSummary,
                            startAction = {
                                Icon(
                                    Icons.Rounded.BugReport,
                                    modifier = Modifier.padding(end = 6.dp),
                                    contentDescription = "诊断工具箱",
                                    tint = colorScheme.onBackground
                                )
                            },
                            onClick = { pageOpener("diag") }
                        )
                    }

                    // 工具（模块级：开关与调试都在红果面板，这里只留两个命令通道）
                    AppCard(
                        modifier = Modifier
                            .bringIntoViewRequester(requester(SettingsSection.MODULE_BEHAVIOUR))
                            .padding(top = 12.dp)
                            .fillMaxWidth(),
                        colors = backgroundAwareCardColors(),
                    ) {
                        SwitchPreference(
                            title = "详细调试日志",
                            summary = "输出更详细的注入日志（重启红果后生效）",
                            startAction = {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Article,
                                    modifier = Modifier.padding(end = 6.dp),
                                    contentDescription = "详细调试日志",
                                    tint = colorScheme.onBackground
                                )
                            },
                            enabled = data.connected,
                            checked = verbose.value,
                            onCheckedChange = { on ->
                                actions.onSetEnableWebDebugging(on)
                                // 读回真实值，写失败时自动回滚
                                verbose.value = gcleanVerboseEnabled(ctx)
                            }
                        )
                        ArrowPreference(
                            title = "清除适配缓存",
                            summary = "清除宿主侧 dex 适配缓存（重启红果后生效）",
                            startAction = {
                                Icon(
                                    Icons.Rounded.DeleteSweep,
                                    modifier = Modifier.padding(end = 6.dp),
                                    contentDescription = "清除适配缓存",
                                    tint = colorScheme.onBackground
                                )
                            },
                            onClick = { gcleanRequestClearCache(ctx) }
                        )
                        ArrowPreference(
                            title = "恢复默认配置",
                            summary = "清空本模块的全部开关设置，全部回到默认（立即生效）",
                            startAction = {
                                Icon(
                                    Icons.Rounded.Restore,
                                    modifier = Modifier.padding(end = 6.dp),
                                    contentDescription = "恢复默认配置",
                                    tint = colorScheme.onBackground
                                )
                            },
                            onClick = { gcleanRequestResetDefaults(ctx) }
                        )
                    }

                    // 关于（唯一入口，源码/反馈/许可都在关于页内）
                    AppCard(
                        modifier = Modifier
                            .bringIntoViewRequester(requester("about"))
                            .padding(vertical = 12.dp)
                            .fillMaxWidth(),
                        colors = backgroundAwareCardColors(),
                    ) {
                        ArrowPreference(
                            title = "关于",
                            summary = "Gclean · 红果短剧本地净化模块",
                            startAction = {
                                Icon(
                                    Icons.Rounded.Description,
                                    modifier = Modifier.padding(end = 6.dp),
                                    contentDescription = "关于",
                                    tint = colorScheme.onBackground
                                )
                            },
                            onClick = { actions.onOpenAbout() }
                        )
                    }

                    Spacer(Modifier.height(bottomInnerPadding))
                }
            }
        }
    }
}
