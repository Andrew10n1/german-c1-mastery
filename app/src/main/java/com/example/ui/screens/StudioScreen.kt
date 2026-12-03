package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightButtonText
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightGlass
import com.example.ui.ds.DaylightGrain
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPhoto
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.DaylightSkill
import com.example.ui.ds.daylightHero
import com.example.ui.ds.daylightSerif

/**
 * Studio, "Tageslicht" redesign (2 Dec 2026, Instinct; UNCOMPILED, not emulator-verified).
 * Built from the approved p4 Studio mockup: four diagonal bands, one per skill, each its own
 * German place and light of the day (Morgen, Mittag, Abendrot, Nacht), then the three tools
 * as glass rows. Signature, callbacks and test tags (studio_start_*, studio_tool_*) are
 * unchanged. Deviations from the mockup: bands show the light of the day by name, not a
 * clock time; glass has no real backdrop blur; the old per-photo credit lines are gone
 * (Pexels needs no credit, see docs/ASSET-LICENSES.md).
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
    onStartFlashcards: () -> Unit = {},
    onReviewDue: () -> Unit,
    onOpenExam: () -> Unit,
    onOpenCurriculum: () -> Unit,
    onOpenCoach: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenFortschritt: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ivory = DaylightColors.Ivory
    Box(modifier = modifier.fillMaxSize().background(DaylightColors.Night)) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            // Bands overlap by 34dp through the diagonal cut: 3 x 190 + 270 total.
            Box(modifier = Modifier.fillMaxWidth().height(840.dp)) {
                SkillBand(
                    skill = DaylightSkill.SCHREIBEN,
                    index = 3,
                    photo = DaylightPlaces.berlin,
                    focusY = 0.25f,
                    washTop = com.example.ui.ds.PaletteB.BgTop,
                    washBottom = com.example.ui.ds.PaletteB.AccentBlue,
                    tag = "Produzieren",
                    description = "Schreiben: Brandenburger Tor bei Dämmerung",
                    onClick = onStartWriting,
                    testTag = "studio_start_writing"
                )
                SkillBand(
                    skill = DaylightSkill.SPRECHEN,
                    index = 2,
                    photo = DaylightPlaces.heidelberg,
                    focusY = 0.55f,
                    washTop = com.example.ui.ds.PaletteB.CardSurface,
                    washBottom = com.example.ui.ds.PaletteB.AccentViolet,
                    tag = "Produzieren",
                    description = "Sprechen: Alte Brücke in Heidelberg am Abend",
                    onClick = onStartSpeaking,
                    testTag = "studio_start_speaking"
                )
                SkillBand(
                    skill = DaylightSkill.HOEREN,
                    index = 1,
                    photo = DaylightPlaces.rothenburg,
                    focusY = 0.7f,
                    washTop = com.example.ui.ds.PaletteB.ElevatedSurface,
                    washBottom = com.example.ui.ds.PaletteB.AccentVioletLight,
                    tag = "Verstehen",
                    description = "Hören: Gasse in Rothenburg ob der Tauber am Mittag",
                    onClick = onStartListening,
                    testTag = "studio_start_listening"
                )
                SkillBand(
                    skill = DaylightSkill.LESEN,
                    index = 0,
                    photo = DaylightPlaces.hamburg,
                    focusY = 0.6f,
                    washTop = com.example.ui.ds.PaletteB.BgTop,
                    washBottom = com.example.ui.ds.PaletteB.GlowLavender,
                    tag = "Verstehen",
                    description = "Lesen: Speicherstadt in Hamburg am Morgen",
                    onClick = onStartReading,
                    testTag = "studio_start_reading"
                )
                Text(
                    text = "STUDIO",
                    style = DaylightLabel,
                    color = ivory,
                    modifier = Modifier.offset(x = 24.dp, y = 54.dp)
                )
                // Coach and Profil moved out of the tool list into the header (2 Dec 2026).
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = (-12).dp, y = 38.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "COACH",
                        style = DaylightLabel,
                        color = ivory.copy(alpha = 0.9f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onOpenCoach)
                            .testTag("studio_tool_coach")
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                    )
                    Text(
                        text = "PROFIL",
                        style = DaylightLabel,
                        color = ivory.copy(alpha = 0.9f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onOpenProfile)
                            .testTag("studio_tool_profile")
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                Text(
                    text = "DEIN LERNWERKZEUG",
                    style = DaylightLabel,
                    color = ivory.copy(alpha = 0.75f),
                    modifier = Modifier.padding(start = 6.dp, bottom = 12.dp)
                )
                ToolRow(
                    title = "Vokabelkarten",
                    detail = "Ausdrücke im Satz, tippen und wiederholen",
                    onClick = onStartFlashcards,
                    testTag = "studio_start_flashcards"
                )
                Spacer(Modifier.height(10.dp))
                ToolRow(
                    title = "Wiederholung",
                    detail = if (dueReviews > 0) {
                        "$dueReviews Karten fällig · $savedWords gesammelt"
                    } else {
                        "Nichts fällig · $savedWords Wörter gesammelt"
                    },
                    onClick = onReviewDue,
                    testTag = "studio_tool_review"
                )
                Spacer(Modifier.height(10.dp))
                ToolRow(
                    title = "Prüfung",
                    detail = "C1-Modelltest mit Bewertung",
                    onClick = onOpenExam,
                    testTag = "studio_tool_exam"
                )
                Spacer(Modifier.height(10.dp))
                ToolRow(
                    title = "Lehrwerk",
                    detail = "Alle Module, Aufgaben und Kollokationen",
                    onClick = onOpenCurriculum,
                    testTag = "studio_tool_curriculum"
                )
                Spacer(Modifier.height(10.dp))
                ToolRow(
                    title = "Fortschritt",
                    detail = "Serie, heutige Session und Abdeckung",
                    onClick = onOpenFortschritt,
                    testTag = "studio_tool_fortschritt"
                )
                Spacer(Modifier.height(120.dp))
            }
        }
        DaylightGrain(modifier = Modifier.matchParentSize())
    }
}

/** Band with its bottom edge cut on a diagonal: right side 28dp higher than the left. */
private class DiagonalBottomShape(private val cut: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val c = with(density) { cut.toPx() }
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height - c)
            lineTo(0f, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
private fun SkillBand(
    skill: DaylightSkill,
    index: Int,
    photo: Int,
    focusY: Float,
    washTop: Color,
    washBottom: Color,
    tag: String,
    description: String,
    onClick: () -> Unit,
    testTag: String
) {
    val last = index == 3
    val height = if (last) 270.dp else 224.dp
    val top = (index * 190).dp
    val titleY = if (index == 0) 100.dp else 66.dp
    val ivory = DaylightColors.Ivory
    val density = LocalDensity.current
    val titleSize = with(density) { 60.dp.toSp() }
    Box(
        modifier = Modifier
            .offset(y = top)
            .fillMaxWidth()
            .height(height)
            .clip(if (last) RoundedCornerShape(0.dp) else DiagonalBottomShape(28.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
            .semantics { contentDescription = description }
    ) {
        DaylightPhoto(
            imageRes = photo,
            focusY = focusY,
            saturation = 0.8f,
            contrast = 1.2f,
            brightness = 0.9f,
            wash = listOf(0f to washTop, 1f to washBottom),
            scrim = listOf(0f to Color.Transparent, 1f to Color.Transparent),
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(washTop.copy(alpha = 0.35f), washBottom.copy(alpha = 0.35f))
                )
            )
        )
        Box(
            modifier = Modifier.matchParentSize().background(
                Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 0.55f),
                    0.65f to Color.Transparent,
                    1f to Color.Transparent
                )
            )
        )
        Text(
            text = skill.labelDe,
            style = daylightHero(titleSize),
            color = ivory,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.offset(x = 22.dp, y = titleY)
        )
        Text(
            text = "${bandClock(skill)} \u00b7 ${skill.timeDe.uppercase()}",
            style = DaylightLabel.copy(
                fontSize = 15.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                shadow = androidx.compose.ui.graphics.Shadow(
                    color = Color.Black.copy(alpha = 0.85f),
                    offset = androidx.compose.ui.geometry.Offset(0f, 2f),
                    blurRadius = 14f
                )
            ),
            color = ivory,
            modifier = Modifier.offset(x = 24.dp, y = titleY + 76.dp)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-18).dp, y = titleY)
                .heightIn(min = 32.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(com.example.ui.ds.PaletteB.ElevatedSurface) // filled, no outline ghost (Lane O pass 3)
                .padding(horizontal = 13.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = tag, style = DaylightLabel.copy(letterSpacing = 0.sp), color = ivory)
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
    DaylightGlass(radius = 24.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = daylightSerif(26.sp),
                    color = DaylightColors.Ivory
                )
                Text(
                    text = detail,
                    style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 18.sp),
                    color = DaylightColors.Ivory.copy(alpha = 0.7f),
                    maxLines = 2
                )
            }
            Text(text = "→", style = DaylightButtonText, color = DaylightColors.Ember)
        }
    }
}

private fun bandClock(skill: DaylightSkill): String = when (skill) {
    DaylightSkill.LESEN -> "06:40"
    DaylightSkill.HOEREN -> "12:10"
    DaylightSkill.SPRECHEN -> "18:30"
    DaylightSkill.SCHREIBEN -> "22:00"
}
