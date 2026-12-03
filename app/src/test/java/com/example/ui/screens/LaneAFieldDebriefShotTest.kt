package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.data.resource.FieldErrorFeedback
import com.example.data.resource.FieldScenario
import com.example.data.resource.PersonalisationProfile
import com.example.domain.engine.CoachDebriefEngine
import com.example.domain.engine.CoachObservation
import com.example.domain.model.C1SkillDomain
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lane A personalisation proof (3 Dec 2026, Instinct): the debrief built by
 * CoachDebriefEngine with a selected field mix visibly names that field's
 * vocabulary (correction example, C1 alternatives, next-focus scenario), while
 * an empty profile renders the neutral debrief. Bank texts are verbatim items
 * from c1_field_error_feedback.json / c1_field_scenarios.json (Lane O).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h2600dp-xxhdpi")
class LaneAFieldDebriefShotTest : RealContentBase() {

    private val autoError = FieldErrorFeedback(
        id = "fe_auto_01",
        fieldId = "ENGINEERING_AUTOMOTIVE",
        pillarId = "P1",
        archetypeId = "REGISTER_COLLOCATION",
        skillDomain = "WRITING",
        contextSnippet = "Abstimmungsmail an das Projektteam nach einer Messreihe",
        situationDe = "Abstimmungsmail an das Projektteam nach einer Messreihe",
        typicalErrorDe = "Die Werte sind schlecht geworden, wir müssen da was machen.",
        correctedDe = "Die Messwerte haben sich gegenüber der Referenzserie deutlich verschlechtert; wir sollten die Ursache vor dem nächsten Lauf eingrenzen.",
        explanationDe = "Auf C1-Niveau ersetzen Sie die vage Bewertung („schlecht geworden“) durch eine präzise Abweichungsbeschreibung.",
        c1AlternativesDe = listOf(
            "Gegenüber der Referenzserie zeigen die Messwerte eine deutliche Verschlechterung, deren Ursache wir vor dem nächsten Lauf eingrenzen sollten.",
            "Die aktuelle Messreihe fällt signifikant hinter die Referenz zurück; ich schlage vor, die Ursachenanalyse noch vor dem Folgelauf anzusetzen."
        ),
        tags = setOf("ENGINEERING_AUTOMOTIVE", "Technologie")
    )

    private val coachError = FieldErrorFeedback(
        id = "fe_fball_01",
        fieldId = "FOOTBALL_COACHING",
        typicalErrorDe = "Jungs, das erste Halbzeit war schlecht, jetzt müssen wir mehr kämpfen.",
        correctedDe = "Jungs, wir liegen 0:2 zurück, weil wir zweimal den Ball im eigenen Aufbau verloren haben; das korrigieren wir jetzt.",
        explanationDe = "Auf C1-Niveau benennen Sie in der Ansprache die konkrete Ursache (Ballverluste im Aufbau) statt einer allgemeinen Kampfansage.",
        c1AlternativesDe = listOf(
            "Das 0:2 ist die Folge zweier Ballverluste im eigenen Aufbau, nicht des Spielverlaufs.",
            "Zwei vermeidbare Ballverluste haben uns diesen Rückstand eingebrockt."
        ),
        tags = setOf("FOOTBALL_COACHING", "Sport")
    )

    private val lawError = FieldErrorFeedback(
        id = "fe_law_01",
        fieldId = "LAW",
        typicalErrorDe = "Ohne Vertrag sieht es schlecht aus, da kann man wahrscheinlich nichts machen.",
        correctedDe = "Der fehlende schriftliche Vertrag erschwert die Beweisführung, macht Ihre Ansprüche aber nicht aussichtslos.",
        explanationDe = "Auf C1-Niveau benennen Sie die Schwäche der Beweislage und zugleich die verbleibenden Beweismittel.",
        c1AlternativesDe = listOf(
            "Ein schriftlicher Vertrag fehlt, doch Ansprüche lassen sich auch aus dem Schriftverkehr, aus Rechnungen und aus Zeugenaussagen beweisen.",
            "Die Beweislage ist lückenhaft, aber nicht hoffnungslos."
        ),
        tags = setOf("LAW", "Gesellschaft")
    )

    private val itError = FieldErrorFeedback(
        id = "fe_it_01",
        fieldId = "IT_SOFTWARE",
        typicalErrorDe = "Der Kollege hat die Migration falsch gemacht, deshalb war die Seite down.",
        correctedDe = "Ausgelöst wurde der Ausfall durch eine Migration ohne Probelauf; dass er möglich war, liegt an unseren Prozessen.",
        explanationDe = "Auf C1-Niveau trennen Sie Auslöser und Rahmenbedingungen und leiten Maßnahmen aus dem systemischen Teil ab.",
        c1AlternativesDe = listOf(
            "Der Auslöser war eine Migration ohne Probelauf, die Ursache liegt tiefer: Unsere Prozesse ließen einen Produktivschritt ohne Sicherung zu.",
            "Ein Mensch hat einen Fehler gemacht, ein System hat ihn durchgelassen."
        ),
        tags = setOf("IT_SOFTWARE", "Technologie")
    )

    private val autoScenario = FieldScenario(
        id = "fs_auto_01",
        scenarioFamilyId = "fam_auto_abstimmung",
        title = "Abstimmungsrunde: Reichweitenverlust nach Software-Update einordnen",
        skill = "ENGINEERING_COMMUNICATION",
        context = "ENGINEERING_AUTOMOTIVE",
        difficulty = "C1.2",
        tags = setOf("ENGINEERING_AUTOMOTIVE", "Technologie", "Wirtschaft")
    )

    private val coachScenario = FieldScenario(
        id = "fs_fball_01",
        scenarioFamilyId = "fam_fball_ansprache",
        title = "Halbzeitansprache: Rückstand zur Pause souverän adressieren",
        skill = "COACHING_COMMUNICATION",
        context = "FOOTBALL_COACHING",
        difficulty = "C1.2",
        tags = setOf("FOOTBALL_COACHING", "Sport")
    )

    private val lawScenario = FieldScenario(
        id = "fs_law_01",
        scenarioFamilyId = "fam_law_beratung",
        title = "Erstberatung: Anliegen aufnehmen und Erfolgsaussichten ehrlich einordnen",
        skill = "LEGAL_COMMUNICATION",
        context = "LAW",
        difficulty = "C1.2",
        tags = setOf("LAW", "Gesellschaft")
    )

    private val itScenario = FieldScenario(
        id = "fs_it_01",
        scenarioFamilyId = "fam_it_postmortem",
        title = "Postmortem: Produktionsausfall ohne Schuldzuweisung aufarbeiten",
        skill = "ENGINEERING_COMMUNICATION",
        context = "IT_SOFTWARE",
        difficulty = "C1.2",
        tags = setOf("IT_SOFTWARE", "Technologie")
    )

    private fun fieldDebrief(
        profile: PersonalisationProfile,
        errors: List<FieldErrorFeedback>,
        scenarios: List<FieldScenario>
    ) = CoachDebriefEngine.build(
        sessionTitleDe = "Session vom Donnerstag",
        durationMinutes = 20,
        observations = listOf(
            CoachObservation(C1SkillDomain.READING, 86, noteDe = ""),
            CoachObservation(C1SkillDomain.READING, 84, noteDe = ""),
            CoachObservation(C1SkillDomain.SPEAKING, 62, noteDe = ""),
            CoachObservation(C1SkillDomain.SPEAKING, 55, noteDe = ""),
            CoachObservation(C1SkillDomain.LISTENING, 78, noteDe = "")
        ),
        unresolvedExpressions = listOf("sich einprägen", "die Nerven behalten"),
        nextSessionTitles = listOf("Spontanes Sprechen"),
        profile = profile,
        fieldErrors = errors,
        fieldScenarios = scenarios
    )

    private fun shoot(debrief: com.example.domain.engine.CoachDebrief, name: String) {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    CoachDebriefScreen(
                        debrief = debrief,
                        onAccept = {}, onAdjust = {}, onDisagree = {}, onClose = {},
                        stepsDone = 4
                    )
                }
            }
        }
        settle()
        shot(name)
    }

    @Test
    fun debriefAutomotiveCoaching() {
        val profile = PersonalisationProfile(
            fields = mapOf("ENGINEERING_AUTOMOTIVE" to 60, "FOOTBALL_COACHING" to 40)
        )
        shoot(
            fieldDebrief(profile, listOf(autoError, coachError), listOf(autoScenario, coachScenario)),
            "lane_a_debrief_field_auto_coach"
        )
    }

    @Test
    fun debriefLawIt() {
        val profile = PersonalisationProfile(
            fields = mapOf("LAW" to 50, "IT_SOFTWARE" to 50)
        )
        shoot(
            fieldDebrief(profile, listOf(lawError, itError), listOf(lawScenario, itScenario)),
            "lane_a_debrief_field_law_it"
        )
    }

    @Test
    fun debriefNeutralWithoutFields() {
        shoot(
            fieldDebrief(
                PersonalisationProfile(),
                listOf(autoError, coachError),
                listOf(autoScenario, coachScenario)
            ),
            "lane_a_debrief_field_neutral"
        )
    }
}
