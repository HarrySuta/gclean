package dev.gclean.app.ui.util

/** Zygisk 实现信息占位。 */
data class ZygiskImplementationInfo(
    val name: String = "",
    val version: String = "",
    val state: String = "",
)

fun getFeatureStatus(): String = ""

fun getFeatureVersion(): String = ""
