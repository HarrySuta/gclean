package dev.gclean.app.ui.component

import androidx.compose.runtime.Composable

/** 内核可用性门控占位（我们恒定可用）。 */
@Composable
fun StubIsValid(content: @Composable () -> Unit) {
    content()
}
