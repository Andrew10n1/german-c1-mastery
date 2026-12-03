package com.example.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.icons.glyphs.EqGlyphs

data class VibeIconSet(
    val icons: Map<AppIcon, ImageVector>
)

/**
 * The single icon glyph set for the app (thin-line futuristic style).
 */
fun appIconSet(): VibeIconSet = VibeIconSet(
        icons = mapOf(
            AppIcon.LEARN to EqGlyphs.learn,
            AppIcon.EXPLORE to EqGlyphs.explore,
            AppIcon.SPEAK to EqGlyphs.speak,
            AppIcon.PROGRESS to EqGlyphs.progress,
            AppIcon.PROFILE to EqGlyphs.profile,
            AppIcon.CONVERSATION to EqGlyphs.conversation,
            AppIcon.GRAMMAR to EqGlyphs.grammar,
            AppIcon.VOCABULARY to EqGlyphs.vocabulary,
            AppIcon.LISTENING to EqGlyphs.listening,
            AppIcon.READING to EqGlyphs.reading,
            AppIcon.WRITING to EqGlyphs.writing,
            AppIcon.MISSION to EqGlyphs.mission,
            AppIcon.STREAK to EqGlyphs.streak,
            AppIcon.SETTINGS to EqGlyphs.settings,
            AppIcon.QUIZ to EqGlyphs.quiz,
            AppIcon.WRITE to EqGlyphs.write,
            AppIcon.LISTEN to EqGlyphs.listen,
            AppIcon.SRS to EqGlyphs.srs,
            AppIcon.REPO to EqGlyphs.repo,
            AppIcon.TACTICAL to EqGlyphs.tactical,
            AppIcon.TRANSFER to EqGlyphs.transfer,
            AppIcon.PIN to EqGlyphs.pin,
            AppIcon.SWAP_VERTICAL to EqGlyphs.swap_vertical,
            AppIcon.CHEVRON_UP to EqGlyphs.chevron_up,
            AppIcon.CHEVRON_DOWN to EqGlyphs.chevron_down,
            AppIcon.CHEVRON_LEFT to EqGlyphs.chevron_left,
            AppIcon.ADAPTATION to EqGlyphs.adaptation,
            AppIcon.TIMER to EqGlyphs.timer,
            AppIcon.SEARCH to EqGlyphs.search,
            AppIcon.PLAY to EqGlyphs.play,
            AppIcon.PAUSE to EqGlyphs.pause,
            AppIcon.FULLSCREEN to EqGlyphs.fullscreen,
            AppIcon.FULLSCREEN_EXIT to EqGlyphs.fullscreenExit,
            AppIcon.COMMANDER to EqGlyphs.commander,
            AppIcon.OPEN_IN_NEW to EqGlyphs.openInNew,
            AppIcon.OVERFLOW_VERTICAL to EqGlyphs.overflowVertical
        )
    )
