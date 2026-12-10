package dev.gclean.app.ui.component.rebootlistpopup

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable

class RebootChoice(@StringRes val labelRes: Int, val reason: Int)

class RebootAction {
    operator fun invoke(reason: Int) {}
}

class RebootChoices : Iterable<RebootChoice> {
    override fun iterator(): Iterator<RebootChoice> = emptyList<RebootChoice>().iterator()
}

@Composable
fun rememberRebootAction(): RebootAction = RebootAction()

@Composable
fun rememberRebootChoices(): RebootChoices = RebootChoices()

@Composable
fun RebootListPopupMiuix() {
}
