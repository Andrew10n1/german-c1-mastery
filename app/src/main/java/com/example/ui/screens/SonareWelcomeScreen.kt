package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsKickerStyle
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.SpectralReadingFamily

/**
 * One-time Sonare introduction. No questionnaire, level selection or setup wall:
 * the learner enters the live Heute experience with one action. It can be skipped
 * immediately and never changes curriculum, placement or existing learner data.
 */
@Composable
fun SonareWelcomeScreen(
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasBg)
    ) {
        Image(
            painter = painterResource(R.drawable.photo_heute_stuttgart),
            contentDescription = "Stuttgart in der Abenddämmerung",
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to palette.imprintStageBg.copy(alpha = 0.42f),
                        0.38f to palette.imprintStageBg.copy(alpha = 0.36f),
                        0.68f to palette.imprintStageBg.copy(alpha = 0.86f),
                        1f to palette.imprintStageBg
                    )
                )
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
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = SpectralReadingFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.imprintStageText
                )
            }
            Text(
                text = "LANGUAGES FOR REAL LIFE",
                style = DsKickerStyle,
                color = palette.primaryAccent
            )
            Text(
                text = "Eine Sprache.\nEine neue Welt.",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = SpectralReadingFamily,
                    fontWeight = FontWeight.Medium,
                    lineHeight = MaterialTheme.typography.displaySmall.lineHeight * 1.02f
                ),
                color = palette.imprintStageText
            )
            Text(
                text = "Entdecke Geschichten, Kultur und echte Stimmen. Lerne Deutsch nicht nur zu verstehen, sondern im Leben zu verwenden.",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.imprintStageSubtext
            )
            Spacer(Modifier.height(8.dp))
            DsGlowButton(
                text = "Sonare öffnen",
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
                testTag = "sonare_welcome_start"
            )
            Text(
                text = "Ein Schritt genügt. Dein Lernweg entwickelt sich mit dir.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.imprintStageSubtext
            )
        }
    }
}
