package dev.gclean.app.ai.api

import androidx.compose.runtime.Composable

/** AI 助手桥占位（原版可选特性，未接入）。 */
object AiFeatureBridge {
    val isAvailable: Boolean = false

    @Composable
    fun HomeCard(onOpenChat: () -> Unit) {
    }
}
