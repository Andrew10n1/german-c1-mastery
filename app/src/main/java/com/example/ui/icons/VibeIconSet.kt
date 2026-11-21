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
            AppIcon.SETTINGS to PorscheGlyphs.settings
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
            AppIcon.SETTINGS to AmgGlyphs.settings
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
            AppIcon.SETTINGS to EqGlyphs.settings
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
            AppIcon.SETTINGS to BvbGlyphs.settings
        )
    )
}
