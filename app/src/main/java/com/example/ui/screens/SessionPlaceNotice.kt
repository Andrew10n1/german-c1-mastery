package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.SessionPlaceWriteState
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.SonareColor

internal data class SessionPlaceNotice(val state: SessionPlaceWriteState = SessionPlaceWriteState.Settled, val retry: () -> Unit = {})
internal val LocalSessionPlaceNotice = staticCompositionLocalOf { SessionPlaceNotice() }

internal fun sessionExitPlaceMessage(state: SessionPlaceWriteState): String = when (state) {
    SessionPlaceWriteState.Saving -> "Dein Stand wird noch gespeichert. Er ist noch nicht bestätigt."
    SessionPlaceWriteState.Failed -> "Dein Stand wurde nicht gespeichert. Beim nächsten Öffnen kann der letzte Schritt fehlen."
    SessionPlaceWriteState.Settled -> "Auf Heute kannst du die Sitzung fortsetzen."
}

@Composable
internal fun SessionPlaceSaveWarning(notice: SessionPlaceNotice) {
    if (notice.state != SessionPlaceWriteState.Failed) return
    Column(Modifier.fillMaxWidth().testTag("session_save_failed"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Stand noch nicht gespeichert.", style = InsightBodyStyle,
            color = SonareColor.TextPrimary, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        AppButton("Erneut speichern", notice.retry, style = AppButtonStyle.Secondary, tag = "session_save_retry", fullWidth = false)
    }
}
