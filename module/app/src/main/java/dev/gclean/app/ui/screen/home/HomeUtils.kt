package dev.gclean.app.ui.screen.home

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.core.content.pm.PackageInfoCompat
import dev.gclean.app.Natives

import dev.gclean.app.ui.util.ZygiskImplementationInfo
import dev.gclean.app.ui.util.getFeatureStatus
import dev.gclean.app.ui.util.getFeatureVersion
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray

data class ManagerVersion(
    val versionName: String,
    val versionCode: Long
)

data class SystemInfo(
    val kernelVersion: String,
    val managerVersion: String,
    val deviceModel: String,
    val kernelFullVersion: String?,
    val fingerprint: String,
    val selinuxStatus: String,
    val seccompStatus: Int,
    val zygiskImplementation: String? = null,
)

fun formatZygiskImplementation(
    info: ZygiskImplementationInfo,
    notInstalledText: String,
    disabledText: String,
    rebootRequiredText: String,
): String {
    val label = listOf(info.name, info.version)
        .filter { it.isNotBlank() }
        .joinToString(" ")
    return when {
        info.state == "running" -> label.ifBlank { notInstalledText }
        label.isBlank() -> notInstalledText
        info.state == "reboot" -> "$label ($rebootRequiredText)"
        info.state == "disabled" -> "$label ($disabledText)"
        else -> notInstalledText
    }
}

fun getHomeModuleCount(modulesJson: String): Int =
    runCatching { Json.parseToJsonElement(modulesJson).jsonArray.size }.getOrDefault(0)


fun getManagerVersion(context: Context): ManagerVersion {
    val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)!!
    val versionCode = PackageInfoCompat.getLongVersionCode(packageInfo)
    return ManagerVersion(
        versionName = packageInfo.versionName!!,
        versionCode = versionCode
    )
}

enum class FeatureStatus {
    Idle, Supported, Unsupported, Error
}

data class FeatureInfoState(
    val status: FeatureStatus = FeatureStatus.Idle,
    val detail: String = "",
)

@Composable
fun rememberFeatureInfo(
    manualHookLabel: String,
    inlineHookLabel: String,
): FeatureInfoState {
    return remember(manualHookLabel, inlineHookLabel) {
        runCatching {
            val supported = getFeatureStatus().equals("true", ignoreCase = true)
            if (supported) {
                val version = getFeatureVersion().trim()
                val hookLabel = when (val type = Natives.getHookType()) {
                    "Manual" -> manualHookLabel
                    "Inline" -> inlineHookLabel
                    else -> type
                }.takeIf { it.isNotBlank() }?.let { "($it)" }.orEmpty()
                FeatureInfoState(
                    status = FeatureStatus.Supported,
                    detail = listOf(version, hookLabel)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                )
            } else {
                FeatureInfoState(
                    status = FeatureStatus.Unsupported,
                    detail = ""
                )
            }
        }.getOrElse {
            FeatureInfoState(status = FeatureStatus.Error)
        }
    }
}

@Composable
fun rememberHookTypeLabel(
    manualHookText: String,
    inlineHookText: String,
    tracepointHookText: String,
    unknownHookText: String,
): String? {
    return remember(manualHookText, inlineHookText, tracepointHookText, unknownHookText) {
        if (!Natives.isManager()) return@remember null
        val rawType = runCatching { Natives.getHookType() }.getOrNull() ?: return@remember null
        when (rawType) {
            "Manual" -> manualHookText
            "Tracepoint" -> tracepointHookText
            else -> rawType.ifBlank { unknownHookText }
        }
    }
}
