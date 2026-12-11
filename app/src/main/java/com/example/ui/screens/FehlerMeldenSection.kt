package com.example.ui.screens

import com.example.ui.ds.screenHeading
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.ai.GeminiApiKeyStore
import com.example.data.local.AppDatabase
import com.example.diagnostics.CrashCapture
import com.example.diagnostics.ErrorLog
import com.example.diagnostics.ErrorReport
import com.example.diagnostics.FunnelLog
import java.io.File
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.material3.MaterialTheme
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareRadius
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Collects the allowlisted report (see [ErrorReport]). Reads files only; nothing leaves the device here. */
internal suspend fun collectFehlerbericht(context: Context): String = withContext(Dispatchers.IO) {
    val crashes = runCatching {
        CrashCapture.reports(context).take(ErrorReport.MAX_CRASHES).map { it.readText() }
    }.getOrDefault(emptyList())
    val funnel = runCatching {
        FunnelLog.read(File(context.filesDir, "diagnostics")).mapNotNull { o ->
            val e = o.optString("e")
            if (e.isBlank()) null else o.optLong("t") to e
        }
    }.getOrDefault(emptyList())
    val schema = runCatching {
        AppDatabase.getInstance(context).openHelper.readableDatabase.version.toString()
    }.getOrDefault("unbekannt")
    val version = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull() ?: "unbekannt"
    val secrets = listOfNotNull(runCatching { GeminiApiKeyStore.getApiKey() }.getOrNull())
    ErrorReport.build(
        ErrorReport.Input(
            appVersion = version,
            androidVersion = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            schemaVersion = schema,
            crashReports = crashes,
            errorLines = ErrorLog.lines(),
            funnel = funnel,
            secrets = secrets
        )
    )
}

/** Writes the report to cache and opens the system share sheet through the FileProvider. */
internal fun shareFehlerbericht(context: Context, text: String) {
    val dir = File(context.cacheDir, "fehlerbericht").apply { mkdirs() }
    dir.listFiles()?.forEach { it.delete() }
    val file = File(dir, "sonare-fehlerbericht.txt")
    file.writeText(text)
    val uri = FileProvider.getUriForFile(context, context.packageName + ".fehlerbericht", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Sonare Fehlerbericht")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Fehlerbericht teilen").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/**
 * "Fehler melden" entry for Profil > Diagnose: one row; tapping it opens a preview of exactly the
 * text that will be shared or saved. Local only; no network.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FehlerMeldenEntry() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val text = report
        if (uri != null && text != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null
                    }.getOrDefault(false)
                }
                message = if (ok) "Bericht gespeichert." else "Speichern nicht möglich. Bitte noch einmal versuchen."
            }
        }
    }

    com.example.ui.ds.ImmersiveMenuRow(
        label = "Fehler melden",
        tag = "settings_row_fehler_melden",
        detail = "Vorschau, teilen oder speichern",
        onClick = {
            report = null
            message = null
            open = true
        }
    )

    if (open) {
        LaunchedEffect(Unit) { report = collectFehlerbericht(context) }
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(modifier = Modifier.fillMaxSize().testTag("fehler_melden_preview"), color = SonareColor.Canvas) {
                Column(Modifier.padding(SonareSpace.screenMargin), verticalArrangement = Arrangement.spacedBy(SonareSpace.md)) {
                    Text("Fehler melden", style = daylightSerif(30.sp), color = SonareColor.TextPrimary, modifier = Modifier.screenHeading())
                    Text(
                        "Das wird gesendet, genau so. Nur auf diesem Gerät erstellt; du entscheidest, ob und wohin du es teilst. " +
                            "API-Key, Antworten, Texte und Aufnahmen sind nie enthalten.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SonareColor.TextSecondary
                    )
                    Column(
                        Modifier.weight(1f).fillMaxWidth()
                            .clip(SonareRadius.CardShape)
                            .background(SonareColor.Surface1)
                            .verticalScroll(rememberScrollState())
                            .padding(SonareSpace.md)
                    ) {
                        Text(
                            report ?: "Bericht wird erstellt ...",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = SonareColor.TextPrimary,
                            modifier = Modifier.testTag("fehler_melden_text")
                        )
                    }
                    message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = SonareColor.TextSecondary) }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(SonareSpace.sm), verticalArrangement = Arrangement.spacedBy(SonareSpace.sm)) {
                        AppButton(
                            text = "Teilen",
                            enabled = report != null,
                            style = AppButtonStyle.Primary,
                            fullWidth = false,
                            tag = "fehler_melden_teilen",
                            onClick = {
                                val text = report ?: return@AppButton
                                message = runCatching { shareFehlerbericht(context, text); null }
                                    .getOrElse { "Teilen nicht möglich." }
                            }
                        )
                        AppButton(
                            text = "Bericht speichern",
                            enabled = report != null,
                            style = AppButtonStyle.Secondary,
                            fullWidth = false,
                            tag = "fehler_melden_speichern",
                            onClick = { saveLauncher.launch("sonare-fehlerbericht.txt") }
                        )
                        AppButton(
                            text = "Schließen",
                            style = AppButtonStyle.Tertiary,
                            fullWidth = false,
                            tag = "fehler_melden_schliessen",
                            onClick = { open = false }
                        )
                    }
                }
            }
        }
    }
}
