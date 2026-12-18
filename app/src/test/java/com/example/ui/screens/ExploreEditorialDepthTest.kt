package com.example.ui.screens

import org.junit.Assert.*
import org.junit.Test

class ExploreEditorialDepthTest {
    @Test fun startsAtRestAndTracksOppositeScrollInBothDepthPlanes() {
        val neutral = ExploreEditorialDepth.at(0f, 540f)
        assertEquals(ExploreEditorialDepth(0f, 1f, 0f, 0f, 0f), neutral)
        val half = ExploreEditorialDepth.at(178.2f, 540f)
        val end = ExploreEditorialDepth.at(540f, 540f)
        assertEquals(end.photoTranslationY/2f, half.photoTranslationY, .001f)
        assertEquals(end, ExploreEditorialDepth.at(99_000f, 540f))
        assertEquals(neutral, ExploreEditorialDepth.at(-100f, 540f))
        assertTrue(end.photoTranslationY > end.issueTranslationY)
        assertTrue(end.photoRotationX < 0f && end.issueRotationY > 0f)
    }
    @Test fun handlesStaticFrameAndInvalidViewportWithoutAnimation() {
        val neutral = ExploreEditorialDepth.at(0f, 540f)
        assertEquals(neutral, ExploreEditorialDepth.at(280f, 540f, staticFrame=true))
        assertEquals(neutral, ExploreEditorialDepth.at(Float.NaN, 540f))
        assertEquals(neutral, ExploreEditorialDepth.at(200f, -1f))
        assertEquals(neutral, ExploreEditorialDepth.at(200f, Float.POSITIVE_INFINITY))
    }
    @Test fun extraImageScaleContainsVerticalTravelAtCompactAndFullHeight() {
        for (height in listOf(220f, 540f, 1080f)) for (i in 1..30) {
            val frame = ExploreEditorialDepth.at(height*i/30f,height)
            assertTrue((frame.photoScale-1)*height/2f > frame.photoTranslationY)
            assertTrue(kotlin.math.abs(frame.photoRotationX) <= 3.2f)
        }
    }
    @Test fun eachRoomReframesTheSamePlaneWithinItsOverscan() {
        val base = ExploreEditorialRoomFrame.at(0)
        assertEquals(base, ExploreEditorialRoomFrame.at(null))
        val rooms = (1..4).map { ExploreEditorialRoomFrame.at(it) }
        assertEquals(4, rooms.toSet().size)
        assertTrue(rooms.none { it == base })
        for (room in rooms) {
            assertTrue(room.zoom / 2 > kotlin.math.abs(room.xFraction))
            assertTrue(room.zoom / 2 > kotlin.math.abs(room.yFraction))
            assertTrue(kotlin.math.abs(room.rotationY) <= 3.5f)
        }
    }

}
