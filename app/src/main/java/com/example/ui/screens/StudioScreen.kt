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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
 * Hören a low cinematic band with the waveform, Lesen and Schreiben two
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
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "STUDIO", style = DsKickerStyle, color = palette.goldAccent)
            Text(
                text = "Vier Räume.\nEin Ziel.",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = SpectralReadingFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = palette.textPrimary
            )
        }

        // 01 Sprechen: tall, full bleed, round start control.
        Plate(
            photo = R.drawable.photo_speak_munich,
            credit = "Foto: Bahnfrend · CC BY-SA 4.0",
            height = 420.dp,
            bleed = true,
            description = "Sprechen: Café in München",
            onClick = onStartSpeaking,
            testTag = "studio_start_speaking"
        ) {
            Column(
                modifier = Modifier.align(Alignment.BottomStart).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("01", style = DsKickerStyle, color = palette.goldAccent)
                Text(
                    "Sprechen",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = SpectralReadingFamily, fontWeight = FontWeight.Medium
                    ),
                    color = Color(0xFFF7F1E6)
                )
                Text(
                    "Am Tisch, im Café. Ein echtes Gespräch.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD8CCB6)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(22.dp)
                    .width(64.dp).height(64.dp)
                    .clip(CircleShape)
                    .background(palette.goldAccent),
                contentAlignment = Alignment.Center
            ) {
                Text("●", style = MaterialTheme.typography.titleLarge, color = Color(0xFF121010))
            }
        }

        // 02 Hören: low cinematic band, waveform over the water.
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
                    color = Color(0xFFF7F1E6)
                )
                Waveform(color = palette.goldAccent)
                Text(
                    "Erst die Stimme, dann der Text.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD8CCB6)
                )
            }
        }

        // 03 Lesen and 04 Schreiben: two staggered tall plates.
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Plate(
                photo = R.drawable.photo_read_dnb,
                credit = "Foto: Raimond Spekking · CC BY-SA 4.0",
                height = 330.dp,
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
                        color = Color(0xFFF7F1E6)
                    )
                    Text(
                        text = readingPassageTitle ?: "Der Text, der heute zählt",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD8CCB6),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (readingPassageWordCount != null) {
                        Text(
                            "$readingPassageWordCount Wörter",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB5A893)
                        )
                    }
                }
            }
            Plate(
                photo = R.drawable.photo_write_hall,
                credit = "Foto: Roman Eisele · CC BY-SA 4.0",
                height = 330.dp,
                bleed = false,
                description = "Schreiben: Fachwerkfassade in Schwäbisch Hall",
                onClick = onStartWriting,
                testTag = "studio_start_writing",
                modifier = Modifier.weight(1f).padding(top = 36.dp)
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
                        color = Color(0xFFF7F1E6)
                    )
                    Text(
                        "Ein Entwurf. Eine Korrektur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD8CCB6)
                    )
                }
            }
        }

        // Utility routes remain available, but are reduced to a compact studio index.
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.cardSurface)
                    .clickable(role = Role.Button, onClick = onReviewDue)
                    .testTag("studio_tool_review")
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("WIEDERHOLEN", style = DsKickerStyle, color = palette.goldAccent)
                Text(
                    if (dueReviews > 0) "$dueReviews fällig" else "$savedWords gesammelt",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
            }
            Column(
                modifier = Modifier.weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.cardSurface)
                    .clickable(role = Role.Button, onClick = onOpenExam)
                    .testTag("studio_tool_exam")
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("PRÜFUNG", style = DsKickerStyle, color = palette.goldAccent)
                Text("Goethe C1", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
        }
        Text(
            text = "Alle Module und Aufgaben öffnen →",
            style = MaterialTheme.typography.labelLarge,
            color = palette.textSecondary,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onOpenCurriculum)
                .testTag("studio_tool_curriculum")
                .padding(vertical = 14.dp)
        )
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
    val shape = if (bleed) RoundedCornerShape(0.dp) else RoundedCornerShape(20.dp)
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
                        0f to Color(0x33121010),
                        0.5f to Color(0x66121010),
                        1f to Color(0xEB121010)
                    )
                )
        )
        content()
        Text(
            text = credit,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = Color(0xB3F7F1E6),
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
        )
    }
}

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

