package com.example.ui.screens

import com.example.domain.engine.HumanReviewQueue
import com.example.domain.engine.ReviewBank
import com.example.domain.engine.ReviewItem
import com.example.domain.engine.ReviewLine
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Render evidence for the review queue, Problemwörter and the retention group (fixtures are labelled test data). Runs with BEAT_SCREENSHOTS. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class ReviewLeechRetentionShotTest : BeatShotTestBase() {
    @Test fun reviewQueue() {
        val item = ReviewItem(
            "fixture_gr_1", ReviewBank.GRAMMAR, "Verben mit festen Präpositionen",
            listOf(
                ReviewLine("Aufgabe", "Er hat sich ___ das Stipendium beworben."), ReviewLine("Richtig", "um", emphasis = true),
                ReviewLine("Falsch", "auf · zu · an"), ReviewLine("Erklärung", "Bewerben verlangt um + Akkusativ.")
            )
        )
        val ui = HumanReviewUi(listOf(item), 2, 5, HumanReviewQueue.Progress(623, 12, 1), HumanReviewQueue.Progress(162, 3, 0), "x", 1)
        compose.setContent { GermanC1Theme { HumanReviewScreen(ui, { _, _ -> }, {}, {}) } }
        shot("review_queue_phone")
    }

    @Test fun leeches() {
        val cards = listOf(LeechCardUi("fixture_c1", "nachvollziehen", "to comprehend", "Das kann ich gut nachvollziehen.", "Trennbar.", 6, 1))
        compose.setContent { GermanC1Theme { LeechRemediationScreen(cards, { _, _ -> }, {}, {}) } }
        shot("leech_remediation_phone")
    }

    @Test fun retention() {
        compose.setContent { GermanC1Theme { RetentionSettingGroup(retention = 0.90f, onChange = {}) } }
        shot("retention_group_phone")
    }
}
