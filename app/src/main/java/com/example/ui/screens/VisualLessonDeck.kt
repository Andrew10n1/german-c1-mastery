package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.VisualSlide
import com.example.ui.components.VisualConceptInfographic
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.launch

/**
 * Swipeable visual lesson: one idea per card. Each card is taught by its diagram
 * (before/after transformation, spectrum, arch, matrix ...) first, then one short
 * German example and one self-check. The diagram carries the explanation; text is
 * the caption. Slides come from [VisualLessonModule] data, so every module that has
 * a diagram type renders here without per-module UI code.
 *
 * [onCheckpoint] reports the FIRST tap per slide only (later taps are not evidence).
 */
@Composable
fun VisualLessonDeck(
    module: VisualLessonModule,
    modifier: Modifier = Modifier,
    finishText: String = "Weiter",
    onCheckpoint: (slideId: String, correctOnFirstTap: Boolean) -> Unit = { _, _ -> },
    onFinished: () -> Unit
) {
    val palette = LocalVibePalette.current
    val slides = module.slides
    if (slides.isEmpty()) return
    val pager = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val firstTap = remember(module.id) { mutableStateMapOf<String, Boolean>() }
    val isLast = pager.currentPage == slides.lastIndex

    Column(
        modifier = modifier.fillMaxWidth().testTag("visual_lesson_deck"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "VISUELLE LEKTION · ${module.estimatedMinutes} MIN",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
        }
        Text(module.title, style = DsArticleTitle, color = palette.textPrimary)
        Text(module.germanSubtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)

        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth(),
            pageSpacing = 12.dp,
            verticalAlignment = Alignment.Top
        ) { page ->
            SlideCard(
                slide = slides[page],
                onFirstTap = { slideId, ok ->
                    if (slideId !in firstTap) {
                        firstTap[slideId] = ok
                        onCheckpoint(slideId, ok)
                    }
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            slides.indices.forEach { i ->
                val active = i == pager.currentPage
                Box(
                    Modifier.padding(horizontal = 3.dp)
                        .size(if (active) 9.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (active) palette.primaryAccent else palette.borderStroke)
                )
            }
        }
        if (isLast) {
            DsGlowButton(text = finishText, onClick = onFinished, testTag = "visual_deck_finish")
        } else {
            DsGlowButton(
                text = "Nächste Karte",
                onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                testTag = "visual_deck_next"
            )
            DsGhostAction(text = "Karten überspringen", onClick = onFinished)
        }
    }
}

@Composable
private fun SlideCard(slide: VisualSlide, onFirstTap: (String, Boolean) -> Unit) {
    val palette = LocalVibePalette.current
    var chosen by remember(slide.id) { androidx.compose.runtime.mutableStateOf<Int?>(null) }
    DsCard(modifier = Modifier.testTag("visual_slide_${slide.id}")) {
        Text(
            "KARTE ${slide.slideIndex}/${slide.totalSlides}" + if (slide.isAiSynthesized) " · KI-generiert" else "",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.primaryAccent
        )
        Text(slide.headline, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
        // The diagram is the lesson: it comes before any prose.
        VisualConceptInfographic(
            diagramType = slide.diagramType,
            formulaBefore = slide.formulaBefore,
            formulaAfter = slide.formulaAfter,
            highlightRule = slide.highlightRule
        )
        Text(slide.keyInsight, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.elevatedSurface,
            border = BorderStroke(1.dp, palette.borderStroke),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(slide.microExampleDe, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
                Text(slide.microExampleGloss, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
        }
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.padding(top = 3.dp).size(8.dp).clip(CircleShape).background(palette.warningRed))
            Text("Falle: ${slide.commonTrap}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        slide.checkpoint?.let { cp ->
            Text("Selbsttest", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
            Text(cp.prompt, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
            cp.options.forEachIndexed { index, option ->
                val picked = chosen == index
                val showResult = chosen != null
                val correct = index == cp.correctIndex
                val border = when {
                    showResult && correct -> palette.tertiaryAccent
                    picked -> palette.warningRed
                    else -> palette.borderStroke
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.elevatedSurface,
                    border = BorderStroke(if (showResult && (correct || picked)) 1.5.dp else 1.dp, border),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).clickable {
                        if (chosen == null) onFirstTap(slide.id, index == cp.correctIndex)
                        chosen = index
                    }
                ) {
                    Text(option, color = palette.textPrimary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp))
                }
            }
            chosen?.let {
                val ok = it == cp.correctIndex
                Text(
                    (if (ok) "Richtig · " else "Noch prüfen · ") + cp.feedback,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (ok) palette.tertiaryAccent else palette.warningRed
                )
            }
        }
    }
}

