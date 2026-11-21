package com.example.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R

/**
 * Preview-only reading faces for Owner's type comparison (his verdict:
 * Playfair doesn't land in long-form). NOT production tokens — the audit
 * agent renders the reader with these swapped in, Owner picks one, and
 * only then does the winning face move into Type.kt (audit owns tokens).
 */
val LoraPreviewFamily = FontFamily(
    Font(R.font.lora_regular, FontWeight.Normal),
    Font(R.font.lora_medium, FontWeight.Medium),
    Font(R.font.lora_semibold, FontWeight.SemiBold)
)

val SpectralPreviewFamily = FontFamily(
    Font(R.font.spectral_regular, FontWeight.Normal),
    Font(R.font.spectral_medium, FontWeight.Medium),
    Font(R.font.spectral_semibold, FontWeight.SemiBold)
)

/** Same metrics as DsArticleTitle, different face — type is the only variable. */
fun previewArticleTitle(family: FontFamily): TextStyle =
    DsArticleTitle.copy(fontFamily = family)

/** Same metrics as DsReadingBody, different face. */
fun previewReadingBody(family: FontFamily): TextStyle =
    DsReadingBody.copy(fontFamily = family)
