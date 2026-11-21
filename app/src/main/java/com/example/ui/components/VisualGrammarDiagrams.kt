package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.C1Pillar
import com.example.domain.model.VisualDiagramType
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Visual Grammar Diagrams - Imprint/Headway Style
 *
 * Interactive, animated visual diagrams for each C1 grammar pillar.
 * Designed as primary learning content - not supplementary illustrations.
 * Minimal text, maximum visual metaphor.
 */

// ============================================================
// 1. NOMINAL TRANSFORM FLOW - Verbale → Nominalstil
// ============================================================

@Composable
fun NominalTransformFlowDiagram(
    before: String,
    after: String,
    transformationType: NominalTransformType = NominalTransformType.KAUSAL,
    pillarColor: Color,
    onStepComplete: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var currentStep by remember { mutableStateOf(0) }
    val steps = transformationType.steps
    val totalSteps = steps.size

    val inf = rememberInfiniteTransition(label = "nominalPulse")
    val pulseY by inf.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Restart),
        label = "pulse"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Transformation header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "VERBALE FORM → NOMINALSTIL",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = palette.textSecondary
            )
            Text(
                text = "${currentStep + 1} / $totalSteps",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }

        // BEFORE - Verbal form
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = palette.warningRed.copy(alpha = 0.08f),
            border = BorderStroke(1.5.dp, palette.warningRed.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("B2 VERBALE FORM", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.warningRed)
                    Box(modifier = Modifier.width(24.dp).height(2.dp).background(palette.warningRed.copy(alpha = 0.4f)))
                    Text(transformationType.beforeLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                Text(
                    text = "„$before“",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary
                )
            }
        }

        // Animated transformation arrow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val midX = size.width / 2f
                drawLine(
                    color = palette.secondaryAccent.copy(alpha = 0.5f),
                    start = Offset(midX, 0f),
                    end = Offset(midX, size.height - 40.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Pulsing transformation particle
                drawCircle(
                    color = pillarColor,
                    radius = 6.dp.toPx(),
                    center = Offset(midX, size.height * pulseY)
                )
            }
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = RoundedCornerShape(99.dp),
                color = palette.secondaryAccent
            ) {
                Text(
                    text = transformationType.transformationLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = contentColorOnAccent(palette.secondaryAccent),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // AFTER - Nominal form
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = palette.tertiaryAccent.copy(alpha = 0.1f),
            border = BorderStroke(2.dp, palette.tertiaryAccent.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("C1 NOMINALSTIL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.tertiaryAccent)
                    Box(modifier = Modifier.width(24.dp).height(2.dp).background(palette.tertiaryAccent.copy(alpha = 0.4f)))
                    Text(transformationType.afterLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                Text(
                    text = "„$after“",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            }
        }

        // Step detail
        if (currentStep < steps.size) {
            val step = steps[currentStep]
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(300)) + slideInVertically(
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)
                ) { it / 2 },
                exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { -it / 2 }
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(36.dp).clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${currentStep + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = contentColorOnAccent(pillarColor)
                                )
                            }
                            Column {
                                Text(step.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                                Text(step.description, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                            }
                        }
                        if (step.example.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.imprintStageSurface,
                                border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("„${step.example}“", style = MaterialTheme.typography.bodyMedium.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (currentStep > 0) {
                OutlinedButton(onClick = { currentStep-- }) { Text("Zurück") }
            } else {
                Spacer(Modifier.width(80.dp))
            }

            if (currentStep < totalSteps - 1) {
                androidx.compose.material3.Button(
                    onClick = { currentStep++; onStepComplete(currentStep) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = pillarColor, contentColor = contentColorOnAccent(pillarColor))
                ) { Text("Weiter") }
            } else {
                androidx.compose.material3.Button(
                    onClick = { onStepComplete(currentStep) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = palette.tertiaryAccent, contentColor = contentColorOnAccent(palette.tertiaryAccent))
                ) { Text("Verstanden") }
            }
        }
    }
}

enum class NominalTransformType(
    val beforeLabel: String,
    val afterLabel: String,
    val transformationLabel: String,
    val steps: List<NominalTransformStep>
) {
    KAUSAL(
        beforeLabel = "Kausaler Nebensatz (weil)",
        afterLabel = "Kausale Präposition (infolge + Genitiv)",
        transformationLabel = "NOMINAL-KOMPRESSION + GENITIV",
        steps = listOf(
            NominalTransformStep("Verb entfernen", "Das finite Verb ‚steigt‘ wird gestrichen", "weil die Temperatur steigt → infolge steigender Temperatur"),
            NominalTransformStep("Subjekt → Genitiv", "Das Subjekt ‚Temperatur‘ wird zum Genitivattribut", "steigende Temperatur → steigender Temperatur"),
            NominalTransformStep("Präposition wählen", "‚infolge‘ verlangt zwingend Genitiv", "infolge + Genitiv = C1-Standard")
        )
    ),
    FINAL(
        beforeLabel = "Finaler Nebensatz (um ... zu)",
        afterLabel = "Finale Präposition (zur + Nominalisierung + Genitiv)",
        transformationLabel = "NOMINALISIERUNG + ARTIKELVERSCHMELZUNG",
        steps = listOf(
            NominalTransformStep("Infinitiv → Nominalisierung", "‚glätten‘ wird zum Substantiv ‚Glättung‘", "um ... zu glätten → zur Glättung"),
            NominalTransformStep("zu + dem = zum", "Artikelverschmelzung beachten: zu + dem = zum", "zur Glättung der Drehmomentlücke"),
            NominalTransformStep("Objekt → Genitiv", "‚Drehmomentlücke‘ rutscht in den Genitiv", "zur Glättung der Drehmomentlücke")
        )
    ),
    KONZESSIV(
        beforeLabel = "Konzessiver Nebensatz (obwohl)",
        afterLabel = "Konzessive Präposition (ungeachtet + Genitiv)",
        transformationLabel = "KONZESSIVE VERDICHTUNG",
        steps = listOf(
            NominalTransformStep("Konjunktion ersetzen", "‚obwohl‘ wird zu ‚ungeachtet‘", "obwohl die Messdaten schwanken → ungeachtet schwankender Messdaten"),
            NominalTransformStep("Verb → Partizip/Adjektiv", "‚schwanken‘ wird zum Partizip ‚schwankend‘", "ungeachtet schwankender Messdaten"),
            NominalTransformStep("Genitiv-Kongruenz", "Adjektivendung ‚-er‘ für femininen Genitiv Plural", "ungeachtet schwankender Messdaten")
        )
    )
}

data class NominalTransformStep(
    val title: String,
    val description: String,
    val example: String = ""
)

// ============================================================
// 2. KONJUNKTIV SPECTRUM - Indikativ ↔ Konj. I ↔ Konj. II
// ============================================================

@Composable
fun KonjunktivSpectrumDiagram(
    pillarColor: Color,
    onStepComplete: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var currentZone by remember { mutableStateOf(0) }
    val zones = KonjunktivZoneData.zones
    val totalZones = zones.size

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("KONJUNKTIV-SPEKTRUM", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp), color = palette.textSecondary)

        // Spectrum track
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .padding(horizontal = 16.dp)
        ) {
            val leftX = 20f
            val rightX = size.width - 20f
            val y = size.height / 2f
            val trackWidth = rightX - leftX

            // Gradient track
            drawLine(
                brush = Brush.horizontalGradient(zones.map { it.color }),
                start = Offset(leftX, y),
                end = Offset(rightX, y),
                strokeWidth = 10.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Zone markers
            zones.forEachIndexed { index, zone ->
                val zoneLeft = leftX + trackWidth * zone.start
                val zoneRight = leftX + trackWidth * zone.end
                val zoneCenter = (zoneLeft + zoneRight) / 2

                // Highlight current zone
                if (index == currentZone) {
                    drawLine(
                        color = zone.color.copy(alpha = 0.7f),
                        start = Offset(zoneLeft, y),
                        end = Offset(zoneRight, y),
                        strokeWidth = 16.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Zone center dot
                drawCircle(
                    color = if (index == currentZone) zone.color else zone.color.copy(alpha = 0.5f),
                    radius = if (index == currentZone) 12.dp.toPx() else 8.dp.toPx(),
                    center = Offset(zoneCenter, y)
                )

                // Zone label below
                // Note: Text drawing in Canvas is complex, using separate layout below
            }

            // Current position indicator
            val currentZoneData = zones[currentZone]
            val currentCenter = leftX + trackWidth * (currentZoneData.start + currentZoneData.end) / 2
            drawCircle(color = palette.imprintStageBg, radius = 18.dp.toPx(), center = Offset(currentCenter, y))
            drawCircle(color = currentZoneData.color, radius = 10.dp.toPx(), center = Offset(currentCenter, y))
        }

        // Zone cards
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            zones.forEachIndexed { index, zone ->
                val isCurrent = index == currentZone
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrent) zone.color.copy(alpha = 0.15f) else palette.cardSurface,
                    border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) zone.color else palette.borderStroke)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(zone.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = zone.color)
                        Text(zone.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, textAlign = TextAlign.Center)
                        Text("„${zone.example}“", style = MaterialTheme.typography.bodySmall.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), color = palette.textPrimary, textAlign = TextAlign.Center)
                    }
                }
            }
        }

        // Current zone detail
        val zone = zones[currentZone]
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(300)) + slideInVertically(animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)) { it / 2 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { -it / 2 }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = zone.color.copy(alpha = 0.1f),
                border = BorderStroke(1.5.dp, zone.color)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                drawCircle(color = zone.color, radius = cx, center = Offset(cx, cx))
                                drawCircle(color = contentColorOnAccent(zone.color), radius = cx * 0.4f, center = Offset(cx, cx))
                            }
                        }
                        Column {
                            Text(zone.detailTitle, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = zone.color)
                            Text(zone.detailDescription, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                    }

                    // Grammar rule
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.imprintStageSurface,
                        border = BorderStroke(1.dp, zone.color.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("REGEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = zone.color)
                            Text(zone.grammarRule, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        }
                    }

                    // Common trap
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.warningRed.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.warningRed, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                            Text(zone.trapWarning, style = MaterialTheme.typography.bodySmall, color = palette.imprintStageText)
                        }
                    }
                }
            }
        }

        // Navigation
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (currentZone > 0) {
                OutlinedButton(onClick = { currentZone-- }) { Text("Zurück") }
            }
            if (currentZone < totalZones - 1) {
                androidx.compose.material3.Button(
                    onClick = { currentZone++; onStepComplete(currentZone) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = zone.color, contentColor = contentColorOnAccent(zone.color))
                ) { Text("Weiter") }
            } else {
                androidx.compose.material3.Button(
                    onClick = { onStepComplete(currentZone) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = palette.tertiaryAccent, contentColor = contentColorOnAccent(palette.tertiaryAccent))
                ) { Text("Verstanden") }
            }
        }
    }
}

data class KonjunktivZone(
    val label: String,
    val description: String,
    val example: String,
    val color: Color,
    val start: Float,
    val end: Float,
    val detailTitle: String,
    val detailDescription: String,
    val grammarRule: String,
    val trapWarning: String
)

object KonjunktivZoneData {
    val zones = listOf(
        KonjunktivZone(
            label = "INDIKATIV",
            description = "Fakt / Realität / Eigene Aussage",
            example = "Das Signal ist stabil.",
            color = Color(0xFF2A9D8F),
            start = 0f,
            end = 0.33f,
            detailTitle = "Indikativ = Direkte Realität",
            detailDescription = "Der Indikativ stellt Tatsachen dar, für die der Sprecher die Verantwortung übernimmt. In technischen Berichten für eigene Messungen und Beobachtungen.",
            grammarRule = "Keine Konjunktiv-Formen. Finite Verbform steht normal im Satz.",
            trapWarning = "Nicht für fremde Aussagen verwenden! Bei Zitaten Konjunktiv I oder II wählen."
        ),
        KonjunktivZone(
            label = "KONJUNKTIV I",
            description = "Neutrale Distanz / Indirekte Rede / Referate",
            example = "Laut Zulieferer sei das Signal stabil.",
            color = Color(0xFF457B9D),
            start = 0.33f,
            end = 0.66f,
            detailTitle = "Konjunktiv I = Fremde Aussage markieren",
            detailDescription = "Konjunktiv I distanziert sich von der Aussage eines Dritten. Er signalisiert: ‚Das hat jemand gesagt, ich übernehme es nicht als eigene Tatsache.‘ Im Statusbericht, Protokoll, Fachartikel Standard.",
            grammarRule = "Präsens: Stamm + -e/-est/-e/-en/-et/-en. Keine Umlaute. 3. Sg. oft formgleich mit Infinitiv (sei, habe, liege).",
            trapWarning = "Bei Formgleichheit mit Indikativ (z. B. ‚haben‘) auf Konjunktiv II ausweichen: ‚hätten‘ statt ‚haben‘."
        ),
        KonjunktivZone(
            label = "KONJUNKTIV II",
            description = "Irrealis / Höflichkeit / Vermutung / Ersatzform",
            example = "Wäre hier nicht mehr Hysterese sinnvoll?",
            color = Color(0xFF1D3557),
            start = 0.66f,
            end = 1f,
            detailTitle = "Konjunktiv II = Nicht-Faktisches / Höflichkeit",
            detailDescription = "Konjunktiv II drückt aus: etwas ist nicht real (Irrealis), nur vermutet, oder als höfliche Form. Im Engineering-Review: diplomatische Korrekturvorschläge. Im Alltag: höfliche Bitten.",
            grammarRule = "Präteritum-Stamm + Umlaut (falls möglich) + -e/-est/-e/-en/-et/-en. Oder: ‚würde‘ + Infinitiv. Ersatzform bei Formgleichheit zu Indikativ/Konj. I.",
            trapWarning = "Doppeltes ‚würde‘ im Nebensatz vermeiden: ‚wenn er käme‘ nicht ‚wenn er würde kommen‘."
        )
    )
}

// ============================================================
// 3. PARTICIPLE UNPACK TREE - Article → Participle → Noun
// ============================================================

@Composable
fun ParticipleUnpackTreeDiagram(
    before: String,
    after: String,
    pillarColor: Color,
    onStepComplete: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var currentStep by remember { mutableStateOf(0) }
    val steps = listOf(
        ParticipleStep("Artikel finden", "Der erste Anker beim Lesen/Hören ist der Artikel (der/die/das/den/dem/des)", "die", palette.secondaryAccent),
        ParticipleStep("Nomen lokalisieren", "Springen Sie vom Artikel direkt zum Kernnomen am Satzende", "Kennlinie", palette.tertiaryAccent),
        ParticipleStep("Modifikatoren scannen", "Alles dazwischen sind Linksattribute - Partizipien, Präpositionalgruppen, Adjektive", "gestern am Prüfstand bedatete", palette.goldAccent),
        ParticipleStep("Partizip identifizieren", "Partizip I (-end) = aktiv/gleichzeitig; Partizip II (-t/-en) = passiv/abgeschlossen", "bedatete = Partizip II, passiv", palette.primaryAccent)
    )
    val totalSteps = steps.size

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("PARTIZIPIALATTRIBUT ENTPACKEN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp), color = palette.textSecondary)

        // Before/After comparison
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = palette.warningRed.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("RELATIVSATZ (B2)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.warningRed)
                    Text("„$before“", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = palette.tertiaryAccent.copy(alpha = 0.1f),
                border = BorderStroke(1.5.dp, palette.tertiaryAccent.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("PARTIZIPIALATTRIBUT (C1)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.tertiaryAccent)
                    Text("„$after“", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                }
            }
        }

        // Visual tree structure
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val topY = 40f
                val midY = size.height / 2f
                val bottomY = size.height - 40f
                val spread = size.width * 0.3f

                // Root: Article
                val articleX = centerX
                drawCircle(palette.secondaryAccent, radius = 30.dp.toPx(), center = Offset(articleX, topY))
                drawCircle(contentColorOnAccent(palette.secondaryAccent), radius = 24.dp.toPx(), center = Offset(articleX, topY))

                // Branches to middle: Participle
                val participleX = centerX
                drawLine(
                    color = palette.goldAccent.copy(alpha = 0.5f),
                    start = Offset(articleX, topY + 30.dp.toPx()),
                    end = Offset(participleX, midY - 30.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(palette.goldAccent, radius = 35.dp.toPx(), center = Offset(participleX, midY))
                drawCircle(contentColorOnAccent(palette.goldAccent), radius = 28.dp.toPx(), center = Offset(participleX, midY))

                // Branch to bottom: Noun
                val nounX = centerX
                drawLine(
                    color = palette.tertiaryAccent.copy(alpha = 0.5f),
                    start = Offset(participleX, midY + 35.dp.toPx()),
                    end = Offset(nounX, bottomY - 30.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(palette.tertiaryAccent, radius = 30.dp.toPx(), center = Offset(nounX, bottomY))
                drawCircle(contentColorOnAccent(palette.tertiaryAccent), radius = 24.dp.toPx(), center = Offset(nounX, bottomY))
            }

            // Labels
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("ARTIKEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.secondaryAccent)
                Text("der / die / das", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("PARTIZIPIAL-\nATTRIBUT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.goldAccent, textAlign = TextAlign.Center)
                Text("[ Kontext + Partizip ]", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("KERN-NOMEN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.tertiaryAccent)
                Text("Kennlinie", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
        }

        // Step detail
        val step = steps[currentStep]
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(300)) + slideInVertically(animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)) { it / 2 }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = step.color.copy(alpha = 0.1f),
                border = BorderStroke(1.5.dp, step.color)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${currentStep + 1}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = contentColorOnAccent(step.color))
                        }
                        Column {
                            Text(step.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = step.color)
                            Text(step.description, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                    }

                    // Visual example
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.imprintStageSurface,
                        border = BorderStroke(1.dp, step.color.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(step.example, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), color = step.color)
                        }
                    }

                    // Rule summary
                    if (currentStep == steps.lastIndex) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = pillarColor.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("MERKREGEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                                Text("Artikel → Nomen finden → Modifikatoren dazwischen lesen", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                Text("Partizip I (-end) = aktiv/gleichzeitig • Partizip II = passiv/abgeschlossen", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Navigation
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (currentStep > 0) {
                OutlinedButton(onClick = { currentStep-- }) { Text("Zurück") }
            }
            if (currentStep < totalSteps - 1) {
                androidx.compose.material3.Button(
                    onClick = { currentStep++; onStepComplete(currentStep) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = step.color, contentColor = contentColorOnAccent(step.color))
                ) { Text("Weiter") }
            } else {
                androidx.compose.material3.Button(
                    onClick = { onStepComplete(currentStep) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = palette.tertiaryAccent, contentColor = contentColorOnAccent(palette.tertiaryAccent))
                ) { Text("Verstanden") }
            }
        }
    }
}

data class ParticipleStep(
    val title: String,
    val description: String,
    val example: String,
    val color: Color
)

// ============================================================
// 4. SENTENCE BRACKET ARCH - Vorfeld, Verb II, Mittelfeld, Ende
// ============================================================

@Composable
fun SentenceBracketArchDiagram(
    exampleSentence: String = "Über die Freigabe sprechen wir gleich kurz im Team",
    pillarColor: Color,
    onStepComplete: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var currentSlot by remember { mutableStateOf(0) }
    val slots = listOf(
        BracketSlotData("VORFELD", "Thema / Fokus", "Position 1", palette.goldAccent, "Über die Freigabe"),
        BracketSlotData("VERB II", "Finites Verb", "Position 2 (starr)", palette.secondaryAccent, "sprechen"),
        BracketSlotData("MITTELFELD", "Ergänzungen", "TeKaMoLo-Reihenfolge", palette.primaryAccent, "wir gleich kurz im Team"),
        BracketSlotData("ENDE", "Infinitiv / Partizip", "Satzklammer schließen", palette.tertiaryAccent, "")
    )
    val totalSlots = slots.size

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("SATZKLAMMER & TEKAMOLO", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp), color = palette.textSecondary)

        // Sentence display
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = palette.imprintStageSurface,
            border = BorderStroke(1.dp, palette.borderStroke)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Full sentence
                Text(
                    text = "„$exampleSentence“",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )

                // Bracket arch visualization
                Canvas(
                    modifier = Modifier.fillMaxWidth().height(70.dp)
                ) {
                    val leftX = size.width * 0.1f
                    val rightX = size.width * 0.9f
                    val baseY = size.height * 0.8f

                    val archPath = Path().apply {
                        moveTo(leftX, baseY)
                        cubicTo(leftX, 16.dp.toPx(), rightX, 16.dp.toPx(), rightX, baseY)
                    }
                    drawPath(
                        path = archPath,
                        brush = Brush.horizontalGradient(listOf(palette.secondaryAccent, palette.tertiaryAccent)),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(palette.secondaryAccent, radius = 8.dp.toPx(), center = Offset(leftX, baseY))
                    drawCircle(palette.tertiaryAccent, radius = 8.dp.toPx(), center = Offset(rightX, baseY))
                }

                // Slots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    slots.forEachIndexed { index, slot ->
                        val isCurrent = index == currentSlot
                        Surface(
                            modifier = Modifier.weight(1f).height(70.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) slot.color.copy(alpha = 0.15f) else slot.color.copy(alpha = 0.08f),
                            border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) slot.color else palette.borderStroke)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(slot.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = slot.color)
                                Text(slot.description, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, textAlign = TextAlign.Center)
                                Text("„${slot.example}“", style = MaterialTheme.typography.bodySmall.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), color = palette.textPrimary, textAlign = TextAlign.Center, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Current slot detail
        val slot = slots[currentSlot]
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(300)) + slideInVertically(animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)) { it / 2 }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = slot.color.copy(alpha = 0.1f),
                border = BorderStroke(1.5.dp, slot.color)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                drawCircle(color = slot.color, radius = cx, center = Offset(cx, cx))
                                drawCircle(color = contentColorOnAccent(slot.color), radius = cx * 0.4f, center = Offset(cx, cx))
                            }
                        }
                        Column {
                            Text(slot.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = slot.color)
                            Text(slot.description, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                    }

                    // Slot-specific content
                    when (currentSlot) {
                        0 -> { // Vorfeld
                            Text("Nur EIN Element im Vorfeld! Beliebig: Subjekt, Objekt, Adverbial, ganzer Nebensatz.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                            Surface(shape = RoundedCornerShape(10.dp), color = palette.imprintStageSurface) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Beispiele:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                                    Text("„Heute besprechen wir...“ (Zeit)", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                    Text("„Das Problem lösen wir...“ (Objekt)", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                    Text("„Weil es dringend ist, ...“ (Nebensatz)", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                }
                            }
                        }
                        1 -> { // Verb II
                            Text("Das finite Verb steht IMMER auf Position 2. Keine Ausnahme im Hauptsatz!", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                            Surface(shape = RoundedCornerShape(10.dp), color = palette.warningRed.copy(alpha = 0.1f)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("⚠ Trennbare Verben:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.warningRed)
                                    Text("Vorsilbe wandert ans ENDE: an-fangen → fängt ... an", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                }
                            }
                        }
                        2 -> { // Mittelfeld
                            Text("Reihenfolge: TE (Wann) → KA (Warum) → MO (Wie) → LO (Wo)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TeKamoloChip("TE", "Wann", "heute / jetzt", palette.secondaryAccent)
                                TeKamoloChip("KA", "Warum", "deshalb / daher", palette.warningRed)
                                TeKamoloChip("MO", "Wie", "schnell / gut", palette.goldAccent)
                                TeKamoloChip("LO", "Wo", "hier / dort", palette.tertiaryAccent)
                            }
                        }
                        3 -> { // Ende
                            Text("Hier landen: Infinitiv (bei Modalen/Zukunft), Partizip II (Perfekt/Passiv), Präpositionalobjekte", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                            Surface(shape = RoundedCornerShape(10.dp), color = palette.imprintStageSurface) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Satzklammer schließen:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                                    Text("sprechen ... an → „Wir sprechen das Thema an“", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                    Text("haben ... gemacht → „Wir haben es gemacht“", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Navigation
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (currentSlot > 0) {
                OutlinedButton(onClick = { currentSlot-- }) { Text("Zurück") }
            }
            if (currentSlot < totalSlots - 1) {
                androidx.compose.material3.Button(
                    onClick = { currentSlot++; onStepComplete(currentSlot) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = slot.color, contentColor = contentColorOnAccent(slot.color))
                ) { Text("Weiter") }
            } else {
                androidx.compose.material3.Button(
                    onClick = { onStepComplete(currentSlot) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = palette.tertiaryAccent, contentColor = contentColorOnAccent(palette.tertiaryAccent))
                ) { Text("Verstanden") }
            }
        }
    }
}

data class BracketSlotData(
    val label: String,
    val description: String,
    val position: String,
    val color: Color,
    val example: String
)

@Composable
private fun RowScope.TeKamoloChip(code: String, question: String, example: String, color: Color) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(code, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color)
            Text(question, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            Text(example, style = MaterialTheme.typography.labelSmall.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), color = palette.textPrimary)
        }
    }
}

// ============================================================
// 5. MODAL PARTICLE MATRIX - 2x2 Tone Matrix
// ============================================================

@Composable
fun ModalParticleMatrixDiagram(
    pillarColor: Color,
    onStepComplete: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var currentParticle by remember { mutableStateOf(0) }
    val particles = ModalParticleData.particles
    val totalParticles = particles.size

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("MODALPARTIKELN - TONREGELUNG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp), color = palette.textSecondary)

        // Matrix grid
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModalParticleMatrixCell(particles[0], isCurrent = currentParticle == 0, onClick = { currentParticle = 0; onStepComplete(0) })
                ModalParticleMatrixCell(particles[2], isCurrent = currentParticle == 2, onClick = { currentParticle = 2; onStepComplete(2) })
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModalParticleMatrixCell(particles[1], isCurrent = currentParticle == 1, onClick = { currentParticle = 1; onStepComplete(1) })
                ModalParticleMatrixCell(particles[3], isCurrent = currentParticle == 3, onClick = { currentParticle = 3; onStepComplete(3) })
            }
        }

        // Current particle detail
        val particle = particles[currentParticle]
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(300)) + slideInVertically(animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)) { it / 2 }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = particle.color.copy(alpha = 0.12f),
                border = BorderStroke(1.5.dp, particle.color)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = particle.particle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = contentColorOnAccent(particle.color)
                            )
                        }
                        Column {
                            Text(particle.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = particle.color)
                            Text(particle.description, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                    }

                    // Tone meters
                    ToneMeterRow("Wärme & Nähe", particle.warmth, palette.tertiaryAccent)
                    ToneMeterRow("Direktheit", particle.directness, palette.warningRed)
                    ToneMeterRow("Impliziter Subtext", particle.subtext, palette.goldAccent)

                    // Example
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.imprintStageSurface,
                        border = BorderStroke(1.dp, particle.color.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("BEISPIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = particle.color)
                            Text("„${particle.example}“", style = MaterialTheme.typography.bodyMedium.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontWeight = FontWeight.Medium), color = palette.textPrimary)
                            Text(particle.exampleGloss, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }

                    // Regional note for fei
                    if (particle.particle == "fei") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.warningRed.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("🗣️", fontSize = 18.sp)
                                Column {
                                    Text("SCHWÄBISCH / SÜDDEUTSCH", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.warningRed)
                                    Text("Passiv verstehen! Im formellen Meeting neutral formulieren: ‚nicht zu unterschätzen‘", style = MaterialTheme.typography.bodySmall, color = palette.imprintStageText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModalParticleMatrixCell(
    particle: ModalParticle,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        color = if (isCurrent) particle.color.copy(alpha = 0.2f) else particle.color.copy(alpha = 0.08f),
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) particle.color else palette.borderStroke)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(particle.particle, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = particle.color)
            Text(particle.shortDescription, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ToneMeterRow(label: String, fraction: Float, color: Color) {
    val palette = LocalVibePalette.current
    val anim by animateFloatAsState(targetValue = fraction, animationSpec = tween(400), label = label)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, modifier = Modifier.width(100.dp))
        androidx.compose.material3.LinearProgressIndicator(
            progress = { anim },
            color = color,
            trackColor = color.copy(alpha = 0.15f),
            modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(99.dp))
        )
    }
}

data class ModalParticle(
    val particle: String,
    val label: String,
    val shortDescription: String,
    val description: String,
    val warmth: Float,
    val directness: Float,
    val subtext: Float,
    val example: String,
    val exampleGloss: String,
    val color: Color
)

object ModalParticleData {
    val particles = listOf(
        ModalParticle(
            particle = "doch mal",
            label = "Einladend abmildern",
            shortDescription = "Warm & einladend",
            description = "Mildert Bitten und Aufforderungen ab. Signalisiert: ‚Ich gehe davon aus, dass du kooperierst.‘ Typisch für kollegiale, freundliche Interaktion.",
            warmth = 0.88f,
            directness = 0.42f,
            subtext = 0.75f,
            example = "Könnten Sie da bitte kurz mal drüberschauen?",
            exampleGloss = "Could you please take a quick look?",
            color = Color(0xFF2A9D8F)
        ),
        ModalParticle(
            particle = "wohl",
            label = "Höfliche Vermutung",
            shortDescription = "Distanziert & höflich",
            description = "Markiert eine Annahme ohne Gewissheit. Kein Vorwurf, reine Vermutung. Im Berufsalltag Standard für diplomatische Hypothesen.",
            warmth = 0.62f,
            directness = 0.35f,
            subtext = 0.90f,
            example = "Da ist der Artikel wohl zweimal drübergegangen.",
            exampleGloss = "The item was probably scanned twice.",
            color = Color(0xFF457B9D)
        ),
        ModalParticle(
            particle = "halt / eben",
            label = "Pragmatische Akzeptanz",
            shortDescription = "Sachlich & akzeptierend",
            description = "Signalisiert: ‚So ist es nun mal, lass uns damit arbeiten.‘ Kein emotionales Laden, reine Faktenakzeptanz. Sehr häufig im technischen Alltag.",
            warmth = 0.50f,
            directness = 0.72f,
            subtext = 0.84f,
            example = "Die Toleranz ist halt so eng spezifiziert.",
            exampleGloss = "The tolerance is just specified that tightly.",
            color = Color(0xFF81C7BF)
        ),
        ModalParticle(
            particle = "fei (schwäb.)",
            label = "Wichtiger Hinweis / Überraschung",
            shortDescription = "Nachdrücklich & warnend",
            description = "Süddeutscher Marker für: ‚Achtung, das ist wichtig / überraschend / nicht trivial!‘ Verstärkt die Dringlichkeit einer Information. Nicht wörtlich übersetzbar.",
            warmth = 0.78f,
            directness = 0.68f,
            subtext = 0.94f,
            example = "Des isch heut fei glatt draußen, gell!",
            exampleGloss = "Watch out, it's really icy out there today!",
            color = Color(0xFFB00020)
        )
    )
}

// ============================================================
// 6. ARGUMENT PYRAMID - Rhetoric Layers
// ============================================================

@Composable
fun ArgumentPyramidDiagram(
    pillarColor: Color,
    onStepComplete: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var currentLayer by remember { mutableStateOf(0) }
    val layers = ArgumentLayerData.layers
    val totalLayers = layers.size

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("KONZESSIVE RHETORIK - PYRAMIDE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp), color = palette.textSecondary)

        // Pyramid visualization
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            layers.forEachIndexed { index, layer ->
                val isCurrent = index == currentLayer
                val isCompleted = index < currentLayer
                val widthFraction = 0.45f + (layers.size - 1 - index) * 0.1f

                Surface(
                    modifier = Modifier
                        .fillMaxWidth(widthFraction)
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    color = when {
                        isCurrent -> layer.color.copy(alpha = 0.18f)
                        isCompleted -> layer.color.copy(alpha = 0.12f)
                        else -> palette.elevatedSurface.copy(alpha = 0.5f)
                    },
                    border = BorderStroke(
                        if (isCurrent) 2.dp else 1.dp,
                        if (isCurrent) layer.color else if (isCompleted) layer.color.copy(alpha = 0.6f) else palette.borderStroke
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(layer.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (isCurrent) layer.color else if (isCompleted) layer.color else palette.textSecondary)
                        Text(layer.template, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                    }
                }
            }
        }

        // Current layer detail
        val layer = layers[currentLayer]
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(300)) + slideInVertically(animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)) { it / 2 }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = layer.color.copy(alpha = 0.12f),
                border = BorderStroke(1.5.dp, layer.color)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                drawCircle(color = layer.color, radius = cx, center = Offset(cx, cx))
                                drawCircle(color = contentColorOnAccent(layer.color), radius = cx * 0.4f, center = Offset(cx, cx))
                            }
                        }
                        Column {
                            Text(layer.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = layer.color)
                            Text(layer.description, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                    }

                    // Template with example
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.imprintStageSurface,
                        border = BorderStroke(1.dp, layer.color.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("STRUKTUR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = layer.color)
                            Text(layer.template, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace), color = palette.textPrimary)
                            Text("BEISPIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = layer.color)
                            Text("„${layer.example}“", style = MaterialTheme.typography.bodyMedium.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontWeight = FontWeight.Medium), color = palette.textPrimary)
                        }
                    }

                    // Register switch note
                    if (currentLayer == layers.lastIndex) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.goldAccent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, palette.goldAccent)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("🔄", fontSize = 18.sp)
                                    Text("REGISTERWECHSEL MEISTERN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.goldAccent)
                                }
                                Text("F-Jugend: ‚Such das freie Tor!‘  ↔  Trainerteam: ‚Vororientierung im Halbraum optimieren‘", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                Text("Echte C1-Kompetenz = müheloses Umschalten zwischen beiden Welten", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Navigation
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (currentLayer > 0) {
                OutlinedButton(onClick = { currentLayer-- }) { Text("Zurück") }
            }
            if (currentLayer < totalLayers - 1) {
                androidx.compose.material3.Button(
                    onClick = { currentLayer++; onStepComplete(currentLayer) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = layer.color, contentColor = contentColorOnAccent(layer.color))
                ) { Text("Weiter") }
            } else {
                androidx.compose.material3.Button(
                    onClick = { onStepComplete(currentLayer) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = palette.tertiaryAccent, contentColor = contentColorOnAccent(palette.tertiaryAccent))
                ) { Text("Verstanden") }
            }
        }
    }
}

data class ArgumentLayer(
    val label: String,
    val template: String,
    val example: String,
    val description: String,
    val color: Color
)

object ArgumentLayerData {
    val layers = listOf(
        ArgumentLayer(
            label = "1 · THESE & DATENBASIS",
            template = "Aus der Grafik / den Daten geht hervor, dass …",
            example = "Aus der Messreihe geht hervor, dass die Abweichung nur kalt auftritt.",
            description = "Fundament: Objektive Daten, Messwerte, Fakten als Ausgangspunkt. Keine Meinung, harte Evidenz.",
            color = Color(0xFF1D3557)
        ),
        ArgumentLayer(
            label = "2 · KONZESSION",
            template = "Zwar lässt sich anführen, dass … / Einwände räumen ein: …",
            example = "Zwar stimmt die Simulation stationär, im Übergang kippt jedoch das Moment.",
            description = "Gegenargument anerkennen. Zeigt: Ich habe die Gegenposition verstanden. Baut Vertrauen und Glaubwürdigkeit auf.",
            color = Color(0xFF81C7BF)
        ),
        ArgumentLayer(
            label = "3 · REPLIK",
            template = "Dem ist jedoch entgegenzuhalten, dass … / Allerdings …",
            example = "Allerdings geht die Betriebssicherheit vor reiner Kostenoptimierung.",
            description = "Eigener Hauptpunkt nach der Konzession. Das ‚allerdings‘ leitet den gewichtigeren Punkt ein. Bleibt im Gedächtnis.",
            color = Color(0xFF457B9D)
        ),
        ArgumentLayer(
            label = "4 · SYNTHESE",
            template = "Abwägend lässt sich festhalten: … / Zusammenfassend …",
            example = "Abwägend lässt sich festhalten: Sicherheit priorisieren, Kosten sekundär optimieren.",
            description = "Auflösung: Beide Seiten gewichten, klare Empfehlung geben. Zeigt Entscheidungsfähigkeit und Führungskompetenz.",
            color = Color(0xFF2A9D8F)
        )
    )
}

// ============================================================
// 7. COLLOCATION NETWORK - Hub & Spoke
// ============================================================

@Composable
fun CollocationNetworkDiagram(
    coreNoun: String = "Kraft",
    collocations: List<Collocation> = CollocationData.kraftCollocations,
    pillarColor: Color,
    onStepComplete: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var currentCollocation by remember { mutableStateOf(0) }
    val totalCollocations = collocations.size

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("KOLLOKATIONS-NETZWERK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp), color = palette.textSecondary)

        // Network visualization
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension * 0.35f

                // Draw connections
                collocations.forEachIndexed { index, coll ->
                    val angle = (-PI / 2.0 + index * (2 * PI / collocations.size)).toFloat()
                    val endX = center.x + radius * cos(angle)
                    val endY = center.y + radius * sin(angle)

                    val isCurrent = index == currentCollocation
                    drawLine(
                        color = if (isCurrent) coll.color else palette.borderStroke.copy(alpha = 0.4f),
                        start = center,
                        end = Offset(endX, endY),
                        strokeWidth = if (isCurrent) 3.dp.toPx() else 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Peripheral node
                    drawCircle(
                        color = if (isCurrent) coll.color else palette.elevatedSurface,
                        radius = 26.dp.toPx(),
                        center = Offset(endX, endY)
                    )
                    drawCircle(
                        color = if (isCurrent) contentColorOnAccent(coll.color) else coll.color,
                        radius = 22.dp.toPx(),
                        center = Offset(endX, endY)
                    )

                    // Verb label on node - would need text drawing, skip for now
                }

                // Central noun
                drawCircle(color = palette.goldAccent, radius = 36.dp.toPx(), center = center)
                drawCircle(color = contentColorOnAccent(palette.goldAccent), radius = 30.dp.toPx(), center = center)
            }

            // Central label
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("KERN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = contentColorOnAccent(palette.goldAccent))
                Text(coreNoun.uppercase(), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = contentColorOnAccent(palette.goldAccent))
            }
        }

        // Current collocation detail
        val coll = collocations[currentCollocation]
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(300)) + slideInVertically(animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)) { it / 2 }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = coll.color.copy(alpha = 0.12f),
                border = BorderStroke(1.5.dp, coll.color)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(coll.verb, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = contentColorOnAccent(coll.color))
                        }
                        Column {
                            Text("${coll.verb} $coreNoun", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = coll.color)
                            Text(coll.meaning, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                    }

                    // Example
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.imprintStageSurface,
                        border = BorderStroke(1.dp, coll.color.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("BEISPIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = coll.color)
                            Text("„${coll.example}“", style = MaterialTheme.typography.bodyMedium.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontWeight = FontWeight.Medium), color = palette.textPrimary)
                            Text(coll.exampleGloss, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }

                    // Grammar note
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = pillarColor.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("GRAMMATIK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                            Text(coll.grammarNote, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        }
                    }
                }
            }
        }

        // Navigation
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (currentCollocation > 0) {
                OutlinedButton(onClick = { currentCollocation-- }) { Text("Zurück") }
            }
            if (currentCollocation < totalCollocations - 1) {
                androidx.compose.material3.Button(
                    onClick = { currentCollocation++; onStepComplete(currentCollocation) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = coll.color, contentColor = contentColorOnAccent(coll.color))
                ) { Text("Weiter") }
            } else {
                androidx.compose.material3.Button(
                    onClick = { onStepComplete(currentCollocation) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = palette.tertiaryAccent, contentColor = contentColorOnAccent(palette.tertiaryAccent))
                ) { Text("Verstanden") }
            }
        }
    }
}

data class Collocation(
    val verb: String,
    val meaning: String,
    val example: String,
    val exampleGloss: String,
    val grammarNote: String,
    val color: Color
)

object CollocationData {
    val kraftCollocations = listOf(
        Collocation(
            verb = "treten",
            meaning = "Beginn / Inkrafttreten",
            example = "Die neue Verordnung tritt am 1. Januar in Kraft.",
            exampleGloss = "The new regulation enters into force on Jan 1.",
            grammarNote = "in Kraft treten - untrennbar, Perfekt mit sein",
            color = Color(0xFF2A9D8F)
        ),
        Collocation(
            verb = "setzen",
            meaning = "Kausativ: in Gang bringen",
            example = "Wir setzen alle Hebel in Kraft, um den Termin zu halten.",
            exampleGloss = "We pull all levers to meet the deadline.",
            grammarNote = "etwas in Kraft setzen - transitiv, Akkusativobjekt",
            color = Color(0xFF457B9D)
        ),
        Collocation(
            verb = "kommen",
            meaning = "Anwendung finden",
            example = "Das neue Verfahren kommt ab sofort in Kraft.",
            exampleGloss = "The new procedure takes effect immediately.",
            grammarNote = "in Kraft kommen - intransitiv, Perfekt mit sein",
            color = Color(0xFF1D3557)
        ),
        Collocation(
            verb = "geraten",
            meaning = "Unter Druck / Einfluss kommen",
            example = "Das Projekt gerät durch die Lieferverzögerung in Kraft.",
            exampleGloss = "The project comes under pressure due to delivery delays.",
            grammarNote = "in Kraft geraten - reflexiv? Nein: geraten + in + Akk.",
            color = Color(0xFFB00020)
        )
    )
}

// ============================================================
// 8. TEKAMOLO PIPELINE - Adverbial Order
// ============================================================

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun TekamoloPipelineDiagram(
    exampleSentence: String = "Wir haben heute im Labor aufgrund der Messung präzise kalibriert",
    pillarColor: Color,
    onStepComplete: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var currentStage by remember { mutableStateOf(0) }
    val stages = TekamoloStageData.stages
    val totalStages = stages.size

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("TEKAMOLO - ADVERBIALE REIHENFOLGE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp), color = palette.textSecondary)

        // Pipeline flow
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            stages.forEachIndexed { index, stage ->
                val isCurrent = index == currentStage
                val isCompleted = index < currentStage

                Column(
                    modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Stage block
                    Surface(
                        modifier = Modifier
                            .width(72.dp)
                            .height(72.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        color = if (isCurrent) stage.color else if (isCompleted) stage.color.copy(alpha = 0.6f) else palette.elevatedSurface,
                        border = BorderStroke(
                            if (isCurrent) 2.dp else 1.dp,
                            if (isCurrent) stage.color else if (isCompleted) stage.color.copy(alpha = 0.6f) else palette.borderStroke
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(stage.code, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (isCurrent || isCompleted) contentColorOnAccent(stage.color) else palette.textSecondary)
                            Text(stage.question, style = MaterialTheme.typography.labelSmall, color = if (isCurrent || isCompleted) contentColorOnAccent(stage.color) else palette.textSecondary)
                        }
                    }

                    // Connection
                    if (index < stages.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .height(4.dp)
                                .background(if (isCompleted) stage.color.copy(alpha = 0.6f) else palette.borderStroke.copy(alpha = 0.4f))
                                .align(Alignment.CenterHorizontally)
                        ) { }
                    }
                }
            }
        }

        // Example sentence with highlighted stage
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = RoundedCornerShape(14.dp),
            color = palette.imprintStageSurface,
            border = BorderStroke(1.dp, palette.borderStroke)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("BEISPIELSATZ", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                Text(
                    text = "„$exampleSentence“",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )

                // Highlight current stage in sentence
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    stages.forEachIndexed { index, stage ->
                        val isCurrent = index == currentStage
                        val isCompleted = index < currentStage
                        val exampleWords = stage.exampleWords

                        Surface(
                            modifier = Modifier.weight(1f).height(40.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isCurrent) stage.color.copy(alpha = 0.2f) else if (isCompleted) stage.color.copy(alpha = 0.1f) else palette.elevatedSurface.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (isCurrent) stage.color else palette.borderStroke)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(stage.code, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (isCurrent) stage.color else palette.textSecondary)
                                Text(exampleWords, style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal), color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Current stage detail
        val stage = stages[currentStage]
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(300)) + slideInVertically(animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)) { it / 2 }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = stage.color.copy(alpha = 0.12f),
                border = BorderStroke(1.5.dp, stage.color)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(stage.code, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = contentColorOnAccent(stage.color))
                        }
                        Column {
                            Text("${stage.code} · ${stage.label}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = stage.color)
                            Text(stage.description, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                    }

                    // Examples
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stage.examples.forEach { example ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.imprintStageSurface,
                                border = BorderStroke(1.dp, stage.color.copy(alpha = 0.4f))
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(example, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                }
                            }
                        }
                    }

                    // Position rule
                    if (currentStage == stages.lastIndex) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = pillarColor.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("MERKREGEL: TE → KA → MO → LO", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                                Text("Temporal (Wann) → Kausal (Warum) → Modal (Wie) → Lokal (Wo)", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                Text("Im Mittelfeld gilt diese Reihenfolge strikt. Im Vorfeld darf EIN Element vor das Verb.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Navigation
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (currentStage > 0) {
                OutlinedButton(onClick = { currentStage-- }) { Text("Zurück") }
            }
            if (currentStage < totalStages - 1) {
                androidx.compose.material3.Button(
                    onClick = { currentStage++; onStepComplete(currentStage) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = stage.color, contentColor = contentColorOnAccent(stage.color))
                ) { Text("Weiter") }
            } else {
                androidx.compose.material3.Button(
                    onClick = { onStepComplete(currentStage) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = palette.tertiaryAccent, contentColor = contentColorOnAccent(palette.tertiaryAccent))
                ) { Text("Verstanden") }
            }
        }
    }
}

data class TekamoloStage(
    val code: String,
    val label: String,
    val question: String,
    val description: String,
    val examples: List<String>,
    val exampleWords: String,
    val color: Color
)

object TekamoloStageData {
    val stages = listOf(
        TekamoloStage(
            code = "TE",
            label = "Temporal",
            question = "Wann?",
            description = "Zeitangaben: heute, gestern, jetzt, später, damals, anschließend",
            examples = listOf("heute / gestern / jetzt / später / damals / anschließend / zuvor"),
            exampleWords = "heute",
            color = Color(0xFF457B9D)
        ),
        TekamoloStage(
            code = "KA",
            label = "Kausal",
            question = "Warum?",
            description = "Grund/Angabe: deshalb, daher, deswegen, infolgedessen, mangels",
            examples = listOf("deshalb / daher / deswegen / infolgedessen / mangels"),
            exampleWords = "aufgrund der Messung",
            color = Color(0xFFB00020)
        ),
        TekamoloStage(
            code = "MO",
            label = "Modal",
            question = "Wie?",
            description = "Art/Weise: schnell, sorgfältig, präzise, manuell, automatisch",
            examples = listOf("schnell / sorgfältig / präzise / manuell / automatisch / gerne"),
            exampleWords = "präzise",
            color = Color(0xFF81C7BF)
        ),
        TekamoloStage(
            code = "LO",
            label = "Lokal",
            question = "Wo?",
            description = "Ort/Richtung: hier, dort, drinnen, draußen, im Labor, nach Hause",
            examples = listOf("hier / dort / im Labor / in der Halle / nach oben / hinein"),
            exampleWords = "im Labor",
            color = Color(0xFF2A9D8F)
        )
    )
}