package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionDepthCameraTest {
    @Test fun theCoverHasOneFramingAndOpeningReframesTheStage() {
        val cover = SessionDepthCamera.frame(true, 0, 5)
        assertEquals(cover, SessionDepthCamera.frame(true, 4, 5))
        val start = SessionDepthCamera.frame(false, 0, 5)
        assertTrue(cover.centerY > start.centerY)
        assertTrue(cover.zoom > start.zoom)
    }

    @Test fun realQueuePositionSelectsTheSamePoseOnResume() {
        val pose = SessionDepthCamera.frame(false, 2, 5)
        assertEquals(pose, SessionDepthCamera.frame(false, 2, 5))
        assertTrue(pose.centerX < SessionDepthCamera.frame(false, 1, 5).centerX)
        assertTrue(pose.centerX > SessionDepthCamera.frame(false, 3, 5).centerX)
    }

    @Test fun emptyOrLargeQueuesDoNotSendTheSceneOutOfFrame() {
        val empty = SessionDepthCamera.frame(false, -1, 0)
        assertEquals(empty, SessionDepthCamera.frame(false, 0, 1))
        assertEquals(SessionDepthCamera.frame(false, 0, 600), SessionDepthCamera.frame(false, -5, 600))
        val end = SessionDepthCamera.frame(false, 599, 600)
        assertEquals(end, SessionDepthCamera.frame(false, 620, 600))
        assertTrue(end.centerX in .30f..0.70f && end.centerY in .10f..0.20f && end.zoom in .60f..0.90f)
    }

    @Test fun theSameSubjectCarriesAndQueuePositionNeverEscapesTheCameraRange() {
        val source = SessionDepthCamera.sculptureChapter(true, 0, 4)
        val opened = SessionDepthCamera.sculptureChapter(false, 0, 4)
        val last = SessionDepthCamera.sculptureChapter(false, 3, 4)
        assertTrue(source < opened && opened < last)
        assertEquals(last, SessionDepthCamera.sculptureChapter(false, 30, 4))
        assertEquals(opened, SessionDepthCamera.sculptureChapter(false, -10, 0))
    }

}
