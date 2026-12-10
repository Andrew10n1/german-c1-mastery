package com.example.ui.ds

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Haptic mapping and the never-throws guarantee of [SonareFeedback] (7 Dec 2026, foundation slice A8). */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class SonareFeedbackTest {

    @Test
    fun api30AndUpUsesConfirmAndReject() {
        assertEquals(HapticFeedbackConstants.CONFIRM, sonareHapticConstant(SonareFeedbackKind.Correct, 30))
        assertEquals(HapticFeedbackConstants.REJECT, sonareHapticConstant(SonareFeedbackKind.Wrong, 36))
    }

    @Test
    fun belowApi30CorrectAndWrongAreSilent() {
        assertEquals(NO_HAPTIC, sonareHapticConstant(SonareFeedbackKind.Correct, 29))
        assertEquals(NO_HAPTIC, sonareHapticConstant(SonareFeedbackKind.Wrong, 24))
    }

    @Test
    fun goalIsALongPressOnEveryApiLevel() {
        for (sdk in listOf(24, 29, 30, 36)) {
            assertEquals(HapticFeedbackConstants.LONG_PRESS, sonareHapticConstant(SonareFeedbackKind.Goal, sdk))
        }
    }

    @Test
    fun nullViewIsANoOp() {
        val feedback = SonareFeedback(null)
        assertFalse(feedback.correct())
        assertFalse(feedback.wrong())
        assertFalse(feedback.goal())
    }

    @Test
    fun realViewRequestsAHapticWithoutThrowing() {
        val view = View(ApplicationProvider.getApplicationContext())
        val feedback = SonareFeedback(view)
        // Robolectric runs API 35 here: all three are requested, and none may throw.
        assertTrue(feedback.correct())
        assertTrue(feedback.wrong())
        assertTrue(feedback.goal())
    }

    @Test
    fun hapticsSwitchedOffOnTheViewAreRespected() {
        val view = View(ApplicationProvider.getApplicationContext())
        view.isHapticFeedbackEnabled = false
        assertFalse(SonareFeedback(view).goal())
    }
}
