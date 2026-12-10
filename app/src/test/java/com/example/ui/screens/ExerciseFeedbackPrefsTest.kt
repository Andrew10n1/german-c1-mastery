package com.example.ui.screens

import android.content.Context
import com.example.domain.engine.ExerciseFeedback.Rating
import com.example.domain.engine.ExerciseFeedbackStore
import com.example.domain.engine.TextLevelEstimator.Band
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

/** Persistence of the one-tap feedback, the calibration nudge and the backup exclusion (8 Dec 2026). UNRUN: no JDK/SDK here. */
@RunWith(SonareRobolectricTestRunner::class)
class ExerciseFeedbackPrefsTest {
    private lateinit var context: Context

    @Before fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences(ExerciseFeedbackPrefs.FILE, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("sonare_level_calibration", Context.MODE_PRIVATE).edit().clear().commit()
        ExerciseFeedbackStore.clear()
    }

    @After fun tearDown() = ExerciseFeedbackStore.clear()

    @Test fun unclearIsPersistedAndReloadedIntoTheInMemoryFlagSet() {
        ExerciseFeedbackPrefs.record(context, "ax_42_7", Band.C1_1, Rating.UNCLEAR)
        assertTrue(ExerciseFeedbackStore.isFlagged("ax_42_7"))
        ExerciseFeedbackStore.clear()
        assertFalse(ExerciseFeedbackStore.isFlagged("ax_42_7"))
        ExerciseFeedbackPrefs.warm(context)
        assertTrue(ExerciseFeedbackStore.isFlagged("ax_42_7"))
        assertEquals(1, ExerciseFeedbackPrefs.load(context).byBand[Band.C1_1]?.unclear)
    }

    @Test fun easyAndHardFeedLevelCalibrationFitDoesNot() {
        ExerciseFeedbackPrefs.record(context, "a", Band.C1_2, Rating.EASY)
        ExerciseFeedbackPrefs.record(context, "b", Band.C1_2, Rating.HARD)
        ExerciseFeedbackPrefs.record(context, "c", Band.C1_2, Rating.FIT)
        val c = LevelCalibrationStore.load(context).byBand[Band.C1_2]
        assertEquals(2, c?.answered)
        assertEquals(1, c?.correct)
        assertEquals(1, ExerciseFeedbackPrefs.load(context).byBand[Band.C1_2]?.fit)
    }

    @Test fun nullBandStillFlagsButWritesNoCalibration() {
        ExerciseFeedbackPrefs.record(context, "z", null, Rating.UNCLEAR)
        assertTrue(ExerciseFeedbackStore.isFlagged("z"))
        assertEquals(0, LevelCalibrationStore.load(context).total)
    }

    @Test fun backupRulesIncludeOnlyTheAutoSnapshotSoTheFeedbackFileIsNotBackedUp() {
        val rel = listOf("app/src/main/res/xml/backup_rules.xml", "app/src/main/res/xml/data_extraction_rules.xml")
        val files = rel.map { r -> listOf(File(r), File("..", r)).firstOrNull { it.isFile } }
        assumeTrue("backup xml not reachable from the test working directory", files.all { it != null })
        files.forEach {
            val text = it!!.readText()
            // Include-only rules: everything not listed (this prefs file included) is out of the backup.
            assertTrue(text.contains("backup/sonare-auto.json"))
            assertTrue(!text.contains("${ExerciseFeedbackPrefs.FILE}.xml"))
            assertTrue(!Regex("<include[^>]*sharedpref").containsMatchIn(text))
        }
    }
}
