package dev.gclean.app.ui.util

/** 应用图标占位。 */
data class BuiltinAppIcon(val id: String, val label: String = "")

object BuiltinAppIcons {
    const val DEFAULT_ID = "default"
    val ALL: List<BuiltinAppIcon> = emptyList()
}

/** 主题包导入占位。 */
data class ImportedTheme(val name: String = "")

/** 外观覆盖数据占位。 */
data class AppearanceOverlayData(val json: String = "")

/** 外观解析结果占位。 */
data class ResolvedAppearance(val json: String = "")
