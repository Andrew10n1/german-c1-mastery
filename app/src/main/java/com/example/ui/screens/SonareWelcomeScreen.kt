package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightGrain
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPhoto
import com.example.ui.ds.daylightHero
import com.example.ui.ds.daylightSerif

/**
 * One-time Sonare introduction ("Tageslicht", 2 Dec 2026, Instinct; UNCOMPILED, not
 * emulator-verified). No questionnaire, level selection or setup wall: the learner enters the
 * live Heute experience with one action. Same copy, tags and behaviour as before; the
 * presentation moved to the Daylight system (graded photo, Bodoni word, Instrument Serif lines,
 * caps label, Ivory pill button).
 */
@Composable
fun SonareWelcomeScreen(
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ivory = DaylightColors.Ivory
    Box(modifier = modifier.fillMaxSize().background(DaylightColors.Night)) {
        DaylightPhoto(
            imageRes = R.drawable.photo_heute_stuttgart,
            wash = listOf(0f to Color(0xFF6A3A8A), 1f to Color(0xFFFF9A5C)),
            scrim = listOf(
                0f to Color.Black.copy(alpha = 0.55f),
                0.45f to Color(0xFF14081C).copy(alpha = 0.40f),
                1f to Color(0xFF05030A).copy(alpha = 0.88f)
            ),
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 26.dp, vertical = 34.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_mark_section),
                    contentDescription = "Sonare Klangzeichen",
                    modifier = Modifier.size(42.dp)
                )
                Text(
                    text = "sonare",
                    style = daylightHero(56.sp),
                    color = ivory
                )
            }
            Text(
                text = "LANGUAGES FOR REAL LIFE",
                style = DaylightLabel,
                color = ivory.copy(alpha = 0.85f)
            )
            Text(
                text = "Eine Sprache.\nEine neue Welt.",
                style = daylightSerif(30.sp, italic = true),
                color = ivory
            )
            Text(
                text = "Entdecke Geschichten, Kultur und echte Stimmen. Lerne Deutsch nicht nur zu verstehen, sondern im Leben zu verwenden.",
                style = daylightSerif(18.sp, lineHeightEm = 1.25f),
                color = ivory.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(DaylightColors.Cream)
                    .clickable(role = Role.Button, onClick = onStart)
                    .testTag("sonare_welcome_start"),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "Sonare öffnen →", style = DaylightLabel, color = DaylightColors.Ink)
            }
            Text(
                text = "EIN SCHRITT GENÜGT. DEIN LERNWEG ENTWICKELT SICH MIT DIR.",
                style = DaylightLabel,
                color = ivory.copy(alpha = 0.7f)
            )
            Text(
                text = "FOTO: JULIAN HERZOG · CC BY 4.0",
                style = DaylightLabel.copy(fontSize = 9.sp, letterSpacing = 1.2.sp),
                color = ivory.copy(alpha = 0.55f)
            )
        }
        DaylightGrain(modifier = Modifier.matchParentSize())
    }
}
