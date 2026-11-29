package com.example.ui.components.visuallearning

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DsShape
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.LocalVibePalette

/**
 * Vetted morpheme table for [WordFormation] (worker B, completion run).
 *
 * Derivation: generated from app/src/main/assets/c1_collocations_bank.json
 * (SHA eff6fc50, 750 entries) by derive-morphemes.py — every word below is
 * a content-word token of a bank expression. The split parts are morphemes,
 * not standalone words: bound stems and affixes (klär, abstimm, -keit,
 * -heit, ent-, …) do not occur as standalone words in the bank — 122 of
 * 333 parts are unattested as whole tokens in bank expressions and
 * examples, and 37 of 333 anywhere in the repo corpus (automated content
 * checks, 28 Nov 2026; the data itself is sound — only this sentence
 * overstated it). 178 candidates were
 * generated; 24 were rejected by hand (see the vetting record in the
 * worker manifest): comparative/declined-adjective inflection shown as
 * derivation (akuter, erheblicher, …), declined participles (anerkannter,
 * …), past-tense stems (belegte, besetzt), plural forms with a wrong
 * split (anforderungen, erkenntnisse, veränderungen), opaque splits
 * (beifällig, betrug) and dichter (comparative in its bank context
 * “dichter Verkehr”). 154 splits remain.
 *
 * No morpheme gloss is stored: the repo carries no morpheme meanings, so
 * [Morpheme.meaningDe] is always null and the UI says so honestly.
 * Shared words are computed at runtime from this same table (words
 * sharing one morpheme), never guessed. Words absent from this table
 * get no chips — the honest empty state, not an invented split.
 *
 * All keys are lowercase; the provider restores the caller's capitalisation
 * on the first morpheme so the reassembly guard in [WordFormation] stays
 * exact (join == word).
 */
internal val VETTED_MORPHEME_SPLITS: Map<String, List<Pair<String, MorphemeKind>>> = mapOf(
    "abbauen" to listOf("ab" to MorphemeKind.PREFIX, "bauen" to MorphemeKind.ROOT),
    "abgeben" to listOf("ab" to MorphemeKind.PREFIX, "geben" to MorphemeKind.ROOT),
    "abhalten" to listOf("ab" to MorphemeKind.PREFIX, "halten" to MorphemeKind.ROOT),
    "abkommen" to listOf("ab" to MorphemeKind.PREFIX, "kommen" to MorphemeKind.ROOT),
    "ablegen" to listOf("ab" to MorphemeKind.PREFIX, "legen" to MorphemeKind.ROOT),
    "abmachung" to listOf("ab" to MorphemeKind.PREFIX, "mach" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "abschließen" to listOf("ab" to MorphemeKind.PREFIX, "schließen" to MorphemeKind.ROOT),
    "abstand" to listOf("ab" to MorphemeKind.PREFIX, "stand" to MorphemeKind.ROOT),
    "abstimmung" to listOf("abstimm" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "abweichen" to listOf("ab" to MorphemeKind.PREFIX, "weichen" to MorphemeKind.ROOT),
    "alternativlos" to listOf("alternativ" to MorphemeKind.ROOT, "los" to MorphemeKind.SUFFIX),
    "anfrage" to listOf("an" to MorphemeKind.PREFIX, "frage" to MorphemeKind.ROOT),
    "anführen" to listOf("an" to MorphemeKind.PREFIX, "führen" to MorphemeKind.ROOT),
    "anhörung" to listOf("an" to MorphemeKind.PREFIX, "hör" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "anmelden" to listOf("an" to MorphemeKind.PREFIX, "melden" to MorphemeKind.ROOT),
    "ansprechen" to listOf("an" to MorphemeKind.PREFIX, "sprechen" to MorphemeKind.ROOT),
    "anstellen" to listOf("an" to MorphemeKind.PREFIX, "stellen" to MorphemeKind.ROOT),
    "anstellung" to listOf("an" to MorphemeKind.PREFIX, "stell" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "anstoßen" to listOf("an" to MorphemeKind.PREFIX, "stoßen" to MorphemeKind.ROOT),
    "antragen" to listOf("an" to MorphemeKind.PREFIX, "tragen" to MorphemeKind.ROOT),
    "antreten" to listOf("an" to MorphemeKind.PREFIX, "treten" to MorphemeKind.ROOT),
    "anwendung" to listOf("an" to MorphemeKind.PREFIX, "wend" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "anzeigen" to listOf("an" to MorphemeKind.PREFIX, "zeigen" to MorphemeKind.ROOT),
    "anziehen" to listOf("an" to MorphemeKind.PREFIX, "ziehen" to MorphemeKind.ROOT),
    "aufbauen" to listOf("auf" to MorphemeKind.PREFIX, "bauen" to MorphemeKind.ROOT),
    "aufbringen" to listOf("auf" to MorphemeKind.PREFIX, "bringen" to MorphemeKind.ROOT),
    "aufführung" to listOf("auf" to MorphemeKind.PREFIX, "führ" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "aufgenommen" to listOf("auf" to MorphemeKind.PREFIX, "genommen" to MorphemeKind.ROOT),
    "aufklären" to listOf("auf" to MorphemeKind.PREFIX, "klären" to MorphemeKind.ROOT),
    "aufklärung" to listOf("auf" to MorphemeKind.PREFIX, "klär" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "auflage" to listOf("auf" to MorphemeKind.PREFIX, "lage" to MorphemeKind.ROOT),
    "aufmerksamkeit" to listOf("aufmerksam" to MorphemeKind.ROOT, "keit" to MorphemeKind.SUFFIX),
    "aufnehmen" to listOf("auf" to MorphemeKind.PREFIX, "nehmen" to MorphemeKind.ROOT),
    "aufstellen" to listOf("auf" to MorphemeKind.PREFIX, "stellen" to MorphemeKind.ROOT),
    "aufzeigen" to listOf("auf" to MorphemeKind.PREFIX, "zeigen" to MorphemeKind.ROOT),
    "aussicht" to listOf("aus" to MorphemeKind.PREFIX, "sicht" to MorphemeKind.ROOT),
    "aussprechen" to listOf("aus" to MorphemeKind.PREFIX, "sprechen" to MorphemeKind.ROOT),
    "ausstellen" to listOf("aus" to MorphemeKind.PREFIX, "stellen" to MorphemeKind.ROOT),
    "ausstellung" to listOf("aus" to MorphemeKind.PREFIX, "stell" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "austauschen" to listOf("aus" to MorphemeKind.PREFIX, "tauschen" to MorphemeKind.ROOT),
    "ausweisen" to listOf("aus" to MorphemeKind.PREFIX, "weisen" to MorphemeKind.ROOT),
    "ausüben" to listOf("aus" to MorphemeKind.PREFIX, "üben" to MorphemeKind.ROOT),
    "beantragen" to listOf("be" to MorphemeKind.PREFIX, "antragen" to MorphemeKind.ROOT),
    "bedenken" to listOf("be" to MorphemeKind.PREFIX, "denken" to MorphemeKind.ROOT),
    "befragung" to listOf("be" to MorphemeKind.PREFIX, "frag" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "begründung" to listOf("be" to MorphemeKind.PREFIX, "gründ" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "beheimatung" to listOf("be" to MorphemeKind.PREFIX, "heimat" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "beifall" to listOf("bei" to MorphemeKind.PREFIX, "fall" to MorphemeKind.ROOT),
    "beitragen" to listOf("bei" to MorphemeKind.PREFIX, "tragen" to MorphemeKind.ROOT),
    "belegen" to listOf("be" to MorphemeKind.PREFIX, "legen" to MorphemeKind.ROOT),
    "beobachtung" to listOf("beobacht" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "beratung" to listOf("be" to MorphemeKind.PREFIX, "rat" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "beschaffen" to listOf("be" to MorphemeKind.PREFIX, "schaffen" to MorphemeKind.ROOT),
    "beschließen" to listOf("be" to MorphemeKind.PREFIX, "schließen" to MorphemeKind.ROOT),
    "besetzung" to listOf("be" to MorphemeKind.PREFIX, "setz" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "besichtigung" to listOf("besichtig" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "bestehen" to listOf("be" to MorphemeKind.PREFIX, "stehen" to MorphemeKind.ROOT),
    "beziehen" to listOf("be" to MorphemeKind.PREFIX, "ziehen" to MorphemeKind.ROOT),
    "durchführen" to listOf("durch" to MorphemeKind.PREFIX, "führen" to MorphemeKind.ROOT),
    "durchsetzen" to listOf("durch" to MorphemeKind.PREFIX, "setzen" to MorphemeKind.ROOT),
    "eindruck" to listOf("ein" to MorphemeKind.PREFIX, "druck" to MorphemeKind.ROOT),
    "einfluss" to listOf("ein" to MorphemeKind.PREFIX, "fluss" to MorphemeKind.ROOT),
    "eingehen" to listOf("ein" to MorphemeKind.PREFIX, "gehen" to MorphemeKind.ROOT),
    "einhalten" to listOf("ein" to MorphemeKind.PREFIX, "halten" to MorphemeKind.ROOT),
    "einigkeit" to listOf("einig" to MorphemeKind.ROOT, "keit" to MorphemeKind.SUFFIX),
    "einigung" to listOf("einig" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "einlegen" to listOf("ein" to MorphemeKind.PREFIX, "legen" to MorphemeKind.ROOT),
    "einmünden" to listOf("ein" to MorphemeKind.PREFIX, "münden" to MorphemeKind.ROOT),
    "einreichen" to listOf("ein" to MorphemeKind.PREFIX, "reichen" to MorphemeKind.ROOT),
    "einsetzen" to listOf("ein" to MorphemeKind.PREFIX, "setzen" to MorphemeKind.ROOT),
    "einstellen" to listOf("ein" to MorphemeKind.PREFIX, "stellen" to MorphemeKind.ROOT),
    "entlassen" to listOf("ent" to MorphemeKind.PREFIX, "lassen" to MorphemeKind.ROOT),
    "entlasten" to listOf("ent" to MorphemeKind.PREFIX, "lasten" to MorphemeKind.ROOT),
    "entlastung" to listOf("ent" to MorphemeKind.PREFIX, "last" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "entstehen" to listOf("ent" to MorphemeKind.PREFIX, "stehen" to MorphemeKind.ROOT),
    "erbringen" to listOf("er" to MorphemeKind.PREFIX, "bringen" to MorphemeKind.ROOT),
    "erhalten" to listOf("er" to MorphemeKind.PREFIX, "halten" to MorphemeKind.ROOT),
    "erheblich" to listOf("erheb" to MorphemeKind.ROOT, "lich" to MorphemeKind.SUFFIX),
    "erklären" to listOf("er" to MorphemeKind.PREFIX, "klären" to MorphemeKind.ROOT),
    "erklärung" to listOf("er" to MorphemeKind.PREFIX, "klär" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "erlangen" to listOf("er" to MorphemeKind.PREFIX, "langen" to MorphemeKind.ROOT),
    "erlernen" to listOf("er" to MorphemeKind.PREFIX, "lernen" to MorphemeKind.ROOT),
    "erschließen" to listOf("er" to MorphemeKind.PREFIX, "schließen" to MorphemeKind.ROOT),
    "erstellen" to listOf("er" to MorphemeKind.PREFIX, "stellen" to MorphemeKind.ROOT),
    "fehler" to listOf("fehl" to MorphemeKind.ROOT, "er" to MorphemeKind.SUFFIX),
    "forschung" to listOf("forsch" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "fortschritt" to listOf("fort" to MorphemeKind.PREFIX, "schritt" to MorphemeKind.ROOT),
    "fortsetzen" to listOf("fort" to MorphemeKind.PREFIX, "setzen" to MorphemeKind.ROOT),
    "gelangen" to listOf("ge" to MorphemeKind.PREFIX, "langen" to MorphemeKind.ROOT),
    "genesung" to listOf("genes" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "gerichtlich" to listOf("gericht" to MorphemeKind.ROOT, "lich" to MorphemeKind.SUFFIX),
    "gültigkeit" to listOf("gültig" to MorphemeKind.ROOT, "keit" to MorphemeKind.SUFFIX),
    "herstellen" to listOf("her" to MorphemeKind.PREFIX, "stellen" to MorphemeKind.ROOT),
    "hinsicht" to listOf("hin" to MorphemeKind.PREFIX, "sicht" to MorphemeKind.ROOT),
    "hinterfragen" to listOf("hinter" to MorphemeKind.PREFIX, "fragen" to MorphemeKind.ROOT),
    "hinterlegen" to listOf("hinter" to MorphemeKind.PREFIX, "legen" to MorphemeKind.ROOT),
    "hinweisen" to listOf("hin" to MorphemeKind.PREFIX, "weisen" to MorphemeKind.ROOT),
    "lostreten" to listOf("los" to MorphemeKind.PREFIX, "treten" to MorphemeKind.ROOT),
    "mitarbeiten" to listOf("mit" to MorphemeKind.PREFIX, "arbeiten" to MorphemeKind.ROOT),
    "mitwirken" to listOf("mit" to MorphemeKind.PREFIX, "wirken" to MorphemeKind.ROOT),
    "nachfrage" to listOf("nach" to MorphemeKind.PREFIX, "frage" to MorphemeKind.ROOT),
    "nachhaltig" to listOf("nach" to MorphemeKind.PREFIX, "halt" to MorphemeKind.ROOT, "ig" to MorphemeKind.SUFFIX),
    "nachweislich" to listOf("nach" to MorphemeKind.PREFIX, "weis" to MorphemeKind.ROOT, "lich" to MorphemeKind.SUFFIX),
    "prüfung" to listOf("prüf" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "schuldig" to listOf("schuld" to MorphemeKind.ROOT, "ig" to MorphemeKind.SUFFIX),
    "sicherheit" to listOf("sicher" to MorphemeKind.ROOT, "heit" to MorphemeKind.SUFFIX),
    "sichtbar" to listOf("sicht" to MorphemeKind.ROOT, "bar" to MorphemeKind.SUFFIX),
    "stellung" to listOf("stell" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "umfrage" to listOf("um" to MorphemeKind.PREFIX, "frage" to MorphemeKind.ROOT),
    "umgehen" to listOf("um" to MorphemeKind.PREFIX, "gehen" to MorphemeKind.ROOT),
    "ummeldung" to listOf("um" to MorphemeKind.PREFIX, "meld" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "umsetzen" to listOf("um" to MorphemeKind.PREFIX, "setzen" to MorphemeKind.ROOT),
    "umziehen" to listOf("um" to MorphemeKind.PREFIX, "ziehen" to MorphemeKind.ROOT),
    "unternehmen" to listOf("unter" to MorphemeKind.PREFIX, "nehmen" to MorphemeKind.ROOT),
    "unterstützung" to listOf("unter" to MorphemeKind.PREFIX, "stütz" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "untersuchung" to listOf("untersuch" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "verantwortung" to listOf("verantwort" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "verbreitung" to listOf("ver" to MorphemeKind.PREFIX, "breit" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "vereinbarung" to listOf("vereinbar" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "verfassen" to listOf("ver" to MorphemeKind.PREFIX, "fassen" to MorphemeKind.ROOT),
    "verfilmung" to listOf("ver" to MorphemeKind.PREFIX, "film" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "verfolgen" to listOf("ver" to MorphemeKind.PREFIX, "folgen" to MorphemeKind.ROOT),
    "verfügung" to listOf("verfüg" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "vergeben" to listOf("ver" to MorphemeKind.PREFIX, "geben" to MorphemeKind.ROOT),
    "verhalten" to listOf("ver" to MorphemeKind.PREFIX, "halten" to MorphemeKind.ROOT),
    "vernetzung" to listOf("ver" to MorphemeKind.PREFIX, "netz" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "verschaffen" to listOf("ver" to MorphemeKind.PREFIX, "schaffen" to MorphemeKind.ROOT),
    "verteilung" to listOf("ver" to MorphemeKind.PREFIX, "teil" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "vertreten" to listOf("ver" to MorphemeKind.PREFIX, "treten" to MorphemeKind.ROOT),
    "verüben" to listOf("ver" to MorphemeKind.PREFIX, "üben" to MorphemeKind.ROOT),
    "vorfeld" to listOf("vor" to MorphemeKind.PREFIX, "feld" to MorphemeKind.ROOT),
    "vorlegen" to listOf("vor" to MorphemeKind.PREFIX, "legen" to MorphemeKind.ROOT),
    "vornehmen" to listOf("vor" to MorphemeKind.PREFIX, "nehmen" to MorphemeKind.ROOT),
    "vorsorge" to listOf("vor" to MorphemeKind.PREFIX, "sorge" to MorphemeKind.ROOT),
    "vorsorglich" to listOf("vor" to MorphemeKind.PREFIX, "sorg" to MorphemeKind.ROOT, "lich" to MorphemeKind.SUFFIX),
    "vorteil" to listOf("vor" to MorphemeKind.PREFIX, "teil" to MorphemeKind.ROOT),
    "widerstand" to listOf("wider" to MorphemeKind.PREFIX, "stand" to MorphemeKind.ROOT),
    "wiedereinsetzung" to listOf("wieder" to MorphemeKind.PREFIX, "einsetz" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "wirksam" to listOf("wirk" to MorphemeKind.ROOT, "sam" to MorphemeKind.SUFFIX),
    "wirksamkeit" to listOf("wirksam" to MorphemeKind.ROOT, "keit" to MorphemeKind.SUFFIX),
    "wirkung" to listOf("wirk" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "zufolge" to listOf("zu" to MorphemeKind.PREFIX, "folge" to MorphemeKind.ROOT),
    "zulassen" to listOf("zu" to MorphemeKind.PREFIX, "lassen" to MorphemeKind.ROOT),
    "zurücklassen" to listOf("zurück" to MorphemeKind.PREFIX, "lassen" to MorphemeKind.ROOT),
    "zurückweisen" to listOf("zurück" to MorphemeKind.PREFIX, "weisen" to MorphemeKind.ROOT),
    "zurückziehen" to listOf("zurück" to MorphemeKind.PREFIX, "ziehen" to MorphemeKind.ROOT),
    "zusammenarbeit" to listOf("zusammen" to MorphemeKind.PREFIX, "arbeit" to MorphemeKind.ROOT),
    "zustand" to listOf("zu" to MorphemeKind.PREFIX, "stand" to MorphemeKind.ROOT),
    "zustellen" to listOf("zu" to MorphemeKind.PREFIX, "stellen" to MorphemeKind.ROOT),
    "zustellung" to listOf("zu" to MorphemeKind.PREFIX, "stell" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "zustimmung" to listOf("zustimm" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
    "übernehmen" to listOf("über" to MorphemeKind.PREFIX, "nehmen" to MorphemeKind.ROOT),
    "überprüfen" to listOf("über" to MorphemeKind.PREFIX, "prüfen" to MorphemeKind.ROOT),
    "überweisen" to listOf("über" to MorphemeKind.PREFIX, "weisen" to MorphemeKind.ROOT),
)

/** Display form of a vetted word as attested in the bank (nouns capitalised). */
internal val VETTED_WORD_DISPLAY: Map<String, String> = mapOf(
    "abbauen" to "abbauen",
    "abgeben" to "abgeben",
    "abhalten" to "abhalten",
    "abkommen" to "Abkommen",
    "ablegen" to "ablegen",
    "abmachung" to "Abmachung",
    "abschließen" to "abschließen",
    "abstand" to "Abstand",
    "abstimmung" to "Abstimmung",
    "abweichen" to "abweichen",
    "alternativlos" to "alternativlos",
    "anfrage" to "Anfrage",
    "anführen" to "anführen",
    "anhörung" to "Anhörung",
    "anmelden" to "anmelden",
    "ansprechen" to "ansprechen",
    "anstellen" to "anstellen",
    "anstellung" to "Anstellung",
    "anstoßen" to "anstoßen",
    "antragen" to "antragen",
    "antreten" to "antreten",
    "anwendung" to "Anwendung",
    "anzeigen" to "anzeigen",
    "anziehen" to "anziehen",
    "aufbauen" to "aufbauen",
    "aufbringen" to "aufbringen",
    "aufführung" to "Aufführung",
    "aufgenommen" to "aufgenommen",
    "aufklären" to "aufklären",
    "aufklärung" to "Aufklärung",
    "auflage" to "Auflage",
    "aufmerksamkeit" to "Aufmerksamkeit",
    "aufnehmen" to "aufnehmen",
    "aufstellen" to "aufstellen",
    "aufzeigen" to "aufzeigen",
    "aussicht" to "Aussicht",
    "aussprechen" to "aussprechen",
    "ausstellen" to "ausstellen",
    "ausstellung" to "Ausstellung",
    "austauschen" to "austauschen",
    "ausweisen" to "ausweisen",
    "ausüben" to "ausüben",
    "beantragen" to "beantragen",
    "bedenken" to "Bedenken",
    "befragung" to "Befragung",
    "begründung" to "Begründung",
    "beheimatung" to "Beheimatung",
    "beifall" to "Beifall",
    "beitragen" to "beitragen",
    "belegen" to "belegen",
    "beobachtung" to "Beobachtung",
    "beratung" to "Beratung",
    "beschaffen" to "beschaffen",
    "beschließen" to "beschließen",
    "besetzung" to "Besetzung",
    "besichtigung" to "Besichtigung",
    "bestehen" to "bestehen",
    "beziehen" to "beziehen",
    "durchführen" to "durchführen",
    "durchsetzen" to "durchsetzen",
    "eindruck" to "Eindruck",
    "einfluss" to "Einfluss",
    "eingehen" to "eingehen",
    "einhalten" to "einhalten",
    "einigkeit" to "Einigkeit",
    "einigung" to "Einigung",
    "einlegen" to "einlegen",
    "einmünden" to "einmünden",
    "einreichen" to "einreichen",
    "einsetzen" to "einsetzen",
    "einstellen" to "einstellen",
    "entlassen" to "entlassen",
    "entlasten" to "entlasten",
    "entlastung" to "Entlastung",
    "entstehen" to "entstehen",
    "erbringen" to "erbringen",
    "erhalten" to "erhalten",
    "erheblich" to "erheblich",
    "erklären" to "erklären",
    "erklärung" to "Erklärung",
    "erlangen" to "erlangen",
    "erlernen" to "erlernen",
    "erschließen" to "erschließen",
    "erstellen" to "erstellen",
    "fehler" to "Fehler",
    "forschung" to "Forschung",
    "fortschritt" to "Fortschritt",
    "fortsetzen" to "fortsetzen",
    "gelangen" to "gelangen",
    "genesung" to "Genesung",
    "gerichtlich" to "gerichtlich",
    "gültigkeit" to "Gültigkeit",
    "herstellen" to "herstellen",
    "hinsicht" to "Hinsicht",
    "hinterfragen" to "hinterfragen",
    "hinterlegen" to "hinterlegen",
    "hinweisen" to "hinweisen",
    "lostreten" to "lostreten",
    "mitarbeiten" to "mitarbeiten",
    "mitwirken" to "mitwirken",
    "nachfrage" to "Nachfrage",
    "nachhaltig" to "nachhaltig",
    "nachweislich" to "nachweislich",
    "prüfung" to "Prüfung",
    "schuldig" to "schuldig",
    "sicherheit" to "Sicherheit",
    "sichtbar" to "sichtbar",
    "stellung" to "Stellung",
    "umfrage" to "Umfrage",
    "umgehen" to "umgehen",
    "ummeldung" to "Ummeldung",
    "umsetzen" to "umsetzen",
    "umziehen" to "umziehen",
    "unternehmen" to "unternehmen",
    "unterstützung" to "Unterstützung",
    "untersuchung" to "Untersuchung",
    "verantwortung" to "Verantwortung",
    "verbreitung" to "Verbreitung",
    "vereinbarung" to "Vereinbarung",
    "verfassen" to "verfassen",
    "verfilmung" to "Verfilmung",
    "verfolgen" to "verfolgen",
    "verfügung" to "Verfügung",
    "vergeben" to "vergeben",
    "verhalten" to "Verhalten",
    "vernetzung" to "Vernetzung",
    "verschaffen" to "verschaffen",
    "verteilung" to "Verteilung",
    "vertreten" to "vertreten",
    "verüben" to "verüben",
    "vorfeld" to "Vorfeld",
    "vorlegen" to "vorlegen",
    "vornehmen" to "vornehmen",
    "vorsorge" to "Vorsorge",
    "vorsorglich" to "vorsorglich",
    "vorteil" to "Vorteil",
    "widerstand" to "Widerstand",
    "wiedereinsetzung" to "Wiedereinsetzung",
    "wirksam" to "wirksam",
    "wirksamkeit" to "Wirksamkeit",
    "wirkung" to "Wirkung",
    "zufolge" to "zufolge",
    "zulassen" to "zulassen",
    "zurücklassen" to "zurücklassen",
    "zurückweisen" to "zurückweisen",
    "zurückziehen" to "zurückziehen",
    "zusammenarbeit" to "Zusammenarbeit",
    "zustand" to "Zustand",
    "zustellen" to "zustellen",
    "zustellung" to "Zustellung",
    "zustimmung" to "Zustimmung",
    "übernehmen" to "übernehmen",
    "überprüfen" to "überprüfen",
    "überweisen" to "überweisen",
)


// ---------------------------------------------------------------------------
// Wortbildung builder (directive §3.3, worker W3) — prefixes, stems and
// suffixes as combinable parts. The learner assembles a word from its
// morphemes and sees its meaning compose: each part keeps its kind label
// and the real words sharing it, and the assembled word is verified
// against the vetted split (reassembly guard — see
// [decompositionIsComplete]). Nothing is invented: parts come only from
// [WordFormationData] (via [wordFormationFor], the vetted table) plus
// optional caller-supplied distractors; morpheme meanings are not in the
// repo, so none are shown (the detail says so honestly, as in
// [WordFormation]). The pool order is the caller's: shuffle once at the
// call site (remembered) for a real task — the builder checks both the
// choice AND the order of the parts.
// ---------------------------------------------------------------------------

/**
 * Interactive word builder: tap morpheme chips into slots in the correct
 * order. "Prüfen" is enabled only when every slot is filled. A wrong
 * check marks the first differing part (text AND border AND icon, never
 * colour alone) and leaves the order editable for a retry; a right check
 * shows the composition — each part with its kind and the words sharing
 * it — and the reassembly guard result.
 *
 * State survives rotation/process death like [SentenceBuilder] (plain
 * String saveable payloads keyed by the word). A word with no vetted
 * split renders the honest empty state, not a guess.
 *
 * Test tags: `word_formation_builder`,
 * `word_formation_builder_pool_<index>`,
 * `word_formation_builder_slot_<index>`,
 * `word_formation_builder_check`, `word_formation_builder_reset`,
 * `word_formation_builder_feedback`, `word_formation_builder_complete`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordFormationBuilder(
    data: WordFormationData,
    modifier: Modifier = Modifier,
    distractors: List<Morpheme> = emptyList(),
    onSolved: () -> Unit = {}
) {
    val palette = LocalVibePalette.current
    val parts = remember(data.word, distractors) { data.morphemes + distractors }

    var selectedCsv by rememberSaveable(data.word) { mutableStateOf("") }
    var checked by rememberSaveable(data.word) { mutableStateOf(false) }
    var completed by rememberSaveable(data.word) { mutableStateOf(false) }
    var attempts by rememberSaveable(data.word) { mutableStateOf(0) }

    val selected: List<Int> = selectedCsv
        .split(",")
        .mapNotNull { it.toIntOrNull() }
        .filter { it in parts.indices }
    val remaining: List<Int> = parts.indices.filter { it !in selected }
    val targetCount = data.morphemes.size
    val isFull = selected.size == targetCount
    val assembled = selected.joinToString("") { parts[it].text }
    // Correct only when the chosen parts, in order, ARE the vetted split.
    val selectedTexts = selected.map { parts[it].text }
    val targetTexts = data.morphemes.map { it.text }
    val firstWrongSlot: Int? = if (!checked) null else selectedTexts
        .mapIndexed { slot, text -> if (targetTexts.getOrNull(slot) != text) slot else null }
        .firstOrNull { it != null }

    fun setSelected(next: List<Int>) {
        selectedCsv = next.joinToString(",")
        if (checked) checked = false
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("word_formation_builder")
            .semantics { contentDescription = "Wortbaukasten: Baue „${data.word}“ aus seinen Bausteinen" },
        shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
        color = palette.cardSurface,
        border = BorderStroke(
            1.dp,
            if (completed) palette.tertiaryAccent else palette.borderStroke
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "WORTBILDUNG · BAUKASTEN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
            Text(text = "Baue das Wort aus seinen Bausteinen", style = DsArticleTitle, color = palette.textPrimary)
            Text(
                text = "Zielwort: ${data.word}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )

            if (data.morphemes.isEmpty()) {
                Text(
                    text = "Keine Wortbildung hinterlegt — für dieses Wort gibt es keinen Baukasten.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.testTag("word_formation_builder_empty")
                )
                return@Column
            }

            // --- Assembled word, large serif centrepiece. ---
            Text(
                text = if (assembled.isEmpty()) "· · ·" else assembled,
                style = DsArticleTitle,
                color = if (completed) palette.tertiaryAccent else palette.textPrimary,
                modifier = Modifier.testTag("word_formation_builder_assembled")
            )
            Text(
                text = "Zusammengesetzt: ${selected.size} von $targetCount Bausteinen",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textSecondary
            )

            // --- Slots: the parts in assembly order. ---
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                selected.forEachIndexed { slot, partIndex ->
                    val part = parts[partIndex]
                    val wrong = firstWrongSlot == slot
                    Surface(
                        onClick = { if (!completed) setSelected(selected - partIndex) },
                        enabled = !completed,
                        modifier = Modifier
                            .testTag("word_formation_builder_slot_$slot")
                            .semantics {
                                contentDescription = "Baustein ${slot + 1} von $targetCount: ${part.text}, ${part.kind.labelDe}" +
                                    if (checked && wrong) ", falsch an dieser Stelle" else ""
                                role = Role.Button
                            },
                        shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                        color = palette.elevatedSurface,
                        border = BorderStroke(
                            if (checked && wrong) 1.5.dp else 1.dp,
                            when {
                                checked && wrong -> palette.warningRed
                                checked -> palette.tertiaryAccent
                                else -> palette.primaryAccent
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = part.text, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
                            Text(text = part.kind.labelDe, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            if (checked && wrong) {
                                Text(text = "✕", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.warningRed)
                            }
                        }
                    }
                }
                repeat(targetCount - selected.size) {
                    Surface(
                        shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, palette.borderStroke)
                    ) {
                        Text(
                            text = "· · ·",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // --- Pool: available parts. ---
            Text(
                text = "Bausteine",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textSecondary
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                remaining.forEach { partIndex ->
                    val part = parts[partIndex]
                    Surface(
                        onClick = { if (!completed && selected.size < targetCount) setSelected(selected + partIndex) },
                        enabled = !completed && selected.size < targetCount,
                        modifier = Modifier
                            .testTag("word_formation_builder_pool_$partIndex")
                            .semantics {
                                contentDescription = "Baustein ${part.text}, ${part.kind.labelDe}. Antippen, um ihn einzusetzen."
                                role = Role.Button
                            },
                        shape = DsShape.pill,
                        color = palette.primaryAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = part.text, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
                            Text(text = part.kind.labelDe, style = MaterialTheme.typography.labelSmall, color = palette.primaryAccent)
                        }
                    }
                }
                if (remaining.isEmpty() && !completed) {
                    Text(
                        text = "Alle Bausteine eingesetzt — jetzt prüfen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }

            // --- Actions. ---
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        if (!isFull) return@Button
                        attempts += 1
                        checked = true
                        if (selectedTexts == targetTexts) {
                            completed = true
                            onSolved()
                        }
                    },
                    enabled = isFull && !completed,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryAccent,
                        contentColor = palette.onPrimaryAccent,
                        disabledContainerColor = palette.elevatedSurface,
                        disabledContentColor = palette.textSecondary
                    ),
                    modifier = Modifier
                        .testTag("word_formation_builder_check")
                        .semantics {
                            contentDescription = "Prüfen: Reihenfolge der Bausteine kontrollieren"
                            stateDescription = if (isFull) "bereit" else "erst alle Bausteine einsetzen"
                        }
                ) {
                    Text("Prüfen", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = {
                        selectedCsv = ""
                        checked = false
                        completed = false
                    },
                    modifier = Modifier
                        .testTag("word_formation_builder_reset")
                        .semantics { contentDescription = "Zurücksetzen: Baukasten leeren und neu beginnen" }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.size(4.dp))
                    Text("Zurücksetzen", style = MaterialTheme.typography.labelLarge)
                }
                if (attempts > 0) {
                    Text(
                        text = "Versuch $attempts",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            // --- Feedback: the first differing part, named. ---
            if (checked && !completed) {
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                    color = palette.warningRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .testTag("word_formation_builder_feedback")
                            .semantics { liveRegion = LiveRegionMode.Assertive },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Falsch",
                            tint = palette.warningRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (firstWrongSlot != null) {
                                "Nicht ganz — der Baustein an Position ${firstWrongSlot + 1} („${selectedTexts[firstWrongSlot]}“) " +
                                    "gehört hier nicht hin. Richtig wäre „${targetTexts[firstWrongSlot]}“. " +
                                    "Tippe ihn an, um ihn zurückzulegen."
                            } else {
                                "Nicht ganz — prüfe die Reihenfolge der Bausteine."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            // --- Completion: the meaning composes from the parts. ---
            if (completed) {
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                    color = palette.tertiaryAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.5.dp, palette.tertiaryAccent)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .testTag("word_formation_builder_complete")
                            .semantics {
                                liveRegion = LiveRegionMode.Assertive
                                contentDescription = "Geschafft! Zusammengesetztes Wort: ${data.word}"
                            },
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Richtig",
                                tint = palette.tertiaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Geschafft — das Wort setzt sich so zusammen:",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                        }
                        data.morphemes.forEach { morpheme ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "„${morpheme.text}“ · ${morpheme.kind.labelDe}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                                if (morpheme.sharedWords.isEmpty()) {
                                    Text(
                                        text = "Keine weiteren Wörter mit diesem Baustein hinterlegt.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                } else {
                                    Text(
                                        text = "Weitere Wörter: ${morpheme.sharedWords.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Bedeutungen der einzelnen Bausteine sind im Repo nicht hinterlegt — die Zusammensetzung zeigt, woraus das Wort gebaut ist, nicht was jeder Teil bedeutet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}
