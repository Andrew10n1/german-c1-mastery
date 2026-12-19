package com.example.ui.screens

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DialogText
import com.example.ui.ds.DsSpace
import com.example.ui.ds.ImmersiveDialog
import com.example.ui.ds.SkillAccent
import com.example.ui.photos.LocalPrivateStagePhotoStore
import com.example.ui.photos.LocalPrivateStagePhotos
import com.example.ui.photos.PrivatePhotoWrite
import com.example.ui.photos.PrivateStagePhotoSlot
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.launch

@Composable
internal fun ProfilePrivateStagePhotos() {
    val store = LocalPrivateStagePhotoStore.current ?: return
    val photos = LocalPrivateStagePhotos.current
    val scope = rememberCoroutineScope()
    var pendingName by rememberSaveable { mutableStateOf<String?>(null) }
    var active by remember { mutableStateOf<PrivateStagePhotoSlot?>(null) }
    var confirmRemove by rememberSaveable { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val slot = PrivateStagePhotoSlot.entries.firstOrNull { it.name == pendingName }
        pendingName = null
        if (uri != null && slot != null) {
            active = slot
            scope.launch {
                message = try {
                    when (store.import(slot, uri)) {
                        PrivatePhotoWrite.SAVED -> "${slot.labelDe} gespeichert."
                        PrivatePhotoWrite.INVALID_IMAGE -> "Bild nicht geeignet. Wähle ein kleineres JPEG, PNG oder WebP."
                        PrivatePhotoWrite.UNAVAILABLE -> "Bild konnte nicht geöffnet werden. Wähle es erneut aus."
                        PrivatePhotoWrite.COULD_NOT_WRITE -> "Bild konnte nicht gespeichert werden."
                    }
                } finally { active = null }
            }
        }
    }
    PrivateStagePhotoSettings(
        populated = photos.keys,
        working = active,
        awaitingPicker = pendingName != null,
        message = message,
        onPick = { slot ->
            if (active == null && pendingName == null) {
                message = null
                pendingName = slot.name
                try { picker.launch("image/*") } catch (_: ActivityNotFoundException) {
                    pendingName = null
                    message = "Android konnte keine Bildauswahl öffnen."
                }
            }
        },
        onRemove = { confirmRemove = it.name },
    )
    PrivateStagePhotoSlot.entries.firstOrNull { it.name == confirmRemove }?.let { slot ->
        ImmersiveDialog(title = "Eigenes Foto entfernen?", onDismiss = { confirmRemove = null }, tag = "private_stage_remove",
            confirmText = "Entfernen", dismissText = "Behalten", scrollBody = true, onConfirm = {
                confirmRemove = null
                active = slot
                scope.launch {
                    message = try {
                        if (store.remove(slot)) "${slot.labelDe}: Sonare-Bild wieder aktiv."
                        else "Bild konnte nicht entfernt werden."
                    } finally { active = null }
                }
            }) {
            DialogText("Sonare entfernt nur seine Kopie. Dein Original bleibt erhalten.")
        }
    }
}

@Composable
internal fun PrivateStagePhotoSettings(
    populated: Set<PrivateStagePhotoSlot>,
    working: PrivateStagePhotoSlot?,
    awaitingPicker: Boolean,
    message: String?,
    onPick: (PrivateStagePhotoSlot) -> Unit,
    onRemove: (PrivateStagePhotoSlot) -> Unit,
) {
    val palette = LocalVibePalette.current
    SettingsGroup(title = "Eigene Bühnenfotos", accent = SkillAccent.Lesen, modifier = Modifier.testTag("private_stage_photos"), subtitle = null) {
        Text("Nur auf diesem Gerät. Sonare lädt die Kopien nicht hoch und nimmt sie nicht in Sicherungen auf.",
            style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        Text("Bitte nur eigene Bilder ohne Personen auswählen.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        if (message != null) Text(message, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.testTag("private_stage_status").semantics { liveRegion = LiveRegionMode.Polite })
        PrivateStagePhotoSlot.entries.forEach { slot ->
            val usingPrivate = slot in populated
            val enabled = working == null && !awaitingPicker
            Column(Modifier.fillMaxWidth().testTag("private_slot_${slot.fileKey}"), verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                Text(slot.labelDe, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Text(when {
                    working == slot -> "Wird bearbeitet …"
                    usingPrivate -> "Eigenes Foto gespeichert"
                    else -> "Sonare-Bild aktiv"
                }, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                AppButton(text = if (usingPrivate) "Foto ersetzen" else "Foto wählen", onClick = { onPick(slot) },
                    style = AppButtonStyle.Secondary, enabled = enabled, tag = "private_pick_${slot.fileKey}")
                if (usingPrivate) AppButton(text = "Foto entfernen", onClick = { onRemove(slot) },
                    style = AppButtonStyle.Tertiary, enabled = enabled, tag = "private_remove_${slot.fileKey}")
            }
        }
    }
}
