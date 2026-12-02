package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ds.DsKickerStyle
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.SpectralReadingFamily

/**
 * Heute cover (30 Nov 2026, Instinct, overhaul §4 HEUTE; UNVERIFIED until a
 * build installs): one full-bleed photograph, one serif headline, one action, restrained wordmark.
 * Photo: Neues Schloss, Stuttgart, dusk, by Julian Herzog, CC BY 4.0 (credit
 * line shown on the cover; record in res/raw/credits.md §1). Presentation
 * only: every string and callback comes from CoachHomeScreen.
 */
@Composable
internal fun HeuteCover(
    dateline: String,
    greeting: String,
    eyebrow: String,
    headline: String,
    standfirst: String?,
    actionLabel: String,
    onAction: () -> Unit,
    // The day's key phrase, quoted on the stage like the exam-stage hero does.
    phrase: ExamStagePhrase? = null,
    minutesToday: Int,
    goalMinutes: Int,
    onOpenProfile: () -> Unit,
    onOpenCoach: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val obsidian = palette.imprintStageBg
    val ivory = palette.imprintStageText
    val muted = palette.imprintStageSubtext
    val brass = palette.goldAccent
    Box(
        modifier = modifier
            .bleedWidth(18.dp)
            .heightIn(min = 700.dp)
            .clip(RoundedCornerShape(0.dp))
            .background(obsidian)
    ) {
        Image(
            painter = painterResource(R.drawable.photo_heute_stuttgart),
            contentDescription = "Neues Schloss in Stuttgart in der Dämmerung",
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to obsidian.copy(alpha = 0.62f),
                        0.28f to Color.Transparent,
                        0.52f to obsidian.copy(alpha = 0.55f),
                        1f to obsidian.copy(alpha = 0.97f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 30.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "sonare",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = SpectralReadingFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.4).sp
                    ),
                    color = ivory
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "LANGUAGES FOR REAL LIFE",
                    style = DsKickerStyle,
                    color = ivory.copy(alpha = 0.72f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderAction("COACH", onOpenCoach, ivory, muted)
                HeaderAction("PROFIL", onOpenProfile, ivory, muted)
            }
            Text(
                text = dateline.uppercase(),
                style = DsKickerStyle,
                color = ivory.copy(alpha = 0.84f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(112.dp))
            // 1 Dec 2026 (owner refs): the ref's "Not:" list starts with the
            // "Good morning" greeting line. The kicker is now the issue's own
            // line (module + exam section), not a salutation.
            Text(
                text = eyebrow.uppercase(),
                style = DsKickerStyle,
                color = brass,
                maxLines = 2
            )
            Text(
                text = headline,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = SpectralReadingFamily,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 48.sp
                ),
                color = ivory,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
            if (!standfirst.isNullOrBlank()) {
                // Editorial deck (1 Dec 2026, owner refs): the standfirst is
                // the issue's deck — serif, calm measure, not UI body text.
                Text(
                    text = standfirst,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = SpectralReadingFamily,
                        lineHeight = 26.sp
                    ),
                    color = ivory.copy(alpha = 0.86f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(320.dp)
                )
            }
            if (phrase != null) {
                // The phrase is a quotation on the stage, not a card: a brass
                // margin rule, the German line in the reading serif, the
                // meaning beneath in the quiet stone.
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(38.dp)
                            .background(brass.copy(alpha = 0.85f))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Schlüsselphrase",
                            style = DsKickerStyle,
                            color = muted
                        )
                        Text(
                            text = phrase.german,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = SpectralReadingFamily,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Medium
                            ),
                            color = brass,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!phrase.meaning.isNullOrBlank()) {
                            Text(
                                text = phrase.meaning,
                                style = MaterialTheme.typography.bodySmall,
                                color = muted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(brass)
                    .clickable(role = Role.Button, onClick = onAction)
                    .testTag("start_session_btn")
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = obsidian,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(text = "→", style = MaterialTheme.typography.titleLarge, color = obsidian)
            }
            // 1 Dec 2026 (owner refs): no stat line on the cover — the opening
            // screen is a prepared issue, not a dashboard; goal progress lives
            // in Fortschritt. The photo credit stays (licensing requirement).
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Foto: Julian Herzog · CC BY 4.0",
                    style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                    color = muted.copy(alpha = 0.8f)
                )
            }
        }
    }
}

/** Lets a child ignore its parent's horizontal padding (full-bleed). */
internal fun Modifier.bleedWidth(pad: Dp): Modifier = this.layout { measurable, constraints ->
    val extra = pad.roundToPx() * 2
    val wide = constraints.copy(
        minWidth = constraints.maxWidth + extra,
        maxWidth = constraints.maxWidth + extra
    )
    val p = measurable.measure(wide)
    layout(constraints.maxWidth, p.height) { p.place(-pad.roundToPx(), 0) }
}


@Composable
private fun HeaderAction(
    label: String,
    onClick: () -> Unit,
    textColor: Color,
    muted: Color
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(textColor.copy(alpha = 0.08f))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("heute_action_${label.lowercase()}")
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = DsKickerStyle,
            color = textColor.copy(alpha = 0.88f)
        )
        Spacer(Modifier.width(6.dp))
        Text("↗", color = muted.copy(alpha = 0.9f), style = MaterialTheme.typography.labelLarge)
    }
}
