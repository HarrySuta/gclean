package dev.gclean.app.ui

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowInsetsControllerCompat
import dev.gclean.app.ui.screen.about.GcleanAboutScreen
import dev.gclean.app.ui.screen.gclean.GcleanSecondaryPage
import dev.gclean.app.ui.screen.gclean.LocalGcleanPageOpener
import dev.gclean.app.ui.screen.home.HomePagerMiuix
import dev.gclean.app.ui.screen.settings.SettingPagerMiuix
import dev.gclean.app.ui.util.CustomTextKey
import dev.gclean.app.ui.util.LocalCustomTexts
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // 默认 enableEdgeToEdge 会给导航栏叠一层半透明白色 scrim（小白条下方白带）。
        // 与 上游一致：显式全透明，让页面底色一直铺到屏幕最底。
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // API 29+ 系统默认给导航栏叠一层半透明「对比度遮罩」(isNavigationBarContrastEnforced)，
        // 叠在底栏上就是小白条下方那条突兀白带。页面底部自有底栏，关掉它让底栏色一直铺到底。
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        // 净果自己的初始化：框架服务绑定 + 状态快照拉取（数据源接 StatusStore）
        try {
            dev.gclean.module.ui.SettingsStore.init(this)
            // （原 pullFromFramework 已废弃：注入侧改走显式广播，remote status 无人写入）
        } catch (_: Throwable) {
        }
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = true
        controller.isAppearanceLightNavigationBars = true
        setContent {
            val dark = isSystemInDarkTheme()
            val theme = remember(dark) {
                ThemeController(
                    if (dark) ColorSchemeMode.Dark else ColorSchemeMode.Light,
                    keyColor = Color(0xFF36D167),
                    isDark = dark,
                    paletteStyle = ThemePaletteStyle.TonalSpot,
                    colorSpec = ThemeColorSpec.Spec2025,
                )
            }
            MiuixTheme(controller = theme) {
                MainScreen()
            }
        }
    }
}

@Composable
fun MainScreen() {
    val ctx = LocalContext.current
    // 数据/连接变化（框架绑定、状态推送）→ 重组重读。必须在本组合体里读，
    // 依赖才挂在本层；事件驱动，不轮询。
    val dataTick = gcleanDataTick.intValue
    DisposableEffect(Unit) {
        val listener = registerDataTickListener()
        onDispose { unregisterDataTickListener(listener) }
    }
    // 未启用提示按真实原因分流（未启用 / 已启用但作用域未勾选）
    val homeHint = when {
        !dev.gclean.module.ui.SettingsStore.connected() ->
            "模块未在框架中启用，启用并勾选作用域后强停红果生效"
        dev.gclean.module.ui.SettingsStore.scopeContains(dev.gclean.module.Constants.PKG_HONGGUO) != true ->
            "已启用，但未勾选红果短剧作用域，勾选后强停红果生效"
        else -> "模块未在框架中启用，启用并勾选作用域后强停红果生效"
    }
    val openPage = remember { mutableStateOf<String?>(null) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()
    var settled by remember { mutableIntStateOf(0) }
    LaunchedEffect(pagerState.settledPage) {
        settled = pagerState.settledPage
    }

    CompositionLocalProvider(LocalGcleanPageOpener provides { page -> openPage.value = page }) {
        Box(Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = MiuixTheme.colorScheme.surface,
                bottomBar = {
                    // 底栏连手势条区域一起铺「底栏色」(surfaceContainer=247)，与导航栏同色；
                    // 否则手势区露出页面白底(surface=255)，形成小白条下方突兀白带
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(MiuixTheme.colorScheme.surfaceContainer)
                    ) {
                        NavigationBar {
                            NavigationBarItem(
                                selected = settled == 0,
                                onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                                icon = MiuixIcons.Home,
                                label = "主页",
                            )
                            NavigationBarItem(
                                selected = settled == 1,
                                onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                                icon = MiuixIcons.Settings,
                                label = "设置",
                            )
                        }
                    }
                },
            ) { inner ->
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize().padding(inner),
                    overscrollEffect = null,
                ) { page ->
                    when (page) {
                        0 -> CompositionLocalProvider(
                            LocalCustomTexts provides mapOf(
                                CustomTextKey.HOME_STATUS_INSTALL_HINT.key to homeHint,
                                // 两方块文案换净果两大核心支柱（上游原为「超级用户 / 模块」）
                                CustomTextKey.HOME_STATS_SUPERUSER.key to "广告拦截",
                                CustomTextKey.HOME_STATS_MODULE.key to "界面净化",
                            ),
                        ) {
                            HomePagerMiuix(
                                state = remember(dataTick) { buildGcleanHomeState(ctx) },
                                actions = remember(dataTick) {
                                    gcleanHomeActions(ctx, onOpenCategory = { openPage.value = it })
                                },
                                bottomInnerPadding = androidx.compose.ui.unit.Dp(0f),
                            )
                        }
                        1 -> SettingPagerMiuix(
                            uiState = defaultSettingsState(),
                            actions = gcleanSettingsActions(
                                ctx,
                                onOpenAbout = { openPage.value = "about" },
                            ),
                            bottomInnerPadding = androidx.compose.ui.unit.Dp(0f),
                        )
                    }
                }
            }

            // 二级页（整页，不弹窗）：兼容性检查 / 诊断工具箱 / 关于
            when (openPage.value) {
                "compat" -> GcleanSecondaryPage(
                    title = "兼容性检查",
                    sections = gcleanCompatSections(ctx),
                    onBack = { openPage.value = null },
                )
                "diag" -> GcleanSecondaryPage(
                    title = "诊断工具箱",
                    sections = gcleanDiagSections(ctx),
                    onBack = { openPage.value = null },
                )
                "ad" -> GcleanSecondaryPage(
                    title = "广告拦截",
                    sections = gcleanCategorySections(
                        ctx, "广告拦截",
                        arrayOf(dev.gclean.module.Constants.CAP_AD_GATE, dev.gclean.module.Constants.CAP_AD_SPLASH),
                    ),
                    onBack = { openPage.value = null },
                )
                "purify" -> GcleanSecondaryPage(
                    title = "界面净化",
                    sections = gcleanCategorySections(
                        ctx, "界面净化", dev.gclean.module.Constants.PURIFY_CAP_KEYS,
                    ),
                    onBack = { openPage.value = null },
                )
                "about" -> GcleanAboutScreen(
                    versionName = gcleanVersionSummary(ctx),
                    onBack = { openPage.value = null },
                    onOpenLink = { gcleanOpenUrl(ctx, it) },
                )
            }
        }
    }
}
