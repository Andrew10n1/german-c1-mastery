package com.example.ui.screens

import org.junit.Test
import org.junit.Assert.*

class EditorialCityCameraTest {
    @Test fun eachStopUsesADistinctFramingOfTheSameStage() {
        val marks = EditorialCityRoom.entries.map(EditorialCityCamera::mark)
        assertEquals(EditorialCityRoom.entries.size, marks.toSet().size)
        assertEquals(EditorialCityCamera.mark(EditorialCityRoom.TODAY), EditorialCityCamera.mark(EditorialCityRoom.TODAY))
    }

    @Test fun reframesStayInsideAnOverscannedPhoto() {
        EditorialCityRoom.entries.forEach { room ->
            with(EditorialCityCamera.mark(room)) {
                assertTrue(scale > 1f + 2f * kotlin.math.abs(x))
                assertTrue(scale > 1f + 2f * kotlin.math.abs(y))
                assertTrue(kotlin.math.abs(angle) <= 6f)
            }
        }
    }
}
