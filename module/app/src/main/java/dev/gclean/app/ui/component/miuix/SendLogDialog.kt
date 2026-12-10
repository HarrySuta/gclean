package dev.gclean.app.ui.component.miuix

import androidx.compose.runtime.Composable
import dev.gclean.app.ui.component.dialog.LoadingDialogHandle

/** 日志上传对话框占位（未接入后端）。 */
@Composable
fun SendLogDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    loadingDialog: LoadingDialogHandle? = null,
) {
}
