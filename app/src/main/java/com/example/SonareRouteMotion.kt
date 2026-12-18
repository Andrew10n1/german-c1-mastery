package com.example

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import com.example.ui.ds.SonareTransitions

internal val regularProgressWorkshopRoutes = setOf(
    ROUTE_FEHLER_JOURNAL, ROUTE_FEHLERMUSTER, ROUTE_SCHWACHSTELLEN, ROUTE_GRAMMATIK_FAELLIG,
    ROUTE_REVIEW_QUEUE, ROUTE_LEECHES, ROUTE_WORT_SICHTUNGEN, ROUTE_DIKTAT, ROUTE_DIKTAT_BANK,
    ROUTE_SATZORDNUNG, ROUTE_REGISTER_LEITER, ROUTE_SRS_PROGNOSE, ROUTE_WOCHEN_BRIEF, ROUTE_BUNDESTAG_SPRECHEN,
    ROUTE_AUSSPRACHE, ROUTE_GRAMMATIK_BIBLIOTHEK, ROUTE_GRAMMATIK_BIBLIOTHEK_TOPIC
)

private fun sharesProgressRoom(from: String?, to: String?): Boolean {
    val all = regularProgressWorkshopRoutes + ROUTE_FORTSCHRITT
    return from != to && from in all && to in all
}

internal enum class SonareRouteMotion { STATIC, ROOM, TOP, BRANCH }

internal fun sonareRouteMotion(from: String?, to: String?, animate: Boolean): SonareRouteMotion {
    if (!animate) return SonareRouteMotion.STATIC
    fun companion(primary: String, detail: String) =
        (from == primary && to == detail) || (from == detail && to == primary)
    return when {
        companion(ROUTE_EXPLORE, ROUTE_PODCASTS) || companion(ROUTE_EXPLORE, ROUTE_SCHNELL_HOEREN) || companion(ROUTE_COACH, ROUTE_AI_TRAINING) || companion(ROUTE_COACH, ROUTE_DEBRIEF) ||
            companion(ROUTE_PROFILE, ROUTE_LEGAL) || companion(ROUTE_PROFILE, ROUTE_PERSONALISATION) ||
            companion(ROUTE_COACH, ROUTE_PLACEMENT) || companion(ROUTE_FORTSCHRITT, ROUTE_CHECKIN) ||
            companion(ROUTE_ALLTAGSDEUTSCH, ROUTE_LEBENSTAGE) || sharesProgressRoom(from, to) -> SonareRouteMotion.ROOM
        from in TopLevelRouteSet && to in TopLevelRouteSet -> SonareRouteMotion.TOP
        else -> SonareRouteMotion.BRANCH
    }
}

internal fun sonareRouteEnter(from: String?, to: String?, pop: Boolean, animate: Boolean): EnterTransition =
    when (sonareRouteMotion(from, to, animate)) {
        SonareRouteMotion.STATIC -> EnterTransition.None
        SonareRouteMotion.ROOM -> fadeIn(tween(190))
        SonareRouteMotion.TOP -> SonareTransitions.topLevelEnter()
        SonareRouteMotion.BRANCH -> if (pop) SonareTransitions.popEnter() else SonareTransitions.pushEnter()
    }

internal fun sonareRouteExit(from: String?, to: String?, pop: Boolean, animate: Boolean): ExitTransition =
    when (sonareRouteMotion(from, to, animate)) {
        SonareRouteMotion.STATIC -> ExitTransition.None
        SonareRouteMotion.ROOM -> fadeOut(tween(160))
        SonareRouteMotion.TOP -> SonareTransitions.topLevelExit()
        SonareRouteMotion.BRANCH -> if (pop) SonareTransitions.popExit() else SonareTransitions.pushExit()
    }
