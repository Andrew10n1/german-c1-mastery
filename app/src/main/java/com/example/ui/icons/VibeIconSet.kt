package com.example.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.AppVibeTheme
import com.example.ui.icons.glyphs.AmgGlyphs
import com.example.ui.icons.glyphs.BvbGlyphs
import com.example.ui.icons.glyphs.EqGlyphs
import com.example.ui.icons.glyphs.PorscheGlyphs

data class VibeIconSet(
    val icons: Map<AppIcon, ImageVector>
)

fun iconSetFor(theme: AppVibeTheme): VibeIconSet = when (theme) {
    AppVibeTheme.PORSCHE_911 -> VibeIconSet(
        icons = mapOf(
            AppIcon.LEARN to PorscheGlyphs.learn,
            AppIcon.EXPLORE to PorscheGlyphs.explore,
            AppIcon.SPEAK to PorscheGlyphs.speak,
            AppIcon.PROGRESS to PorscheGlyphs.progress,
            AppIcon.PROFILE to PorscheGlyphs.profile,
            AppIcon.CONVERSATION to PorscheGlyphs.conversation,
            AppIcon.GRAMMAR to PorscheGlyphs.grammar,
            AppIcon.VOCABULARY to PorscheGlyphs.vocabulary,
            AppIcon.LISTENING to PorscheGlyphs.listening,
            AppIcon.READING to PorscheGlyphs.reading,
            AppIcon.WRITING to PorscheGlyphs.writing,
            AppIcon.MISSION to PorscheGlyphs.mission,
            AppIcon.STREAK to PorscheGlyphs.streak,
            AppIcon.SETTINGS to PorscheGlyphs.settings,
            AppIcon.QUIZ to PorscheGlyphs.quiz,
            AppIcon.WRITE to PorscheGlyphs.write,
            AppIcon.LISTEN to PorscheGlyphs.listen,
            AppIcon.SRS to PorscheGlyphs.srs,
            AppIcon.REPO to PorscheGlyphs.repo,
            AppIcon.TACTICAL to PorscheGlyphs.tactical,
            AppIcon.TRANSFER to PorscheGlyphs.transfer,
            AppIcon.PIN to PorscheGlyphs.pin,
            AppIcon.SWAP_VERTICAL to PorscheGlyphs.swap_vertical,
            AppIcon.CHEVRON_UP to PorscheGlyphs.chevron_up,
            AppIcon.CHEVRON_DOWN to PorscheGlyphs.chevron_down,
            AppIcon.CHEVRON_LEFT to PorscheGlyphs.chevron_left,
            AppIcon.ADAPTATION to PorscheGlyphs.adaptation,
            AppIcon.TIMER to PorscheGlyphs.timer,
            AppIcon.SEARCH to PorscheGlyphs.search,
            AppIcon.PLAY to PorscheGlyphs.play,
            AppIcon.COMMANDER to PorscheGlyphs.commander
        )
    )
    AppVibeTheme.AMG_RED -> VibeIconSet(
        icons = mapOf(
            AppIcon.LEARN to AmgGlyphs.learn,
            AppIcon.EXPLORE to AmgGlyphs.explore,
            AppIcon.SPEAK to AmgGlyphs.speak,
            AppIcon.PROGRESS to AmgGlyphs.progress,
            AppIcon.PROFILE to AmgGlyphs.profile,
            AppIcon.CONVERSATION to AmgGlyphs.conversation,
            AppIcon.GRAMMAR to AmgGlyphs.grammar,
            AppIcon.VOCABULARY to AmgGlyphs.vocabulary,
            AppIcon.LISTENING to AmgGlyphs.listening,
            AppIcon.READING to AmgGlyphs.reading,
            AppIcon.WRITING to AmgGlyphs.writing,
            AppIcon.MISSION to AmgGlyphs.mission,
            AppIcon.STREAK to AmgGlyphs.streak,
            AppIcon.SETTINGS to AmgGlyphs.settings,
            AppIcon.QUIZ to AmgGlyphs.quiz,
            AppIcon.WRITE to AmgGlyphs.write,
            AppIcon.LISTEN to AmgGlyphs.listen,
            AppIcon.SRS to AmgGlyphs.srs,
            AppIcon.REPO to AmgGlyphs.repo,
            AppIcon.TACTICAL to AmgGlyphs.tactical,
            AppIcon.TRANSFER to AmgGlyphs.transfer,
            AppIcon.PIN to AmgGlyphs.pin,
            AppIcon.SWAP_VERTICAL to AmgGlyphs.swap_vertical,
            AppIcon.CHEVRON_UP to AmgGlyphs.chevron_up,
            AppIcon.CHEVRON_DOWN to AmgGlyphs.chevron_down,
            AppIcon.CHEVRON_LEFT to AmgGlyphs.chevron_left,
            AppIcon.ADAPTATION to AmgGlyphs.adaptation,
            AppIcon.TIMER to AmgGlyphs.timer,
            AppIcon.SEARCH to AmgGlyphs.search,
            AppIcon.PLAY to AmgGlyphs.play,
            AppIcon.COMMANDER to AmgGlyphs.commander
        )
    )
    AppVibeTheme.MERCEDES_EQ_CYAN -> VibeIconSet(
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
            AppIcon.COMMANDER to EqGlyphs.commander
        )
    )
    AppVibeTheme.BVB_DORTMUND -> VibeIconSet(
        icons = mapOf(
            AppIcon.LEARN to BvbGlyphs.learn,
            AppIcon.EXPLORE to BvbGlyphs.explore,
            AppIcon.SPEAK to BvbGlyphs.speak,
            AppIcon.PROGRESS to BvbGlyphs.progress,
            AppIcon.PROFILE to BvbGlyphs.profile,
            AppIcon.CONVERSATION to BvbGlyphs.conversation,
            AppIcon.GRAMMAR to BvbGlyphs.grammar,
            AppIcon.VOCABULARY to BvbGlyphs.vocabulary,
            AppIcon.LISTENING to BvbGlyphs.listening,
            AppIcon.READING to BvbGlyphs.reading,
            AppIcon.WRITING to BvbGlyphs.writing,
            AppIcon.MISSION to BvbGlyphs.mission,
            AppIcon.STREAK to BvbGlyphs.streak,
            AppIcon.SETTINGS to BvbGlyphs.settings,
            AppIcon.QUIZ to BvbGlyphs.quiz,
            AppIcon.WRITE to BvbGlyphs.write,
            AppIcon.LISTEN to BvbGlyphs.listen,
            AppIcon.SRS to BvbGlyphs.srs,
            AppIcon.REPO to BvbGlyphs.repo,
            AppIcon.TACTICAL to BvbGlyphs.tactical,
            AppIcon.TRANSFER to BvbGlyphs.transfer,
            AppIcon.PIN to BvbGlyphs.pin,
            AppIcon.SWAP_VERTICAL to BvbGlyphs.swap_vertical,
            AppIcon.CHEVRON_UP to BvbGlyphs.chevron_up,
            AppIcon.CHEVRON_DOWN to BvbGlyphs.chevron_down,
            AppIcon.CHEVRON_LEFT to BvbGlyphs.chevron_left,
            AppIcon.ADAPTATION to BvbGlyphs.adaptation,
            AppIcon.TIMER to BvbGlyphs.timer,
            AppIcon.SEARCH to BvbGlyphs.search,
            AppIcon.PLAY to BvbGlyphs.play,
            AppIcon.COMMANDER to BvbGlyphs.commander
        )
    )
}
