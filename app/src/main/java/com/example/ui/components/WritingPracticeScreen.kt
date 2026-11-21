package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.WritingFeedbackCategory
import com.example.domain.model.WritingOriginalValidity
import com.example.domain.model.WritingPromptSpec
import com.example.domain.model.WritingTransformation
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

/**
 * Goethe Writing Practice Screen (Schreiben T1/T2)
 * Uses the existing WritingDiagnostic engine for structural feedback
 */

@Composable
fun WritingPracticeScreen(
    prompt: WritingPromptSpec,
    onDiagnose: (String) -> WritingDiagnosticResult,
    onComplete: (WritingDiagnosticResult) -> Unit,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    val palette = LocalVibePalette.current
    var userText by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<WritingDiagnosticResult?>(null) }
    var showUpgraded by remember { mutableStateOf(false) }
    var currentPhase by remember { mutableStateOf(0) } // 0=writing, 1=result
    val wordCount = userText.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }.size
    val minWords = prompt.minWords

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("writing_practice_screen"),
        shape = RoundedCornerShape(22.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.2.dp, palette.primaryAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertially, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.primaryAccent.copy(alpha = 0.20f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "GOETHE ${prompt.goethePart.toUpperCase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryAccent
                        )
                        Text(
                            text = "${prompt.topic} · ${prompt.contextTrack.titleDe}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.imprintStageSubtext
                        )
                    }
                }
                // Word count badge
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = (if (wordCount >= minWords) palette.tertiaryAccent else palette.warningRed).copy(alpha = 0.15f),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "$wordCount / $minWords Wörter",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (wordCount >= minWords) palette.tertiaryAccent else palette.warningRed,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            // Prompt Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.imprintStageSurface,
                border = BorderStroke(1.dp, palette.borderStroke.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "AUFGABE (${prompt.goethePart})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.imprintStageSubtext
                    )
                    Text(
                        text = prompt.promptDe,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.imprintStageText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column {
                            Text(text = "Mindestlänge", style = MaterialTheme.typography.labelSmall, color = palette.imprintStageSubtext)
                            Text(text = "$minWords Wörter", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                        }
                        Column {
                            Text(text = "Register", style = MaterialTheme.typography.labelSmall, color = palette.imprintStageSubtext)
                            Text(text = prompt.requiredRegister, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Text(
                        text = "PFLICHT-KOLLOKATIONEN (mind. 4 einbauen):",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.imprintStageSubtext
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        prompt.targetCollocations.forEach { coll ->
                            val used = userText.contains(coll.replace("…", ""), ignoreCase = true)
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = coll,
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = androidx.compose.ui.text.style.FontStyle.Italic),
                                    color = if (used) palette.tertiaryAccent else palette.imprintStageText
                                )
                                Icon(
                                    imageVector = if (used) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (used) palette.tertiaryAccent else palette.imprintStageSubtext,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "FALLEN (vermeiden – B2-Niveau):",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.warningRed
                    )
                    Text(
                        text = prompt.trapCollocations.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = androidx.compose.ui.text.style.FontStyle.Italic),
                        color = palette.warningRed
                    )
                }
            }

            when (currentPhase) {
                0 -> {
                    // Writing Phase
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = userText,
                            onValueChange = { userText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .padding(12.dp),
                            label = { Text("Ihr Text hier schreiben…", style = MaterialTheme.typography.bodyMedium, color = palette.imprintStageSubtext) },
                            singleLine = false,
                            maxLines = 30,
                            keyboardOptions = androidx.compose.ui.text.input.KeyboardOptions.Default.copy(
                                imeAction = androidx.compose.ui.text.input.ImeAction.Done
                            ),
                            colors = androidx.compose.material3.TextFieldDefaults.outlinedTextFieldColors(
                                containerColor = palette.imprintStageSurface,
                                focusedBorderColor = palette.primaryAccent,
                                unfocusedBorderColor = palette.borderStroke,
                                labelTextColor = palette.imprintStageSubtext,
                                cursorColor = palette.primaryAccent
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (wordCount >= minWords) {
                                        val diagnosis = onDiagnose(userText)
                                        result = diagnosis
                                        currentPhase = 1
                                    }
                                },
                                enabled = wordCount >= minWords,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (wordCount >= minWords) palette.primaryAccent else palette.borderStroke.copy(alpha = 0.5f),
                                    contentColor = if (wordCount >= minWords) contentColorOnAccent(palette.primaryAccent) else palette.imprintStageSubtext
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(56.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = if (wordCount >= minWords) contentColorOnAccent(palette.primaryAccent) else palette.imprintStageSubtext, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "DIAGNOSE STARTEN", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (wordCount >= minWords) contentColorOnAccent(palette.primaryAccent) else palette.imprintStageSubtext)
                                }
                            }

                            Button(
                                onClick = { userText = prompt.modelResponse },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.secondaryAccent.copy(alpha = 0.2f),
                                    contentColor = palette.secondaryAccent
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(56.dp).padding(horizontal = 12.dp)
                            ) {
                                Text(text = "MUSTER LADEN", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.secondaryAccent)
                            }
                        }

                        if (wordCount < minWords) {
                            Text(
                                text = "Mindestlänge ($minWords Wörter) noch nicht erreicht – weiter schreiben.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.warningRed
                            )
                        }
                    }
                }
                1 -> {
                    // Result Phase
                    result?.let { res ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Score Card
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = (if (res.c1Score >= 70) palette.tertiaryAccent else palette.warningRed).copy(alpha = 0.12f),
                                border = BorderStroke(1.2.dp, if (res.c1Score >= 70) palette.tertiaryAccent else palette.warningRed)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "GOETHE ${prompt.goethePart.toUpperCase()} – C1-SCORE: ${res.c1Score}/100",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (res.c1Score >= 70) palette.tertiaryAccent else palette.warningRed
                                        )
                                        Text(
                                            text = "Niveau: ${res.estimatedLevel}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (res.c1Score >= 70) palette.tertiaryAccent else palette.warningRed
                                        )
                                    }

                                    // Dimension scores
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        res.dimensionScores.forEach { (dim, score) ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = (if (score >= 70) palette.tertiaryAccent else palette.warningRed).copy(alpha = 0.15f),
                                                modifier = Modifier.weight(1f).padding(vertical = 8.dp, horizontal = 4.dp)
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(text = dim, style = MaterialTheme.typography.labelSmall, color = palette.imprintStageSubtext)
                                                    Text(text = "$score", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = if (score >= 70) palette.tertiaryAccent else palette.warningRed)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Feedback
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.imprintStageSurface,
                                border = BorderStroke(1.dp, palette.borderStroke.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(text = "DIAGNOSE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageSubtext)
                                    Text(text = res.diagnosticFeedback, style = MaterialTheme.typography.bodyMedium, color = palette.imprintStageText)
                                    if (res.detectedArchetypes.isNotEmpty()) {
                                        Text(text = "Schwächen: ${res.detectedArchetypes.joinToString(", ")}", style = MaterialTheme.typography.bodySmall.copy(fontStyle = androidx.compose.ui.text.style.FontStyle.Italic), color = palette.warningRed)
                                    }
                                }
                            }

                            // Transformations (Original → Upgraded)
                            if (res.transformations.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = palette.imprintStageSurface,
                                    border = BorderStroke(1.dp, palette.borderStroke.copy(alpha = 0.45f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = "OPTIMIERUNGEN (Klick zum Kopieren)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageSubtext)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { showUpgraded = !showUpgraded },
                                                    colors = ButtonDefaults.buttonColors(containerColor = palette.secondaryAccent.copy(alpha = 0.2f), contentColor = palette.secondaryAccent),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.height(32.dp).padding(horizontal = 8.dp)
                                                ) {
                                                    Text(text = if (showUpgraded) "ORIGINAL" else "OPTIMIERT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.secondaryAccent)
                                                }
                                            }
                                        )
                                        AnimatedVisibility(visible = !showUpgraded) {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                res.transformations.forEach { trans ->
                                                    TransformationCard(transformation = trans, palette = palette)
                                                }
                                            }
                                        }
                                        AnimatedVisibility(visible = showUpgraded) {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                // Show full upgraded text
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = palette.tertiaryAccent.copy(alpha = 0.1f),
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                                ) {
                                                    Column(modifier = Modifier.padding(12.dp)) {
                                                        Text(text = "C1-OPTIMIERTE VOLLVERSION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.tertiaryAccent)
                                                        Text(text = res.upgradedText, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = androidx.compose.ui.text.style.FontStyle.Italic), color = palette.imprintStageText)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Collocation Check
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.imprintStageSurface,
                                border = BorderStroke(1.dp, palette.borderStroke.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(text = "KOLLOKATIONS-CHECK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageSubtext)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        prompt.targetCollocations.forEach { coll ->
                                            val used = userText.contains(coll.replace("…", ""), ignoreCase = true)
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(text = coll, style = MaterialTheme.typography.bodySmall.copy(fontStyle = androidx.compose.ui.text.style.FontStyle.Italic), color = if (used) palette.tertiaryAccent else palette.imprintStageText)
                                                Icon(
                                                    imageVector = if (used) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    contentDescription = null,
                                                    tint = if (used) palette.tertiaryAccent else palette.imprintStageSubtext,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    // Trap check
                                    if (prompt.trapCollocations.any { userText.contains(it, ignoreCase = true) }) {
                                        Text(text = "⚠ B2-Fallen erkannt – vermeiden Sie diese im nächsten Versuch.", style = MaterialTheme.typography.bodySmall.copy(fontStyle = androidx.compose.ui.text.style.FontStyle.Italic), color = palette.warningRed)
                                    }
                                }
                            }

                            // Action Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = {
                                        currentPhase = 0
                                        result = null
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.borderStroke.copy(alpha = 0.2f),
                                        contentColor = palette.imprintStageText
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(text = "NEU SCHREIBEN", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                                }

                                Button(
                                    onClick = { onComplete(res) },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(text = "ABGESCHLOSSEN →", color = contentColorOnAccent(palette.primaryAccent), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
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
private fun TransformationCard(
    transformation: WritingTransformation,
    palette: com.example.ui.theme.VibePalette
) {
    val categoryColor = when (transformation.category) {
        WritingFeedbackCategory.ERROR -> palette.warningRed
        WritingFeedbackCategory.IMPROVEMENT -> palette.secondaryAccent
        WritingFeedbackCategory.STRENGTH -> palette.tertiaryAccent
    }

    val validityIcon = when (transformation.originalValidity) {
        WritingOriginalValidity.VALID -> Icons.Rounded.CheckCircle
        WritingOriginalValidity.INCORRECT -> Icons.Rounded.ErrorOutline
        WritingOriginalValidity.UNCERTAIN -> Icons.Rounded.HelpOutline
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = categoryColor.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = validityIcon, contentDescription = null, tint = categoryColor, modifier = Modifier.size(16.dp))
                    Text(text = transformation.ruleTag, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = categoryColor)
                    Text(text = transformation.category.name, style = MaterialTheme.typography.labelSmall, color = palette.imprintStageSubtext)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Original", style = MaterialTheme.typography.labelSmall, color = palette.imprintStageSubtext)
                    Text(text = transformation.originalPhrase, style = MaterialTheme.typography.bodyMedium, color = if (transformation.originalValidity == WritingOriginalValidity.INCORRECT) palette.warningRed else palette.imprintStageText)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Optimiert", style = MaterialTheme.typography.labelSmall, color = palette.tertiaryAccent)
                    Text(text = transformation.upgradedPhrase, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontStyle = androidx.compose.ui.text.style.FontStyle.Italic), color = palette.tertiaryAccent)
                }
            }
            Text(text = transformation.explanation, style = MaterialTheme.typography.bodySmall, color = palette.imprintStageSubtext)
        }
    }
}