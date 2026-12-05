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
import androidx.compose.foundation.layout.size
import com.example.ui.ds.pressScale
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TrendingUp
import com.example.ui.components.ToolTile
import com.example.ui.components.ToolTileGrid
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
    onOpenAussprache: () -> Unit = {},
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
                    photo = DaylightPlaces.stuttgartSchillerplatz,
                    focusY = 0.5f,
                    washTop = com.example.ui.ds.PaletteB.BgTop,
                    washBottom = com.example.ui.ds.PaletteB.AccentBlue,
                    tag = "Produzieren",
                    description = "Schreiben: Stiftskirche am Schillerplatz in Stuttgart",
                    onClick = onStartWriting,
                    testTag = "studio_start_writing"
                )
                SkillBand(
                    skill = DaylightSkill.SPRECHEN,
                    index = 2,
                    photo = com.example.R.drawable.photo_speak_munich,
                    focusY = 0.55f,
                    washTop = com.example.ui.ds.PaletteB.CardSurface,
                    washBottom = com.example.ui.ds.PaletteB.AccentViolet,
                    tag = "Produzieren",
                    description = "Sprechen: Maximilianstraße in München",
                    onClick = onStartSpeaking,
                    testTag = "studio_start_speaking"
                )
                SkillBand(
                    skill = DaylightSkill.HOEREN,
                    index = 1,
                    photo = DaylightPlaces.esslingenNeckar,
                    focusY = 0.5f,
                    washTop = com.example.ui.ds.PaletteB.ElevatedSurface,
                    washBottom = com.example.ui.ds.PaletteB.AccentVioletLight,
                    tag = "Verstehen",
                    description = "Hören: Blick über Esslingen am Neckar",
                    onClick = onStartListening,
                    testTag = "studio_start_listening"
                )
                SkillBand(
                    skill = DaylightSkill.LESEN,
                    index = 0,
                    photo = com.example.R.drawable.photo_heute_stuttgart,
                    focusY = 0.6f,
                    washTop = com.example.ui.ds.PaletteB.BgTop,
                    washBottom = com.example.ui.ds.PaletteB.GlowLavender,
                    tag = "Verstehen",
                    description = "Lesen: Stuttgart am Morgen",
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
                StudioOrbitScene(modifier = Modifier.fillMaxWidth().height(150.dp), backdrop = false)
                Text(
                    text = "DEIN LERNWERKZEUG",
                    style = DaylightLabel,
                    color = ivory.copy(alpha = 0.75f),
                    modifier = Modifier.padding(start = 6.dp, bottom = 12.dp)
                )
                val reviewDetail = if (dueReviews > 0) {
                    "$dueReviews Karten fällig · $savedWords gesammelt"
                } else {
                    "Nichts fällig · $savedWords Wörter gesammelt"
                }
                ToolTileGrid(
                    tiles = listOf(
                        ToolTile("studio_start_flashcards", "Vokabelkarten", Icons.Rounded.Style, "Tippen und wiederholen"),
                        ToolTile("studio_tool_review", "Wiederholung", Icons.Rounded.Repeat, reviewDetail),
                        ToolTile("studio_tool_exam", "Prüfung", Icons.Rounded.Quiz, "C1-Modelltest"),
                        ToolTile("studio_tool_curriculum", "Lehrwerk", Icons.Rounded.MenuBook, "Module und Aufgaben"),
                        ToolTile("studio_tool_fortschritt", "Fortschritt", Icons.Rounded.TrendingUp, "Serie und Abdeckung"),
                        ToolTile("studio_tool_aussprache", "Aussprache", Icons.Rounded.RecordVoiceOver, "Nachsprechen und vergleichen"),
                    ),
                    onClick = { tile ->
                        when (tile.tag) {
                            "studio_start_flashcards" -> onStartFlashcards()
                            "studio_tool_review" -> onReviewDue()
                            "studio_tool_exam" -> onOpenExam()
                            "studio_tool_curriculum" -> onOpenCurriculum()
                            "studio_tool_aussprache" -> onOpenAussprache()
                            else -> onOpenFortschritt()
                        }
                    },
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
            .pressScale(onClick)
            .testTag(testTag)
            .semantics { contentDescription = description }
    ) {
        // City photo per skill (Andrew, 3 Dec 2026), graded to palette B with a navy scrim so the
        // serif title stays legible. Same DaylightPhoto treatment as Bibliothek and Profil.
        com.example.ui.ds.DaylightPhoto(
            imageRes = photo,
            focusY = focusY,
            wash = listOf(0f to washTop, 1f to washBottom),
            scrim = listOf(
                0f to com.example.ui.ds.PaletteB.BgBase.copy(alpha = 0.45f),
                0.6f to com.example.ui.ds.PaletteB.BgMid.copy(alpha = 0.55f),
                1f to com.example.ui.ds.PaletteB.BgBase.copy(alpha = 0.85f)
            ),
            modifier = Modifier.matchParentSize()
        )
        // Worker 3 (4 Dec 2026, UNCOMPILED): each band gets its skill light from the right and its
        // vector glyph (headphones, page, bubble, pen) bottom right, so the skills read apart at a glance.
        val bandAccent = when (skill) {
            DaylightSkill.LESEN -> com.example.ui.ds.SkillAccent.Lesen
            DaylightSkill.HOEREN -> com.example.ui.ds.SkillAccent.Hoeren
            DaylightSkill.SPRECHEN -> com.example.ui.ds.SkillAccent.Sprechen
            DaylightSkill.SCHREIBEN -> com.example.ui.ds.SkillAccent.Schreiben
        }
        Box(
            Modifier.matchParentSize().background(
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    0.35f to Color.Transparent,
                    1f to bandAccent.bright.copy(alpha = 0.38f)
                )
            )
        )
        com.example.ui.ds.SkillScene(
            kind = when (skill) {
                DaylightSkill.LESEN -> com.example.ui.ds.SceneKind.Lesen
                DaylightSkill.HOEREN -> com.example.ui.ds.SceneKind.Hoeren
                DaylightSkill.SPRECHEN -> com.example.ui.ds.SceneKind.Sprechen
                DaylightSkill.SCHREIBEN -> com.example.ui.ds.SceneKind.Schreiben
            },
            accent = bandAccent,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = if (last) 14.dp else 38.dp).size(112.dp)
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

private fun bandClock(skill: DaylightSkill): String = when (skill) {
    DaylightSkill.LESEN -> "06:40"
    DaylightSkill.HOEREN -> "12:10"
    DaylightSkill.SPRECHEN -> "18:30"
    DaylightSkill.SCHREIBEN -> "22:00"
}
