package com.example.ui.ds

import androidx.compose.ui.graphics.Color

/**
 * Room colour worlds (owner decision, Andrés 12 Dec 2026, decision card "a colour per room"): each
 * practice room has its own colour world like the editorial mockups, and violet stays the app's
 * connecting thread (dock, buttons, focus). A world paints the room's stage (backdrop wash, cover
 * scrim, hero glow, one signature line); controls and text keep the shared tokens.
 *
 * [deep] is the stage floor tint, [glow] the light field, [ink] the signature colour for large
 * display type, rules and drop caps (never body text). [ink] reaches 4.5:1 on [SonareColor.Canvas].
 */
class SonareRoomWorld(val name: String, val deep: Color, val glow: Color, val ink: Color)

object SonareRooms {
    /** Lesen: ember red, the reading-room lamp. */
    val Lesen = SonareRoomWorld("Lesen", deep = Color(0xFF2A0A0C), glow = Color(0xFFC8302A), ink = Color(0xFFFF6B5E))

    /** Sprechen: magenta, a live voice. */
    val Sprechen = SonareRoomWorld("Sprechen", deep = Color(0xFF26071F), glow = Color(0xFFD23C9A), ink = Color(0xFFFF7FC8))

    /** Hören: deep harbour blue. */
    val Hoeren = SonareRoomWorld("Hören", deep = Color(0xFF070F33), glow = Color(0xFF2F4BE0), ink = Color(0xFF8FA6FF))

    /** Schreiben: the app's own violet (the connecting thread). */
    val Schreiben = SonareRoomWorld("Schreiben", deep = SonareColor.Top, glow = SonareColor.Accent, ink = SonareColor.AccentText)

    val all = listOf(Lesen, Sprechen, Hoeren, Schreiben)
}

/** The room world for a skill accent; null for accents without a room (exams, hubs). */
fun SonareRooms.forAccent(accent: SkillAccent): SonareRoomWorld? = when {
    accent === SkillAccent.Lesen -> Lesen
    accent === SkillAccent.Sprechen -> Sprechen
    accent === SkillAccent.Hoeren -> Hoeren
    accent === SkillAccent.Schreiben -> Schreiben
    else -> null
}
