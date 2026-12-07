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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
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
    /** Kept for existing callers; the Vokabelkarten tile now fires [onReviewDue] (same route). */
    onStartFlashcards: () -> Unit = {},
    onReviewDue: () -> Unit,
    onOpenExam: () -> Unit,
    onOpenCurriculum: () -> Unit,
    onOpenCoach: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenFortschritt: () -> Unit = {},
    onOpenAussprache: () -> Unit = {},
    onOpenHoerbuch: () -> Unit = {},
    onOpenNachsprechen: () -> Unit = {},
    onOpenLesetexte: () -> Unit = {},
    onOpenSchreiben: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ivory = DaylightColors.Ivory
    Box(modifier = modifier.fillMaxSize().background(DaylightColors.Night)) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            // 6 Dec 2026 (worker 3, rc-2 critique): the header row gets its own space above the
            // first band - STUDIO left, Coach/Profil right on the flat night background. No more
            // pills floating over the band photo, no dark scrim boxes clipping near the label,
            // no overlap with the top band's chip.
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 16.dp, top = 54.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STUDIO",
                    style = DaylightLabel,
                    color = ivory,
                    modifier = Modifier.weight(1f)
                )
                com.example.ui.ds.AppButton(
                    text = "Coach",
                    onClick = onOpenCoach,
                    style = com.example.ui.ds.AppButtonStyle.Secondary,
                    fullWidth = false,
                    tag = "studio_tool_coach"
                )
                Spacer(Modifier.width(8.dp))
                com.example.ui.ds.AppButton(
                    text = "Profil",
                    onClick = onOpenProfile,
                    style = com.example.ui.ds.AppButtonStyle.Secondary,
                    fullWidth = false,
                    tag = "studio_tool_profile"
                )
            }
            // Bands overlap by 34dp through the diagonal cut: 3 x 190 + 270 total.
            Box(modifier = Modifier.fillMaxWidth().height(840.dp)) {
                SkillBand(
                    skill = DaylightSkill.SCHREIBEN,
                    index = 3,
                    photo = DaylightPlaces.stuttgartSchillerplatz,
                    focusY = 0.5f,
                    washTop = com.example.ui.ds.PaletteB.BgTop,
                    // 6 Dec 2026 (worker 3): band photos fade into the navy base, never a blue or
                    // lavender tint (reference spec: one accent, violet; flat neutrals over photos).
                    washBottom = com.example.ui.ds.PaletteB.BgBase,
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
                    washBottom = com.example.ui.ds.PaletteB.BgBase,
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
                    washBottom = com.example.ui.ds.PaletteB.BgBase,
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
                    washBottom = com.example.ui.ds.PaletteB.BgBase,
                    tag = "Verstehen",
                    description = "Lesen: Stuttgart am Morgen",
                    onClick = onStartReading,
                    testTag = "studio_start_reading"
                )
            }
            Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                Text(
                    text = "DEIN LERNWERKZEUG",
                    style = DaylightLabel,
                    color = ivory.copy(alpha = 0.75f),
                    // 6 Dec 2026 (worker 3, rc-2 critique): the column already sits on the 18dp
                    // margin; the extra 6dp pushed the kicker off the shared left edge.
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                val reviewDetail = if (dueReviews > 0) {
                    "${if (dueReviews == 1) "1 Karte" else "$dueReviews Karten"} fällig · $savedWords gesammelt"
                } else {
                    "Nichts fällig · ${if (savedWords == 1) "1 Wort" else "$savedWords Wörter"} gesammelt"
                }
                // 7 Dec 2026 (UX audit P1-5): "Wiederholung" (due cards) now opens the Vokabelkarten route,
                // the same destination as the old separate "Vokabelkarten" tile, so the two are one tile.
                // It keeps the review tag/callback (studio_tool_review, onReviewDue) and the due-count detail.
                // That frees the slot for "Nachsprechen" and keeps the grid at an even number of tiles.
                ToolTileGrid(
                    tiles = listOf(
                        ToolTile("studio_tool_review", "Vokabelkarten", Icons.Rounded.Style, reviewDetail),
                    ) + listOfNotNull(
                        ToolTile("studio_tool_exam", "Prüfung", Icons.Rounded.Quiz, "C1-Modelltest")
                            .takeIf { com.example.ExamFeature.enabled }
                    ) + listOf(
                        ToolTile("studio_tool_curriculum", "Lehrwerk", Icons.Rounded.MenuBook, "Module und Aufgaben"),
                        ToolTile("studio_tool_fortschritt", "Fortschritt", Icons.Rounded.TrendingUp, "Serie und Abdeckung"),
                        // The Aussprache screen plays words and shows IPA; it has no recording or scoring (that is Nachsprechen).
                        ToolTile("studio_tool_aussprache", "Aussprache", Icons.Rounded.RecordVoiceOver, "Wörter anhören, IPA lesen"),
                        ToolTile("studio_tool_nachsprechen", "Nachsprechen", Icons.Rounded.Mic, "Echte Stimme, dein Satz"),
                        ToolTile("studio_tool_hoerbuch", "Hörbuch", Icons.Rounded.Headphones, "Echte Stimmen, echter Text"),
                        ToolTile("studio_tool_lesetexte", "Originaltexte", Icons.Rounded.MenuBook, "Echte Autoren, kein Lehrbuch"),
                        ToolTile("studio_tool_schreiben", "Schreibaufgaben", Icons.Rounded.Edit, "Textsorten üben"),
                    ),
                    onClick = { tile ->
                        when (tile.tag) {
                            "studio_tool_review" -> onReviewDue()
                            "studio_tool_exam" -> onOpenExam()
                            "studio_tool_curriculum" -> onOpenCurriculum()
                            "studio_tool_aussprache" -> onOpenAussprache()
                            "studio_tool_hoerbuch" -> onOpenHoerbuch()
                            "studio_tool_nachsprechen" -> onOpenNachsprechen()
                            "studio_tool_lesetexte" -> onOpenLesetexte()
                            "studio_tool_schreiben" -> onOpenSchreiben()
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
                    1f to bandAccent.bright.copy(alpha = 0.30f)
                )
            )
        )
        Text(
            text = skill.labelDe,
            style = daylightHero(titleSize),
            color = ivory,
            maxLines = 1,
            softWrap = false,
            // 6 Dec 2026 (worker 3, rc-2 critique): the band title and its clock line share the
            // screen's 18dp left margin (was 22 and 24 - two edges, both off the margin).
            modifier = Modifier.offset(x = 18.dp, y = titleY)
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
            modifier = Modifier.offset(x = 18.dp, y = titleY + 76.dp)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-18).dp, y = titleY)
                .width(116.dp)
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0B1020).copy(alpha = 0.88f)) // solid scrim over the photo, fixed width so tags align
                .padding(horizontal = 8.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = tag, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = Color.White)
        }
    }
}

private fun bandClock(skill: DaylightSkill): String = when (skill) {
    DaylightSkill.LESEN -> "06:40"
    DaylightSkill.HOEREN -> "12:10"
    DaylightSkill.SPRECHEN -> "18:30"
    DaylightSkill.SCHREIBEN -> "22:00"
}
