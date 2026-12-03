package com.example.ui.screens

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightButtonText
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightGrain
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPhoto
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.DaylightSunArc
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightHero
import com.example.ui.ds.daylightSerif

/**
 * Heute empty queue, redesigned 3 Dec 2026 (owner decision, relayed; the old
 * state "looks very bad"). A premium, immersive first impression in the same
 * language as the normal Heute cover: the Hamburg city photo, the sun arc,
 * the giant serif "Heute", one violet pill CTA as the single primary action.
 * Existing photos only (none added or changed), Palette B violet, du-form
 * short copy, no mascot, no cards-in-cards, no gold/amber/orange, no outline
 * ghost buttons.
 *
 * Variant A won the owner's pick (3 Dec 2026): hero + one CTA. The
 * three-step-strip variant B is dropped.
 *
 * UNCOMPILED (Instinct): no local build on this machine; CI is the gate.
 */
@Composable
internal fun HeuteEmptyHero(
    headline: String,
    onExplore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ivory = DaylightColors.Ivory
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    // Same scaling rule as the normal cover: at 320dp a fixed 148sp "Heute"
    // clipped; scale the masthead with the viewport.
    val heroSize = with(density) {
        minOf(148.dp, (config.screenWidthDp * 0.375f).dp).toSp()
    }
    // Viewport-capped height (same rule as the normal cover).
    val heroHeight = with(config) { minOf(775.dp, screenHeightDp.dp * 0.96f) }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .bleedWidth(18.dp)
                .height(heroHeight)
                .background(PaletteB.BgBase)
        ) {
            // Same photo + wash + scrim as the normal Heute cover (existing
            // Hamburg Speicherstadt photo; the drawn skyline stays the cover's
            // own fallback and is not repeated here).
            DaylightPhoto(
                imageRes = DaylightPlaces.hamburg,
                focusY = 0.55f,
                wash = listOf(
                    0f to PaletteB.BgTop,
                    0.5f to Color.Transparent,
                    1f to Color.Transparent
                ),
                scrim = listOf(
                    0f to PaletteB.BgBase.copy(alpha = 0.55f),
                    0.35f to PaletteB.BgBase.copy(alpha = 0.15f),
                    0.60f to PaletteB.BgBase.copy(alpha = 0.70f),
                    0.85f to PaletteB.BgBase,
                    1f to PaletteB.BgBase
                ),
                modifier = Modifier.matchParentSize()
            )
            Text(
                text = "Heute",
                style = daylightHero(heroSize),
                color = ivory,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.offset(x = 16.dp, y = 78.dp)
            )
            DaylightSunArc(modifier = Modifier.offset(y = 250.dp), litSteps = 0)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 18.dp, bottom = 24.dp)
            ) {
                Text(
                    text = "HAMBURG · SPEICHERSTADT",
                    style = DaylightLabel,
                    color = ivory.copy(alpha = 0.8f),
                    maxLines = 1
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = headline.ifBlank { "Dein Deutsch. Eine Stufe höher." },
                    style = daylightSerif(28.sp),
                    color = ivory,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                // The approved calm line (3 Dec 2026), du-form, no character.
                Text(
                    text = "Such dir aus, womit du heute beginnst.",
                    style = daylightSerif(17.sp, italic = true),
                    color = ivory.copy(alpha = 0.92f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(18.dp))
                // The single primary action: the same violet pill as the
                // normal Heute cover (Palette B violet, InkOnLight label,
                // wraps to two lines at 320dp instead of overflowing).
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(PaletteB.AccentVioletLight)
                        .clickable(role = Role.Button, onClick = onExplore)
                        .testTag("start_session_btn")
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Jetzt entdecken",
                        style = DaylightButtonText,
                        color = PaletteB.InkOnLight,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            DaylightGrain(modifier = Modifier.matchParentSize())
        }
    }
}
