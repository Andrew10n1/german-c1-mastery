package com.example.domain.engine

import com.example.data.local.DiagnosticSessionLogEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.engine.MasterControlState

fun buildAdjustmentNotes(
        sessionAcc: Int?,
        stintLogs: List<DiagnosticSessionLogEntity>,
        comparableChange: Int?,
        retentionObservations: List<LearningObservationEntity>,
        transferObservations: List<LearningObservationEntity>
    ): List<String> = buildList {
        if (sessionAcc != null) {
            add("Sitzungsgenauigkeit $sessionAcc% aus ${stintLogs.size} bewerteten Quizantworten.")
        }
        if (comparableChange != null) {
            add(
                "Vergleichbare Leistung ${if (comparableChange >= 0) "+" else ""}$comparableChange Punkte; " +
                    "dies ist ein Leistungs-, kein dauerhafter Masterynachweis."
            )
        }
        if (retentionObservations.isNotEmpty()) {
            add("Langzeitabruf: ${retentionObservations.size} bewertete Wiederholungen.")
        }
        if (transferObservations.isNotEmpty()) {
            add("Transfer: ${transferObservations.size} bewertete Produktionsaufgaben.")
        }
        if (isEmpty()) {
            add("Keine bewerteten Ergebnisse in dieser Sitzung; keine Kompetenzsteigerung abgeleitet.")
        }
    }

fun buildAdaptationRationaleDe(
        completedSectorsCount: Int,
        sessionAcc: Int?,
        medianSec: Float?,
        scoredObservations: List<LearningObservationEntity>,
        prevMode: ControllerStrategyMode,
        nextMode: ControllerStrategyMode,
        focusPillar: String,
        unresolvedCount: Int,
        nextControlState: MasterControlState,
        // Lane A personalisation (3 Dec 2026, Instinct): names the profile's
        // active field in the podcast hint; empty profile keeps the old text.
        profile: com.example.data.resource.PersonalisationProfile = com.example.data.resource.PersonalisationProfile()
    ): String = buildString {
        append("$completedSectorsCount Trainingsschritte abgeschlossen. ")
        if (sessionAcc != null && medianSec != null) {
            append("$sessionAcc% Quizgenauigkeit bei ${medianSec}s medianer Antwortzeit. ")
        } else {
            append("Keine bewerteten Quizantworten in dieser Sitzung. ")
        }
        if (scoredObservations.isEmpty()) {
            append("Es liegen keine gültigen Bewertungen vor; der Controller schreibt daher keinen Lernzuwachs gut. ")
        } else {
            append("${scoredObservations.size} gültige bewertete Ergebnisse fließen in die nächste Planung ein. ")
        }
        if (nextMode != prevMode) {
            append("Strategiewechsel: ${prevMode.title} → ${nextMode.title}. ")
        }
        if (medianSec != null && medianSec > 12.5f) {
            append("Lange Antwortzeit beobachtet → nächste Übungsphase mit kurzen, direkten Abrufaufgaben priorisiert. ")
        } else if (sessionAcc != null && sessionAcc >= 84) {
            append("Hohe Antwortgenauigkeit in bewerteten Aufgaben → Fokus auf $focusPillar beibehalten. ")
        }
        if (unresolvedCount > 0) {
            append("$unresolvedCount offene Fehler werden als nächstes in Sektor 1 repariert. ")
        } else {
            val podcastField = profile.fieldFor(0)?.labelDe ?: "Fach-/Alltags"
            append("Nächster Zyklus priorisiert $focusPillar + frischen ${podcastField}-Podcast. ")
        }
        if (nextControlState.isAutoRotateTrack) {
            append("Kontext rotiert automatisch weiter zu: ${nextControlState.selectedContextTrack.shortLabel}.")
        }
    }
