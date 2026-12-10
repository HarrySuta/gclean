package dev.gclean.app.ui.component.markdown

import androidx.compose.runtime.Composable

/** Markdown 渲染占位（未接入）。 */
@Composable
fun MarkdownContent(
    content: String,
    isMarkdown: Boolean = true,
    restrictedBaseUrl: String? = null,
) {
    top.yukonga.miuix.kmp.basic.Text(text = content)
}
