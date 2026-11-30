package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.SpectralReadingFamily

/**
 * Studio, rebuilt from the overhaul brief (30 Nov 2026, Instinct; UNVERIFIED
 * until a build installs): four rooms, each a photograph with its own
 * composition: Sprechen full-width and tall with a round start control,
 * Hören a low cinematic band with the audio visualization, Lesen and Schreiben two
 * staggered tall plates. Tools (review, exam, curriculum) are three ruled
 * lines at the foot. Signature and callbacks are unchanged. Photo credits
 * are shown on each plate and recorded in res/raw/credits.md §1a.
 */
@Composable
fun StudioScreen(
    dueReviews: Int,
    savedWords: Int,
    readingPassageTitle: String?,
    readingPassageWordCount: Int?,
    onStartSpeaking: () -> Unit,
    onStartListening: () -> Unit,
    onStartReading: () -> Unit,
    onStartWriting: () -> Unit,
    onReviewDue: () -> Unit,
    onOpenExam: () -> Unit,
    onOpenCurriculum: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    DsScreen(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "DIE VIER DISZIPLINEN", style = DsKickerStyle, color = palette.goldAccent)
            Text(
                text = "Sprache entsteht\nim echten Leben.",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = SpectralReadingFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = palette.textPrimary
            )
        }

        Text(
            "Wähle eine Disziplin. Jede führt dich in eine andere Art, Deutsch zu erleben.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        // Speaking is the studio's lead experience, not a generic menu tile.
        Plate(
            photo = R.drawable.photo_speak_munich,
            credit = "Foto: Bahnfrend · CC BY-SA 4.0",
            height = 390.dp,
            bleed = true,
            description = "Sprechen: Café in München. Szene beginnen",
            onClick = onStartSpeaking,
            testTag = "studio_start_speaking"
        ) {
            Column(
                modifier = Modifier.align(Alignment.BottomStart).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("01", style = DsKickerStyle, color = palette.goldAccent)
                Text(
                    "Sprechen",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = SpectralReadingFamily, fontWeight = FontWeight.Medium
                    ),
                    color = palette.imprintStageText
                )
                Text(
                    "Sprich, als wärst du dort.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.imprintStageSubtext
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(22.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Szene beginnen",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.imprintStageText
                )
                Box(
                    modifier = Modifier
                        .width(52.dp).height(52.dp)
                        .clip(CircleShape)
                        .background(palette.goldAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Text("→", style = MaterialTheme.typography.headlineSmall, color = palette.onPrimaryAccent)
                }
            }
        }

        // Listening uses a wide, lower composition as a contrast to speaking.
        Plate(
            photo = R.drawable.photo_listen_speicherstadt,
            credit = "Foto: Frank Schulenburg · CC BY-SA 4.0",
            height = 210.dp,
            bleed = false,
            description = "Hören: Speicherstadt Hamburg bei Nacht",
            onClick = onStartListening,
            testTag = "studio_start_listening"
        ) {
            Column(
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 20.dp).width(210.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("02", style = DsKickerStyle, color = palette.goldAccent)
                Text(
                    "Hören",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = SpectralReadingFamily, fontWeight = FontWeight.Medium
                    ),
                    color = palette.imprintStageText
                )
                Text("ORIGINALTON · TRANSKRIPT", style = DsKickerStyle, color = palette.goldAccent)
                Text(
                    "Hör hin. Versteh den Kontext.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.imprintStageSubtext
                )
            }
        }

        // Reading and writing are presented as contrasting editorial plates.
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Plate(
                photo = R.drawable.photo_read_dnb,
                credit = "Foto: Raimond Spekking · CC BY-SA 4.0",
                height = 320.dp,
                bleed = false,
                description = "Lesen: Lesesaal der Nationalbibliothek",
                onClick = onStartReading,
                testTag = "studio_start_reading",
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("03", style = DsKickerStyle, color = palette.goldAccent)
                    Text(
                        "Lesen",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = SpectralReadingFamily, fontWeight = FontWeight.Medium
                        ),
                        color = palette.imprintStageText
                    )
                    Text(
                        text = readingPassageTitle ?: "Der Text, der heute zählt",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.imprintStageSubtext,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (readingPassageWordCount != null) {
                        Text(
                            "$readingPassageWordCount Wörter",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.imprintStageSubtext
                        )
                    }
                }
            }
            Plate(
                photo = R.drawable.photo_write_hall,
                credit = "Foto: Roman Eisele · CC BY-SA 4.0",
                height = 300.dp,
                bleed = false,
                description = "Schreiben: Fachwerkfassade in Schwäbisch Hall",
                onClick = onStartWriting,
                testTag = "studio_start_writing",
                modifier = Modifier.weight(1f).padding(top = 44.dp)
            ) {
                Column(
                    modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("04", style = DsKickerStyle, color = palette.goldAccent)
                    Text(
                        "Schreiben",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = SpectralReadingFamily, fontWeight = FontWeight.Medium
                        ),
                        color = palette.imprintStageText
                    )
                    Text(
                        "Finde deinen eigenen Ausdruck.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.imprintStageSubtext
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Spacer(Modifier.height(8.dp))
        Text(text = "DEIN LERNWERKZEUG", style = DsKickerStyle, color = palette.goldAccent)
        Column {
            ToolRow(
                title = "Wiederholung",
                detail = if (dueReviews > 0) {
                    "$dueReviews Karten fällig · ${savedWords} gesammelt"
                } else {
                    "Nichts fällig · ${savedWords} Wörter gesammelt"
                },
                onClick = onReviewDue,
                testTag = "studio_tool_review"
            )
            ToolRow(
                title = "Prüfung",
                detail = "Goethe C1-Modelltest mit Bewertung",
                onClick = onOpenExam,
                testTag = "studio_tool_exam"
            )
            ToolRow(
                title = "Lehrwerk",
                detail = "Alle Module, Aufgaben und Kollokationen",
                onClick = onOpenCurriculum,
                testTag = "studio_tool_curriculum"
            )
        }
    }
}

/** One photographic room: image, dark scrim, credit, content slot. */
@Composable
private fun Plate(
    photo: Int,
    credit: String,
    height: Dp,
    bleed: Boolean,
    description: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    val palette = LocalVibePalette.current
    val shape = if (bleed) RoundedCornerShape(0.dp) else RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .then(if (bleed) Modifier.bleedWidth(18.dp) else Modifier.fillMaxWidth())
            .height(height)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
            .semantics { contentDescription = description }
    ) {
        Image(
            painter = painterResource(photo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to palette.imprintStageBg.copy(alpha = 0.20f),
                        0.5f to palette.imprintStageBg.copy(alpha = 0.50f),
                        1f to palette.imprintStageBg.copy(alpha = 0.94f)
                    )
                )
        )
        content()
        Text(
            text = credit,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = palette.imprintStageText.copy(alpha = 0.72f),
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
        )
    }
}

@Composable
private fun ToolRow(
    title: String,
    detail: String,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalVibePalette.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = DsSpace.md)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = palette.textPrimary
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Text(
                text = "→",
                style = MaterialTheme.typography.titleMedium,
                color = palette.primaryAccent
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.borderStroke.copy(alpha = 0.7f))
        )
    }
}

