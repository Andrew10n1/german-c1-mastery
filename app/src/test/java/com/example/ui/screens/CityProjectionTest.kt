package com.example.ui.screens

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class CityProjectionTest {
    private fun displacement(z: Float): Float {
        val landmark = CityProjection.Point(.4f,.20f,z)
        val start = requireNotNull(CityProjection.point(landmark, CityProjection.View(0f,0f,.9f,0f)))
        val end = requireNotNull(CityProjection.point(landmark, CityProjection.View(.24f,0f,.9f,0f)))
        return abs(end.x - start.x)
    }

    @Test fun nearPiersTravelFartherThanLandmarksAndSkyline() {
        assertTrue(displacement(.77f) > 1.9f * displacement(1.62f))
        assertTrue(displacement(1.62f) > 2.5f * displacement(4.8f))
    }

    @Test fun cameraRejectsBehindEyeAndTurnsWithItsYaw() {
        assertNull(CityProjection.point(CityProjection.Point(.2f,.1f,-1f), CityProjection.View(0f,0f,1f,0f)))
        val shifted = requireNotNull(CityProjection.point(CityProjection.Point(0f,0f,1.6f),CityProjection.View(0f,0f,1f,6f)))
        assertTrue(shifted.x < .50f)
    }

    @Test fun establishedEditorialRoomsSettleOnTheirLandmark() {
        listOf(-1.42f,-.60f,.22f,1.04f,1.86f,2.68f,3.50f).zip(EditorialCityRoom.entries).forEach { (landmark, room) ->
            val pose = EditorialCityCamera.mark(room)
            val projected = requireNotNull(CityProjection.point(CityProjection.Point(landmark,.15f,1.62f),
                CityProjection.View(pose.walk,-.025f+pose.y,pose.focal,pose.gaze)))
            assertTrue(projected.x in .38f..0.62f)
        }
    }

    @Test fun openingWalksTowardTheTodayRoomWithoutResettingTheSpatialModel() {
        val opening = EditorialCityCamera.mark(EditorialCityRoom.FIRST_DOOR)
        val choices = EditorialCityCamera.mark(EditorialCityRoom.FIRST_LENS)
        val today = EditorialCityCamera.mark(EditorialCityRoom.TODAY)
        assertTrue(opening.walk < choices.walk && choices.walk < today.walk)
        assertTrue(today.walk - opening.walk < 0.7f)
    }

}
