package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle

/** Only independently published guidance; protected source prose is never bundled. */
@Composable
internal fun PublishedGrammarGuide(id: String, onOpenUrl: (String) -> Unit) {
    when (id) {
        "adjektivendungen" -> {
            Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                Image(
                    painter = painterResource(R.drawable.grammar_adjective_declension_cc0),
                    contentDescription = "Adjektivdeklinationen. Übersicht nach Kasus, Genus, Numerus und Artikel.",
                    modifier = Modifier.width(600.dp).testTag("official_grammar_adjective_chart"),
                )
            }
            GrammarExampleCredit(
                source = "Adjektivdeklinationen · Wikimedia Commons", author = "Yomomo", licence = "CC0 1.0",
                sourceUrl = "https://commons.wikimedia.org/wiki/File:Adjektivdeklinationen.png",
                licenceUrl = "https://creativecommons.org/publicdomain/zero/1.0/",
                tag = "official_grammar_adjective_guide_credit", onOpenUrl = onOpenUrl,
            )
        }
        "grossschreibung" -> {
            InsightNote("Amtliches Regelwerk · Rat für deutsche Rechtschreibung · IDS grammis",
                modifier = Modifier.testTag("official_grammar_capitalization_guide_credit"))
            AppButton("§ 55: Substantive", { onOpenUrl("https://grammis.ids-mannheim.de/rechtschreibung/6193") },
                style = AppButtonStyle.Tertiary, fullWidth = false, tag = "official_grammar_capitalization_55")
            AppButton("§ 57: Substantivierungen", { onOpenUrl("https://grammis.ids-mannheim.de/rechtschreibung/6194") },
                style = AppButtonStyle.Tertiary, fullWidth = false, tag = "official_grammar_capitalization_57")
        }
    }
}
