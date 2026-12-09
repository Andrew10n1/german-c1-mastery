package com.example.data.resource

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicLearningSourceFetchRangeTest {
    @Test fun parsesContentRangeTotalFrom416() {
        assertEquals(190_000_000L, PublicLearningSourceFetch.contentRangeTotal("bytes */190000000"))
        assertNull(PublicLearningSourceFetch.contentRangeTotal(null))
        assertNull(PublicLearningSourceFetch.contentRangeTotal("bytes 0-9/100"))
    }

    @Test fun fullSizedFileOn416IsKeptOthersAreNot() {
        assertTrue(PublicLearningSourceFetch.isAlreadyComplete(190L, 190L))
        assertFalse(PublicLearningSourceFetch.isAlreadyComplete(200L, 190L))
        assertFalse(PublicLearningSourceFetch.isAlreadyComplete(190L, null))
        assertFalse(PublicLearningSourceFetch.isAlreadyComplete(0L, 0L))
    }
}
