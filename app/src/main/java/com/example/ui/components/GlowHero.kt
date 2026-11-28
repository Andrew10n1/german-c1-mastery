package com.example.ui.components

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette

@Composable
fun GlowHero(
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    gradientColors: List<androidx.compose.ui.graphics.Color> = emptyList(),
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvasBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(palette.ambientGlow, palette.canvasBg)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(palette.heroDrawableRes),
                    // Decorative brand art (the same EQ graphic everywhere):
                    // the title and subtitle below carry the meaning, so the
                    // image stays undescribed. (28 Nov 2026, completion run,
                    // worker A — kept null deliberately, not a gap.)
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(palette.heroTintTop, palette.heroTintBottom)
                            )
                        )
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onPrimary,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primaryAccent,
                    contentColor = palette.onPrimaryAccent
                )
            ) {
                Text(text = primaryLabel)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GlowHeroPreview() {
    GermanC1Theme {
        GlowHero(
            title = "Build your C1 momentum",
            subtitle = "A focused step, tailored to your learning path.",
            primaryLabel = "Start learning",
            onPrimary = {}
        )
    }
}
