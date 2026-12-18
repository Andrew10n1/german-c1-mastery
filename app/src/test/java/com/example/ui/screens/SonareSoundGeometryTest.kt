package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SonareSoundGeometryTest {
    @Test fun meshHasReusableFiniteOutwardFaceData() {
        val faces = SonareSoundGeometry.faces
        assertEquals(2016, faces.size)
        assertTrue(faces.all { it.normal.dot(it.normal).isFinite() && it.normal.dot(it.normal) > .97f })
        assertTrue(faces === SonareSoundGeometry.faces)
    }

    @Test fun theSameAssetHasDepthAndChangesFramingWhenItTurns() {
        val mesh = SonareSoundGeometry.faces
        val straight = mesh.map { SonareSoundGeometry.pose(it.a, SonareSoundGeometry.Camera(0f,0f,.84f)) }
        val side = mesh.map { SonareSoundGeometry.pose(it.a, SonareSoundGeometry.Camera(.84f,.12f,1.04f)) }
        assertTrue(straight.all { it.x.isFinite() && it.y.isFinite() && it.z.isFinite() })
        assertTrue(side.maxOf { it.z } - side.minOf { it.z } > .4f)
        assertTrue(side.indices.any { kotlin.math.abs(side[it].x - straight[it].x) > .1f })
    }
}
