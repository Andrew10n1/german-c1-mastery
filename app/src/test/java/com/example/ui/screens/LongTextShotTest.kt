package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeSkill
import com.example.domain.registerladder.RegisterLadder
import com.example.domain.reviewforecast.ReviewForecastEngine
import com.example.domain.weeklyletter.WeeklyLetterComposer
import com.example.domain.weeklyletter.WeeklyLetterContext
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.domain.wordsightings.WordSighting

/**
 * Long-text render fixtures at 390x844 (3 Dec 2026, Instinct): every text below is longer than
 * the old maxLines/take(n) limits, so a silent clip shows up in the PNG.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class LongTextShotTest : BeatShotTestBase() {

    @Test
    fun wortSichtungenLong() {
        val sightings = listOf(
            WordSighting(
                lemma = "Wettbewerbsfähigkeitsstärkungsgesetz",
                matchedForm = "Wettbewerbsfähigkeit",
                sentence = "Die Bundesregierung will die Wettbewerbsfähigkeit der mittelständischen Unternehmen im ländlichen Raum nachhaltig stärken, obwohl die Opposition bezweifelt, dass die geplanten Maßnahmen vor der nächsten Wahl überhaupt noch greifen können und ob die Finanzierung gesichert ist.",
                source = "Süddeutsche Zeitung Magazin der Wochenendausgabe",
                title = "Warum die Reform des Arbeitsmarktes trotz aller Warnungen der Wirtschaftsverbände dennoch kommen wird",
                feedItemId = "a1",
                publishedEpochSec = 1_764_000_000L,
            ),
        )
        compose.setContent { GermanC1Theme { WortSichtungenScreen(sightings = sightings, onBack = {}) } }
        shot("text_wort_sichtungen")
    }

    @Test
    fun fehlerJournalLong() {
        val records = ErrorJournalEngine.record(
            emptyList(),
            MistakeObservation(
                MistakeCategory.GENDER_ARTICLE, MistakeSkill.WRITING,
                "Ich habe gestern bei dem langen Gespräch mit meiner Kollegin die falsche Präposition verwendet",
                "Ich habe gestern im langen Gespräch mit meiner Kollegin die richtige Präposition verwendet",
                "Kontext", 1_000L,
            ),
        )
        compose.setContent {
            GermanC1Theme {
                FehlerJournalScreen(
                    digest = ErrorJournalEngine.digest(records, 2_000L),
                    stats = ErrorJournalEngine.stats(records),
                    onBack = {},
                )
            }
        }
        shot("text_fehler_journal")
    }

    @Test
    fun exploreFeedCardLong() {
        val resource = GermanLearningResource(
            id = "long", 
            title = "Wie die Bundesregierung versucht, die schleppende Digitalisierung der Verwaltung doch noch vor dem Ende der Legislaturperiode zu beschleunigen",
            sourceName = "Deutschlandfunk Kultur · Hintergrund und Analyse der Woche",
            url = "https://example.de/long",
            format = GermanResourceFormat.ARTICLE,
            summaryDe = "Eine ausführliche Zusammenfassung, die deutlich länger ist als zwei oder drei Zeilen und deshalb vollständig umbrechen muss.",
            publishedAt = null,
            relatedSkills = emptySet(),
            accessNoteDe = "Frei zugänglich.",
            preferOriginal = false,
        )
        compose.setContent {
            GermanC1Theme {
                ExploreFeedCard(resource = resource, hero = null, saved = false, onOpen = {}, onToggleSave = {})
            }
        }
        shot("text_explore_feed_card")
    }

    @Test
    fun registerLeiter() {
        compose.setContent { GermanC1Theme { RegisterLeiterScreen(onBack = {}) } }
        shot("text_register_leiter")
    }

    @Test
    fun werkzeuge() {
        compose.setContent {
            GermanC1Theme {
                androidx.compose.foundation.layout.Column(modifier = androidx.compose.ui.Modifier.padding(16.dp)) {
                    FortschrittWerkzeugeCard(onOpenTool = {})
                }
            }
        }
        shot("text_werkzeuge")
    }
}
