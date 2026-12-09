package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
                StudioTileSpec(
                    "studio_tool_hoerbuch", "Hörbuch", "Echte Stimmen, echter Text", Icons.Rounded.Headphones,
                    skill = SbeSkill.HOEREN
                ),
                // 8 Dec 2026: curated free podcasts. The detail line avoids every rc_walk.py tile needle.
                StudioTileSpec(
                    "studio_tool_podcasts", "Podcasts", "Gespräche und Nachrichtenvideos", Icons.Rounded.GraphicEq,
                    skill = SbeSkill.HOEREN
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
                    "studio_start_reading", "Lesen", "Lesesaal mit Originalartikeln", Icons.Rounded.Newspaper,
                    photo = com.example.R.drawable.photo_heute_stuttgart, photoFocusY = 0.6f, skill = SbeSkill.LESEN
                ),
                StudioTileSpec(
                    "studio_tool_lesetexte", "Originaltexte", "Echte Autoren, kein Lehrbuch", Icons.Rounded.TextSnippet,
                    skill = SbeSkill.LESEN
                ),
                // 8 Dec 2026: the learner's own link or text. The detail line avoids every rc_walk.py tile needle.
                StudioTileSpec(
                    "studio_tool_meine_quellen", "Meine Quellen", "Eigener Link oder Text", Icons.Rounded.Link,
                    skill = SbeSkill.LESEN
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
 * Studio, editorial hub (7 Dec 2026; replaces the 840dp absolute-offset band stack). A serif
 * header with kicker, then four sections by intent, each a grid of equal-size tiles with icon,
 * label, one-line detail and (for Vokabelkarten) the due badge. Two columns on phones (an odd
 * last tile spans the full width), one column on narrow screens or at large font scales so
 * nothing clips. Signature, callbacks and
 * test tags (studio_start_*, studio_tool_*) are unchanged.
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
    onOpenHoerbuch: () -> Unit = {},
    onOpenPodcasts: () -> Unit = {},
    onOpenNachsprechen: () -> Unit = {},
    onOpenLesetexte: () -> Unit = {},
    onOpenMeineQuellen: () -> Unit = {},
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
            "studio_tool_hoerbuch" -> onOpenHoerbuch()
            "studio_tool_podcasts" -> onOpenPodcasts()
            "studio_tool_nachsprechen" -> onOpenNachsprechen()
            "studio_tool_lesetexte" -> onOpenLesetexte()
            "studio_tool_meine_quellen" -> onOpenMeineQuellen()
            "studio_tool_schreiben" -> onOpenSchreiben()
            else -> onOpenFortschritt()
        }
    }
    Box(modifier = modifier.fillMaxSize().background(SbeColors.Canvas)) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                StudioHeader(onOpenCoach = onOpenCoach, onOpenProfile = onOpenProfile)
                groups.forEachIndexed { index, group ->
                    StudioGroupSection(group = group, enterIndex = index + 1, onTile = onTile)
                }
            }
        }
    }
}

@Composable
private fun StudioHeader(onOpenCoach: () -> Unit, onOpenProfile: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().sbeEnter(0).testTag("studio_header")) {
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

/** 48dp round icon button with a spoken name (Coach, Profil). */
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
            .background(SbeColors.Surface2)
            .border(1.dp, SbeColors.Hairline, CircleShape)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) { icon() }
}

@Composable
private fun StudioGroupSection(group: StudioGroup, enterIndex: Int, onTile: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().sbeEnter(enterIndex).testTag("studio_group_${group.key}")
    ) {
        SbeKicker(group.kicker)
        Spacer(Modifier.height(4.dp))
        SbeTitle(text = group.title, size = 28.sp, maxLines = 2)
        Spacer(Modifier.height(16.dp))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val fontScale = LocalDensity.current.fontScale
            // Two columns only where the label "Schreibaufgaben" and a two-line detail fit without clipping.
            val twoColumns = maxWidth >= 320.dp && fontScale <= 1.15f
            if (twoColumns) {
                val tileHeight = 148.dp * fontScale.coerceIn(1f, 1.15f)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    group.tiles.chunked(2).forEach { pair ->
                        if (pair.size == 1) {
                            // Odd tile out: full width (horizontal layout) instead of a blank half cell.
                            val spec = pair.first()
                            StudioTile(
                                spec = spec,
                                horizontal = true,
                                minHeight = 92.dp * fontScale.coerceAtLeast(1f),
                                onClick = { onTile(spec.tag) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { spec ->
                                    StudioTile(
                                        spec = spec,
                                        horizontal = false,
                                        minHeight = tileHeight,
                                        onClick = { onTile(spec.tag) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    group.tiles.forEach { spec ->
                        StudioTile(
                            spec = spec,
                            horizontal = true,
                            minHeight = 92.dp * fontScale.coerceAtLeast(1f),
                            onClick = { onTile(spec.tag) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

/**
 * One equal-size tile. Skill rooms carry a place photograph under a navy scrim (no hue);
 * tool tiles are flat Surface 1. The whole tile is one >= 48dp target with a spoken action.
 */
@Composable
private fun StudioTile(
    spec: StudioTileSpec,
    horizontal: Boolean,
    minHeight: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    val sized = if (horizontal) Modifier.heightIn(min = minHeight) else Modifier.height(minHeight)
    Box(
        modifier = modifier
            .then(sized)
            .sbePress(onClick = onClick, onClickLabel = spec.onClickLabel)
            .testTag(spec.tag)
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SbeColors.Hairline, shape)
    ) {
        if (spec.photo != null) {
            Image(
                painter = painterResource(spec.photo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, spec.photoFocusY * 2f - 1f),
                modifier = Modifier.matchParentSize()
            )
            // Neutral navy scrim, darkest where the text sits: legible on any photograph.
            Box(
                modifier = Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to SbeColors.Canvas.copy(alpha = 0.50f),
                        0.45f to SbeColors.Canvas.copy(alpha = 0.66f),
                        1f to SbeColors.Canvas.copy(alpha = 0.94f)
                    )
                )
            )
        }
        if (horizontal) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StudioIconDisc(spec.icon, onPhoto = spec.photo != null)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    StudioTileLabel(spec.label)
                    StudioTileDetail(spec.detail)
                    // One column is the narrow / large-font layout: the badge sits under the detail
                    // so it never squeezes the text.
                    if (spec.badge != null) {
                        Spacer(Modifier.height(4.dp))
                        StudioDueBadge(spec.badge)
                    }
                }
                if (spec.badge == null && spec.skill != null) SbeDot(spec.skill.dot)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StudioIconDisc(spec.icon, onPhoto = spec.photo != null)
                    StudioTileMark(spec)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    StudioTileLabel(spec.label)
                    StudioTileDetail(spec.detail)
                }
            }
        }
    }
}

@Composable
private fun StudioIconDisc(icon: ImageVector, onPhoto: Boolean) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (onPhoto) SbeColors.Canvas.copy(alpha = 0.72f) else SbeColors.Surface2),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SbeColors.AccentText,
            modifier = Modifier.size(22.dp)
        )
    }
}

/** Vertical tiles: the due badge if the tile has one, else the skill dot if it has one. */
@Composable
private fun StudioTileMark(spec: StudioTileSpec) {
    if (spec.badge != null) {
        StudioDueBadge(spec.badge)
    } else if (spec.skill != null) {
        SbeDot(spec.skill.dot)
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
private fun StudioTileLabel(text: String) {
    Text(
        text = text,
        style = daylightSerif(22.sp).copy(hyphens = Hyphens.Auto),
        color = SbeColors.TextPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun StudioTileDetail(text: String) {
    Text(
        text = text,
        style = DaylightLabel.copy(
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.sp,
            fontWeight = FontWeight.Normal
        ),
        color = SbeColors.TextSecondary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}
