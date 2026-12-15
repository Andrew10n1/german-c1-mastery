package com.example.ui.screens

import com.example.ui.ds.SonareCinema
import com.example.ui.ds.sonareGlass
import com.example.ui.ds.sonareGlow
import com.example.ui.ds.sonareReveal
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ThemeIcon
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.daylightSerif
import com.example.ui.icons.AppIcon

/**
 * One tile of the Studio hub. [tag] is the test tag (studio_start_* for the four skill rooms,
 * studio_tool_* for the tools). [detail] is one short line; [badge] is the due badge (violet,
 * never gold: gold is reserved for achievements). [skill] adds the 8dp identity dot.
 */
internal data class StudioTileSpec(
    val tag: String,
    val label: String,
    val detail: String,
    val icon: ImageVector,
    val photo: Int? = null,
    val photoFocusY: Float = 0.5f,
    val badge: String? = null,
    val skill: SbeSkill? = null
) {
    /** Spoken action for TalkBack ("Vokabelkarten öffnen"). */
    val onClickLabel: String get() = "$label öffnen"
}

/** A group of tiles by intent: Üben, Hören & Sprechen, Lesen, Schreiben. */
internal data class StudioGroup(
    val key: String,
    val kicker: String,
    val title: String,
    val tiles: List<StudioTileSpec>
)

/** "7 Karten fällig · 24 gesammelt" (the shape rc_walk.py and StudioAndBibliothekTest rely on). */
internal fun studioReviewDetail(dueReviews: Int, savedWords: Int): String = when {
    dueReviews == 1 -> "1 Karte fällig · $savedWords gesammelt"
    dueReviews > 1 -> "$dueReviews Karten fällig · $savedWords gesammelt"
    savedWords == 1 -> "Nichts fällig · 1 Wort gesammelt"
    else -> "Nichts fällig · $savedWords Wörter gesammelt"
}

/** Due badge text, null when nothing is due. */
internal fun studioDueBadge(dueReviews: Int): String? = when {
    dueReviews <= 0 -> null
    dueReviews > 99 -> "99+ fällig"
    else -> "$dueReviews fällig"
}

/**
 * The Studio information architecture as plain data (unit-testable without Compose).
 * Tags, labels and the detail strings of the tool tiles are the contract of
 * tools/emulator/rc_walk.py: it taps them by label or detail, so do not rename them
 * without updating the walk in the same commit. Exams stay out unless [examEnabled].
 */
internal fun studioGroups(dueReviews: Int, savedWords: Int, examEnabled: Boolean): List<StudioGroup> {
    val ueben = buildList {
        add(
            StudioTileSpec(
                "studio_tool_review", "Vokabelkarten", studioReviewDetail(dueReviews, savedWords),
                Icons.Rounded.Style, badge = studioDueBadge(dueReviews)
            )
        )
        if (examEnabled) {
            add(StudioTileSpec("studio_tool_exam", "Prüfung", "C1-Modelltest", Icons.Rounded.Quiz))
        }
        add(StudioTileSpec("studio_tool_curriculum", "Lehrwerk", "Module und Aufgaben", Icons.Rounded.MenuBook))
        add(StudioTileSpec("studio_tool_fortschritt", "Fortschritt", "Serie und Abdeckung", Icons.Rounded.TrendingUp))
    }
    return listOf(
        StudioGroup("ueben", "Üben", "Wiederholen und Lernstand", ueben),
        StudioGroup(
            "hoeren_sprechen", "Hören & Sprechen", "Zuhören und sprechen",
            listOf(
                StudioTileSpec(
                    "studio_start_listening", "Hören", "Hörverstehen trainieren", Icons.Rounded.Hearing,
                    photo = DaylightPlaces.esslingenNeckar, photoFocusY = 0.5f, skill = SbeSkill.HOEREN
                ),
                StudioTileSpec(
                    "studio_start_speaking", "Sprechen", "Frei sprechen und Szenarien", Icons.Rounded.Forum,
                    photo = com.example.R.drawable.photo_speak_munich, photoFocusY = 0.55f, skill = SbeSkill.SPRECHEN
                ),
                // 12 Dec 2026: the everyday spoken German core (work, football, Stuttgart).
                StudioTileSpec(
                    "studio_tool_alltag", "Alltagsdeutsch", "Werk, Platz, Stuttgart: natürlich reden", Icons.Rounded.Forum,
                    skill = SbeSkill.SPRECHEN
                ),
                StudioTileSpec(
                    "studio_tool_nachsprechen", "Nachsprechen", "Echte Stimme, dein Satz", Icons.Rounded.Mic,
                    skill = SbeSkill.SPRECHEN
                ),
                // The Aussprache screen plays words and shows IPA; it has no recording or scoring (that is Nachsprechen).
                StudioTileSpec(
                    "studio_tool_aussprache", "Aussprache", "Wörter anhören, IPA lesen", Icons.Rounded.RecordVoiceOver,
                    skill = SbeSkill.SPRECHEN
                )
            )
        ),
        StudioGroup(
            "lesen", "Lesen", "Echte Texte lesen",
            listOf(
                StudioTileSpec(
                    "studio_start_reading", "Lesen", "Leseverstehen trainieren", Icons.Rounded.Newspaper,
                    photo = com.example.R.drawable.photo_heute_stuttgart, photoFocusY = 0.6f, skill = SbeSkill.LESEN
                )
            )
        ),
        StudioGroup(
            "schreiben", "Schreiben", "Eigene Texte schreiben",
            listOf(
                StudioTileSpec(
                    "studio_start_writing", "Schreiben", "Entwurf und Korrektur", Icons.Rounded.Edit,
                    photo = DaylightPlaces.stuttgartSchillerplatz, photoFocusY = 0.5f, skill = SbeSkill.SCHREIBEN
                ),
                StudioTileSpec(
                    "studio_tool_schreiben", "Schreibaufgaben", "Textsorten üben", Icons.Rounded.EditNote,
                    skill = SbeSkill.SCHREIBEN
                )
            )
        )
    )
}

/**
 * Studio, cinematic hub (11 Dec 2026, premium redesign). A violet hero wash behind a serif header, then
 * four sections by intent. Skill rooms are wide photo cards (one per row, label and detail on the dark end
 * of the scrim, no icon box); tools are flat rows on the canvas separated by hairlines (no card, no box in
 * a box). Every target is >= 48dp with a spoken action; one column at any width or font scale, so nothing
 * clips. Entrance is one staggered rise (sonareReveal). Signature, callbacks, labels, group keys and test
 * tags (studio_start_*, studio_tool_*, studio_group_*) are unchanged: tools/emulator/rc_walk.py relies on them.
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
    /** Kept for existing callers; the Vokabelkarten tile fires [onReviewDue] (same route). */
    onStartFlashcards: () -> Unit = {},
    onReviewDue: () -> Unit,
    onOpenExam: () -> Unit,
    onOpenCurriculum: () -> Unit,
    onOpenCoach: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenFortschritt: () -> Unit = {},
    onOpenAussprache: () -> Unit = {},
    onOpenNachsprechen: () -> Unit = {},
    onOpenAlltagsdeutsch: () -> Unit = {},
    onOpenSchreiben: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val examEnabled = com.example.ExamFeature.enabled
    val groups = remember(dueReviews, savedWords, examEnabled) {
        studioGroups(dueReviews, savedWords, examEnabled)
    }
    val onTile: (String) -> Unit = { tag ->
        when (tag) {
            "studio_start_listening" -> onStartListening()
            "studio_start_speaking" -> onStartSpeaking()
            "studio_start_reading" -> onStartReading()
            "studio_start_writing" -> onStartWriting()
            "studio_tool_review" -> onReviewDue()
            "studio_tool_exam" -> onOpenExam()
            "studio_tool_curriculum" -> onOpenCurriculum()
            "studio_tool_aussprache" -> onOpenAussprache()
            "studio_tool_nachsprechen" -> onOpenNachsprechen()
            "studio_tool_alltag" -> onOpenAlltagsdeutsch()
            "studio_tool_schreiben" -> onOpenSchreiben()
            else -> onOpenFortschritt()
        }
    }
    // Running stagger index per group so the whole page rises top to bottom in one wave.
    val startIndex = remember(groups) {
        var n = 1
        groups.map { g -> n.also { n += 1 + g.tiles.size } }
    }
    Box(modifier = modifier.fillMaxSize().background(SbeColors.Canvas)) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // The wash scrolls away with the header: atmosphere, not chrome.
                // Premium transformation: the living aurora instead of a static wash (same 360 dp band).
                // Nocturne iteration 1 (15 Dec 2026, owner mockup): the Studio header sits on the
                // flat obsidian canvas; the aurora wash is gone here too.
                Box(
                    modifier = Modifier.fillMaxWidth().height(420.dp)
                        .background(Brush.verticalGradient(0f to SbeColors.Surface1.copy(alpha = 0.55f), 1f to SbeColors.Canvas))
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 16.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    StudioHeader(onOpenCoach = onOpenCoach, onOpenProfile = onOpenProfile)
                    // Nocturne iteration 1 (15 Dec 2026, owner mockup): the four skill rooms render
                    // as one 2x2 photo bento straight after the Üben tools, not as full-width rows
                    // spread over three sections. Tags, labels and details are unchanged (rc_walk).
                    val uebenIndex = groups.indexOfFirst { it.key == "ueben" }
                    if (uebenIndex >= 0) {
                        StudioGroupSection(group = groups[uebenIndex], startIndex = startIndex[uebenIndex], onTile = onTile)
                        Spacer(Modifier.height(28.dp))
                    }
                    StudioSkillBento(groups = groups, startIndex = (startIndex.getOrNull(uebenIndex) ?: 1) + 6, onTile = onTile)
                    Spacer(Modifier.height(28.dp))
                    groups.forEachIndexed { index, group ->
                        if (group.key != "ueben") {
                            StudioGroupSection(group = group, startIndex = startIndex[index] + 6, onTile = onTile, showRooms = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioHeader(onOpenCoach: () -> Unit, onOpenProfile: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().sonareReveal(0).testTag("studio_header")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SbeKicker("Studio", modifier = Modifier.weight(1f))
            StudioHeaderButton(tag = "studio_tool_coach", description = "Coach", onClick = onOpenCoach) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = SbeColors.AccentText,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            StudioHeaderButton(tag = "studio_tool_profile", description = "Profil", onClick = onOpenProfile) {
                ThemeIcon(icon = AppIcon.PROFILE, size = 22.dp, tint = SbeColors.AccentText)
            }
        }
        Spacer(Modifier.height(8.dp))
        SbeTitle(text = "Was willst du heute üben?", size = 40.sp, maxLines = 3)
    }
}

/** 48dp round glass icon button with a spoken name (Coach, Profil). */
@Composable
private fun StudioHeaderButton(
    tag: String,
    description: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .sbePress(onClick = onClick, onClickLabel = "$description öffnen")
            .testTag(tag)
            .clip(CircleShape)
            .sonareGlass(CircleShape)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) { icon() }
}

@Composable
private fun StudioGroupSection(group: StudioGroup, startIndex: Int, onTile: (String) -> Unit, showRooms: Boolean = true) {
    val (allRooms, tools) = group.tiles.partition { it.photo != null }
    val rooms = if (showRooms) allRooms else emptyList()
    if (rooms.isEmpty() && tools.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth().testTag("studio_group_${group.key}")) {
        Column(modifier = Modifier.fillMaxWidth().sonareReveal(startIndex)) {
            SbeKicker(group.kicker)
            Spacer(Modifier.height(4.dp))
            SbeTitle(text = group.title, size = 26.sp, maxLines = 2)
        }
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rooms.forEachIndexed { i, spec ->
                StudioSkillCard(
                    spec = spec,
                    onClick = { onTile(spec.tag) },
                    modifier = Modifier.fillMaxWidth().sonareReveal(startIndex + 1 + i)
                )
            }
            if (tools.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    tools.forEachIndexed { i, spec ->
                        StudioToolRow(
                            spec = spec,
                            last = i == tools.lastIndex,
                            onClick = { onTile(spec.tag) },
                            modifier = Modifier.fillMaxWidth().sonareReveal(startIndex + 1 + rooms.size + i)
                        )
                    }
                }
            }
        }
    }
}

/**
 * A skill room: full-width photograph under a navy scrim, darkest where the type sits. Label and one-line
 * detail bottom-left, a chevron bottom-right, the 8dp skill dot top-right. No icon container. The whole
 * card is one target (min 128dp, grows with the font scale).
 */
@Composable
private fun StudioSkillCard(spec: StudioTileSpec, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    // Room colour worlds (owner decision 12 Dec 2026): each skill card carries its room's duotone and ink.
    val world = when (spec.tag) {
        "studio_start_listening" -> com.example.ui.ds.SonareRooms.Hoeren
        "studio_start_speaking" -> com.example.ui.ds.SonareRooms.Sprechen
        "studio_start_reading" -> com.example.ui.ds.SonareRooms.Lesen
        "studio_start_writing" -> com.example.ui.ds.SonareRooms.Schreiben
        else -> null
    }
    Box(
        modifier = modifier
            .heightIn(min = 156.dp * fontScale)
            .sbePress(onClick = onClick, onClickLabel = spec.onClickLabel)
            .testTag(spec.tag)
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SonareCinema.rimBrush(), shape)
    ) {
        Image(
            painter = painterResource(requireNotNull(spec.photo)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(0f, spec.photoFocusY * 2f - 1f),
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to SbeColors.Canvas.copy(alpha = 0.12f),
                    0.45f to SbeColors.Canvas.copy(alpha = 0.50f),
                    1f to SbeColors.Canvas.copy(alpha = 0.95f)
                )
            )
        )
        if (world != null) {
            Box(
                modifier = Modifier.matchParentSize().background(
                    Brush.linearGradient(
                        listOf(world.glow.copy(alpha = 0.42f), world.deep.copy(alpha = 0.30f), androidx.compose.ui.graphics.Color.Transparent)
                    )
                )
            )
        }
        if (spec.skill != null) {
            SbeDot(spec.skill.dot, Modifier.align(Alignment.TopEnd).padding(16.dp))
        }
        Row(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 40.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(spec.icon, contentDescription = null, tint = world?.ink ?: SbeColors.AccentText, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                StudioTileLabel(spec.label, size = 32.sp)
                StudioTileDetail(spec.detail, color = SbeColors.TextPrimary.copy(alpha = 0.82f))
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SbeColors.TextPrimary, modifier = Modifier.size(24.dp))
        }
    }
}

/**
 * Nocturne iteration 1 (15 Dec 2026, owner mockup "Studio photo bento"): the four skill rooms as a
 * 2x2 grid of photo cards. Each card carries a mono eyebrow in its Nocturne skill hue and the serif
 * skill name; photos, tags, labels, details and click semantics are the existing StudioSkillCard
 * contract. At narrow widths or large font scales the grid falls back to one column so nothing clips.
 */
@Composable
private fun StudioSkillBento(groups: List<StudioGroup>, startIndex: Int, onTile: (String) -> Unit) {
    val order = listOf("studio_start_speaking", "studio_start_listening", "studio_start_reading", "studio_start_writing")
    val rooms = groups.flatMap { it.tiles }.filter { it.photo != null && it.tag in order }
        .sortedBy { order.indexOf(it.tag) }
    if (rooms.isEmpty()) return
    val twoColumns = LocalConfiguration.current.screenWidthDp >= 360
    Column(
        modifier = Modifier.fillMaxWidth().testTag("studio_skill_bento").sonareReveal(startIndex),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SbeKicker("Hören · Sprechen · Lesen · Schreiben")
        Spacer(Modifier.height(2.dp))
        if (twoColumns) {
            rooms.chunked(2).forEachIndexed { row, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { spec ->
                        StudioBentoCard(spec = spec, onClick = { onTile(spec.tag) }, modifier = Modifier.weight(1f))
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            rooms.forEach { spec ->
                StudioBentoCard(spec = spec, onClick = { onTile(spec.tag) }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun StudioBentoCard(spec: StudioTileSpec, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val eyebrow = when (spec.tag) {
        "studio_start_speaking" -> "RHETORIK · C1" to com.example.ui.ds.Nocturne.SprechenCoral
        "studio_start_listening" -> "ORIGINALTON · C1" to com.example.ui.ds.Nocturne.HoerenTeal
        "studio_start_reading" -> "ESSAYS · C1" to com.example.ui.ds.Nocturne.LesenChampagne
        "studio_start_writing" -> "REGISTER · C1" to com.example.ui.ds.Nocturne.SchreibenOrchid
        else -> null
    }
    Box(
        modifier = modifier
            .heightIn(min = 178.dp * fontScale)
            .sbePress(onClick = onClick, onClickLabel = spec.onClickLabel)
            .testTag(spec.tag)
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SonareCinema.rimBrush(), shape)
    ) {
        Image(
            painter = painterResource(requireNotNull(spec.photo)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(0f, spec.photoFocusY * 2f - 1f),
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to SbeColors.Canvas.copy(alpha = 0.30f),
                    0.45f to SbeColors.Canvas.copy(alpha = 0.42f),
                    1f to SbeColors.Canvas.copy(alpha = 0.92f)
                )
            )
        )
        if (eyebrow != null) {
            // Design-audit rule (15 Dec 2026): mono eyebrows never sit on raw photo - they ride
            // a solid obsidian chip so the hue stays readable on any image.
            Text(
                text = eyebrow.first,
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    letterSpacing = 1.4.sp
                ),
                color = eyebrow.second,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SbeColors.Canvas.copy(alpha = 0.82f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Row(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 40.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                StudioTileLabel(spec.label, size = 30.sp)
                StudioTileDetail(spec.detail, color = SbeColors.TextPrimary.copy(alpha = 0.82f))
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SbeColors.TextPrimary, modifier = Modifier.size(22.dp))
        }
    }
}

/** A tool: icon, label, detail, optional due badge and chevron on the canvas; a hairline under it unless [last]. */
@Composable
private fun StudioToolRow(spec: StudioTileSpec, last: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val hairline = SbeColors.Hairline
    Row(
        modifier = modifier
            .heightIn(min = 68.dp * fontScale)
            .sbePress(onClick = onClick, onClickLabel = spec.onClickLabel)
            .testTag(spec.tag)
            .drawBehind {
                if (!last) {
                    val y = size.height - 0.5.dp.toPx()
                    drawLine(hairline, Offset(40.dp.toPx(), y), Offset(size.width, y), 1.dp.toPx())
                }
            }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(spec.icon, contentDescription = null, tint = SbeColors.AccentText, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            StudioTileLabel(spec.label, size = 21.sp)
            StudioTileDetail(spec.detail)
        }
        if (spec.badge != null) StudioDueBadge(spec.badge)
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SbeColors.TextTertiary, modifier = Modifier.size(22.dp))
    }
}

/** Violet due badge (gold is reserved for achievements). */
@Composable
private fun StudioDueBadge(text: String) {
    Box(
        modifier = Modifier
            .testTag("studio_due_badge")
            .heightIn(min = 24.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SbeColors.Accent)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = DaylightLabel.copy(letterSpacing = 0.sp),
            color = SbeColors.OnAccent,
            maxLines = 1
        )
    }
}

@Composable
private fun StudioTileLabel(text: String, size: androidx.compose.ui.unit.TextUnit) {
    Text(
        text = text,
        style = daylightSerif(size).copy(hyphens = Hyphens.Auto),
        color = SbeColors.TextPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun StudioTileDetail(text: String, color: androidx.compose.ui.graphics.Color = SbeColors.TextSecondary) {
    Text(
        text = text,
        style = DaylightLabel.copy(
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.sp,
            fontWeight = FontWeight.Normal
        ),
        color = color,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}
