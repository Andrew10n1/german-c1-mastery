package com.example.ui.screens

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ReadingStateTest {
    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun markingAndUnmarkingARead() {
        ReadingState.setRead(context, "t1", true)
        assertTrue("t1" in ReadingState.readIds(context))
        ReadingState.setRead(context, "t1", false)
        assertFalse("t1" in ReadingState.readIds(context))
    }

    @Test fun sizeIsClampedToTheKnownSteps() {
        ReadingState.setSizeIndex(context, 99)
        assertEquals(ReadingState.SIZES_SP.lastIndex, ReadingState.sizeIndex(context))
        ReadingState.setSizeIndex(context, -4)
        assertEquals(0, ReadingState.sizeIndex(context))
    }
}
