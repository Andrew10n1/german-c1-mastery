package com.example.ui.screens

import com.example.data.curriculum.HoerbuchSentence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Transport rules of the Hörbuch / Nachsprechen player (7 Dec 2026): pure logic, no Android. */
class AudioTransportLogicTest {
    private val sentences = listOf(
        HoerbuchSentence("Eins.", 0, 4_000, 0),
        HoerbuchSentence("Zwei.", 4_200, 8_000, 0),
        HoerbuchSentence("Drei.", 8_300, 12_000, 0)
    )

    @Test fun speedStepsAreTheOnesTheOwnerAsked() {
        assertEquals(listOf(0.75f, 0.9f, 1.0f, 1.25f), AudioTransportLogic.SPEEDS)
        assertEquals(1.0f, AudioTransportLogic.speedAt(AudioTransportLogic.DEFAULT_SPEED_INDEX), 0f)
    }

    @Test fun speedAtClampsTheIndex() {
        assertEquals(0.75f, AudioTransportLogic.speedAt(-3), 0f)
        assertEquals(1.25f, AudioTransportLogic.speedAt(99), 0f)
    }

    @Test fun indexOfSpeedPicksTheNearestStep() {
        assertEquals(0, AudioTransportLogic.indexOfSpeed(0.8f)) // the old "langsam" 0.8x lands on 0.75x
        assertEquals(2, AudioTransportLogic.indexOfSpeed(1.0f))
        assertEquals(3, AudioTransportLogic.indexOfSpeed(1.5f))
    }

    @Test fun speedLabelsUseTheGermanDecimalComma() {
        assertEquals("0,75×", AudioTransportLogic.speedLabel(0.75f))
        assertEquals("0,9×", AudioTransportLogic.speedLabel(0.9f))
        assertEquals("1×", AudioTransportLogic.speedLabel(1.0f))
        assertEquals("1,25×", AudioTransportLogic.speedLabel(1.25f))
    }

    @Test fun spokenSpeedAndTagSuffix() {
        assertEquals("normales Tempo", AudioTransportLogic.speedSpoken(1.0f))
        assertEquals("0,75-fach", AudioTransportLogic.speedSpoken(0.75f))
        assertEquals("0_75", AudioTransportLogic.speedTagSuffix(0.75f))
        assertEquals("1", AudioTransportLogic.speedTagSuffix(1.0f))
        assertEquals("1_25", AudioTransportLogic.speedTagSuffix(1.25f))
    }

    @Test fun skipStaysInsideTheClip() {
        assertEquals(15_000L, AudioTransportLogic.skipBy(10_000, AudioTransportLogic.SKIP_MS, 60_000))
        assertEquals(5_000L, AudioTransportLogic.skipBy(10_000, -AudioTransportLogic.SKIP_MS, 60_000))
        assertEquals(0L, AudioTransportLogic.skipBy(2_000, -AudioTransportLogic.SKIP_MS, 60_000))
        assertEquals(60_000L, AudioTransportLogic.skipBy(58_000, AudioTransportLogic.SKIP_MS, 60_000))
    }

    @Test fun previousSentenceRestartsTheCurrentOneWhenFarIntoIt() {
        assertEquals(1, AudioTransportLogic.previousSentence(sentences, 6_500))
    }

    @Test fun previousSentenceGoesBackWhenAtTheStart() {
        assertEquals(0, AudioTransportLogic.previousSentence(sentences, 4_500))
        assertEquals(0, AudioTransportLogic.previousSentence(sentences, 100))
    }

    @Test fun previousSentenceBeforeTheFirstOneIsTheFirst() {
        val late = listOf(HoerbuchSentence("Eins.", 1_000, 3_000, 0))
        assertEquals(0, AudioTransportLogic.previousSentence(late, 200))
    }

    @Test fun nextSentenceAdvancesAndEndsAtTheLastOne() {
        assertEquals(1, AudioTransportLogic.nextSentence(sentences, 1_000))
        assertEquals(2, AudioTransportLogic.nextSentence(sentences, 4_500))
        assertEquals(-1, AudioTransportLogic.nextSentence(sentences, 9_000))
    }

    @Test fun nextSentenceBeforeTheFirstStartsTheFirst() {
        val late = listOf(HoerbuchSentence("Eins.", 1_000, 3_000, 0))
        assertEquals(0, AudioTransportLogic.nextSentence(late, 200))
    }

    @Test fun noSentencesGiveNoJump() {
        assertEquals(-1, AudioTransportLogic.previousSentence(emptyList(), 100))
        assertEquals(-1, AudioTransportLogic.nextSentence(emptyList(), 100))
    }

    @Test fun segmentEndStopsOrLoops() {
        assertEquals(SegmentAction.NONE, AudioTransportLogic.segmentAction(3_000, 4_000, looping = false))
        assertEquals(SegmentAction.STOP, AudioTransportLogic.segmentAction(4_000, 4_000, looping = false))
        assertEquals(SegmentAction.RESTART, AudioTransportLogic.segmentAction(4_050, 4_000, looping = true))
    }

    @Test fun noSegmentMeansTheWholeClipPlays() {
        assertEquals(SegmentAction.NONE, AudioTransportLogic.segmentAction(50_000, -1, looping = true))
        assertEquals(SegmentAction.NONE, AudioTransportLogic.segmentAction(50_000, 0, looping = false))
    }

    @Test fun spokenDurationIsPluralCorrect() {
        assertEquals("0 Sekunden", AudioTransportLogic.spokenDuration(0))
        assertEquals("1 Sekunde", AudioTransportLogic.spokenDuration(1_000))
        assertEquals("12 Sekunden", AudioTransportLogic.spokenDuration(12_400))
        assertEquals("1 Minute", AudioTransportLogic.spokenDuration(60_000))
        assertEquals("1 Minute 5 Sekunden", AudioTransportLogic.spokenDuration(65_000))
        assertEquals("2 Minuten 1 Sekunde", AudioTransportLogic.spokenDuration(121_000))
    }

    @Test fun positionDescriptionNamesPositionAndDuration() {
        assertEquals("12 Sekunden von 1 Minute 5 Sekunden", AudioTransportLogic.positionDescription(12_000, 65_000))
    }

    @Test fun segmentFractionsFollowTheTimeline() {
        val f = AudioTransportLogic.segmentFractions(sentences, 12_000)
        assertEquals(3, f.size)
        assertEquals(0f, f[0].start, 0.001f)
        assertEquals(4_000f / 12_000f, f[0].end, 0.001f)
        assertTrue(f.all { it.start in 0f..1f && it.end in 0f..1f && it.end > it.start })
        assertEquals(1f, f.last().end, 0.001f)
    }

    @Test fun segmentFractionsClampAndHandleUnknownDuration() {
        assertTrue(AudioTransportLogic.segmentFractions(sentences, 0).isEmpty())
        assertEquals(1f, AudioTransportLogic.segmentFractions(sentences, 6_000).last().end, 0f)
    }
}
