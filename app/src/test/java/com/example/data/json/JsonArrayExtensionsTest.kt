package com.example.data.json

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test

class JsonArrayExtensionsTest {
    @Test
    fun nullArrayReturnsEmptySet() {
        assertEquals(emptySet<String>(), null.toStringSet())
    }

    @Test
    fun emptyArrayReturnsEmptySet() {
        assertEquals(emptySet<String>(), JSONArray().toStringSet())
    }

    @Test
    fun valuesAreDeduplicatedAndKeepEncounterOrder() {
        val array = JSONArray().put("first").put("second").put("first")
        assertEquals(listOf("first", "second"), array.toStringSet().toList())
    }
}
