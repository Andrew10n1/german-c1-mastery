package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette

/**
 * Studio (30 Nov 2026 overhaul): the practice hub as four rooms, not a
 * catalogue. Speaking is the lit stage (photography, one primary action);
 * listening, reading and writing follow with their own compositions so no
 * two entries read as the same card. Grammar, exam, review and curriculum
 * live in a quiet tools rail instead of competing with the four skills.
 *
 * Every destination is wired to the existing routes; nothing here fakes a
 * learning activity.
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
        StudioMasthead(palette)

        SpeakingStage(onStartSpeaking)
        ListeningBand(onStartListening)
        ReadingChapter(
            passageTitle = readingPassageTitle,
            wordCount = readingPassageWordCount,
            onOpen = onStartReading
        )
        WritingSheet(onStartWriting)

        Text(
            text = "WERKZEUGE",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.8.sp,
            color = palette.primaryAccent
        )
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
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

@Composable
private fun StudioMasthead(palette: com.example.ui.theme.VibePalette) {
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        Text(
            text = "STUDIO",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 2.sp,
            color = palette.primaryAccent
        )
        Text(
            text = "Üben, bis es sitzt.",
            style = MaterialTheme.typography.displaySmall,
            color = palette.textPrimary
        )
        Text(
            text = "Vier Räume. Jeder mit einer Aufgabe, die heute zählt — kein Katalog.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
    }
}

@Composable
private fun SpeakingStage(onStart: () -> Unit) {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(232.dp)
                .clip(MaterialTheme.shapes.extraLarge)
                .semantics { contentDescription = "Sprechen: Szene am Schalter, 8 Minuten" }
        ) {
            Image(
                painter = painterResource(R.drawable.img_visual_kasse_alltag),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0x331B1815),
                            0.45f to Color(0x8C1B1815),
                            1f to Color(0xF21B1815)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(DsSpace.xl),
                verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
            ) {
                Text(
                    text = "01 · SPRECHEN",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.8.sp,
                    color = palette.goldAccent
                )
                Text(
                    text = "Am Schalter",
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = "Bäckerei, 8 Minuten, ein echtes Gespräch.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        }
        DsGlowButton(
            text = "Szene beginnen",
            onClick = onStart,
            testTag = "studio_start_speaking"
        )
    }
}

@Composable
private fun ListeningBand(onOpen: () -> Unit) {
    val palette = LocalVibePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(palette.elevatedSurface)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(DsSpace.xl),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        Text(
            text = "02 · HÖREN",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.8.sp,
            color = palette.primaryAccent
        )
        Text(
            text = "Erst die Stimme, dann der Text.",
            style = MaterialTheme.typography.headlineLarge,
            color = palette.textPrimary
        )
        Waveform(color = palette.secondaryAccent)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Nachrichten und Gespräche, Transkript Satz für Satz.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(DsSpace.md))
            Text(
                text = "Hören →",
                style = MaterialTheme.typography.labelLarge,
                color = palette.primaryAccent
            )
        }
    }
}

/** Static, deterministic waveform: a quiet signal mark, not an animation. */
@Composable
private fun Waveform(color: Color) {
    val pattern = listOf(
        0.28f, 0.55f, 0.82f, 0.44f, 0.66f, 0.96f, 0.38f, 0.74f, 0.52f, 0.88f,
        0.34f, 0.62f, 0.9f, 0.46f, 0.7f, 0.56f, 0.84f, 0.4f, 0.6f, 0.94f,
        0.32f, 0.72f, 0.5f, 0.86f, 0.42f, 0.64f, 0.92f, 0.36f, 0.58f, 0.78f
    )
    Canvas(modifier = Modifier.fillMaxWidth().height(38.dp)) {
        val step = size.width / pattern.size
        val stroke = (step * 0.42f).coerceAtLeast(2f)
        pattern.forEachIndexed { index, value ->
            val barHeight = value * size.height
            val x = index * step + step / 2f
            drawLine(
                color = color.copy(alpha = 0.35f + value * 0.45f),
                start = Offset(x, (size.height - barHeight) / 2f),
                end = Offset(x, (size.height + barHeight) / 2f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun ReadingChapter(
    passageTitle: String?,
    wordCount: Int?,
    onOpen: () -> Unit
) {
    val palette = LocalVibePalette.current
    val title = passageTitle ?: "Der Text, der heute zählt"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(vertical = DsSpace.xs),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        Text(
            text = "03 · LESEN",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.8.sp,
            color = palette.primaryAccent
        )
        Text(
            text = "„$title“",
            style = MaterialTheme.typography.headlineLarge,
            color = palette.textPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (wordCount != null) {
                    "$wordCount Wörter · Randglossar · eine Prüfungsfrage"
                } else {
                    "Originaltext mit Randglossar"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Lesen →",
                style = MaterialTheme.typography.labelLarge,
                color = palette.primaryAccent
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.borderStroke)
        )
    }
}

@Composable
private fun WritingSheet(onOpen: () -> Unit) {
    val palette = LocalVibePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(palette.cardSurface)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(DsSpace.xl),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        Text(
            text = "04 · SCHREIBEN",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.8.sp,
            color = palette.primaryAccent
        )
        Text(
            text = "Ein Entwurf. Eine Korrektur.",
            style = MaterialTheme.typography.headlineLarge,
            color = palette.textPrimary
        )
        // Ruled paper: three hairlines, then the prompt line.
        repeat(3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.borderStroke.copy(alpha = 0.55f))
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Schreibauftrag mit Rückmeldung",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Schreiben →",
                style = MaterialTheme.typography.labelLarge,
                color = palette.primaryAccent
            )
        }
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
