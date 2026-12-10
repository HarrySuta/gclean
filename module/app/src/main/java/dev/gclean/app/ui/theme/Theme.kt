package dev.gclean.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults

/** 背景图路径（我们恒定无自定义背景）。 */
val LocalBackgroundImagePath = staticCompositionLocalOf { "" }

/** 模糊/玻璃开关。 */
val LocalEnableBlur = staticCompositionLocalOf { true }
val LocalEnableProgressiveBlur = staticCompositionLocalOf { false }
val LocalEnableFloatingBottomBar = staticCompositionLocalOf { false }
val LocalEnableFloatingBottomBarBlur = staticCompositionLocalOf { false }
val LocalEnableNavigationBadge = staticCompositionLocalOf { false }
val LocalCardBackgroundAlpha = staticCompositionLocalOf { 1f }

/** 外观覆盖占位。 */
val LocalAppearanceOverlay = staticCompositionLocalOf<Any?> { null }

@Composable
@ReadOnlyComposable
fun isInDarkTheme(): Boolean = isSystemInDarkTheme()

/** 背景感知色（无自定义背景时恒定不透明）。 */
fun backgroundAwareColor(color: Color, backgroundAlpha: Float = 1f): Color = color

@Composable
fun backgroundAwareCardColors(): CardColors = CardDefaults.defaultColors()

/** AI 主题包装占位。 */
@Composable
fun AiAssistantMaterialTheme(content: @Composable () -> Unit) {
    content()
}

/** ColorSpec 版本选择（materialkolor 2025 调色板支持判定）。 */
fun com.materialkolor.dynamiccolor.ColorSpec.SpecVersion.effectiveFor(
    style: com.materialkolor.PaletteStyle,
): com.materialkolor.dynamiccolor.ColorSpec.SpecVersion {
    val supports = style == com.materialkolor.PaletteStyle.TonalSpot ||
            style == com.materialkolor.PaletteStyle.Neutral ||
            style == com.materialkolor.PaletteStyle.Vibrant ||
            style == com.materialkolor.PaletteStyle.Expressive
    return if (this == com.materialkolor.dynamiccolor.ColorSpec.SpecVersion.SPEC_2025 && !supports) {
        com.materialkolor.dynamiccolor.ColorSpec.SpecVersion.SPEC_2021
    } else this
}

/** 应用背景层占位（恒定 null）。 */
val LocalAppBackgroundBackdrop = staticCompositionLocalOf<top.yukonga.miuix.kmp.blur.Backdrop?> { null }
