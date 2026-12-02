package com.example.data.json

import org.json.JSONArray
import org.json.JSONObject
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

    @Test
    fun stringListPreservesBlankEntriesAndDuplicates() {
        val array = JSONArray().put("first").put("").put("first")
        assertEquals(listOf("first", "", "first"), array.toStringList())
        assertEquals(emptyList<String>(), null.toStringList())
    }

    @Test
    fun nonBlankStringListFiltersWhitespaceAndPreservesOrderAndDuplicates() {
        val array = JSONArray().put("first").put("").put("   ").put("first").put(" second ")
        assertEquals(listOf("first", "first", " second "), array.toNonBlankStringList())
        assertEquals(emptyList<String>(), null.toNonBlankStringList())
    }

    @Test
    fun mapTransformsArrayEntries() {
        val array = JSONArray().put("plain").put(JSONObject().put("value", "nested"))
        assertEquals(
            listOf("plain", "nested"),
            array.map { entry -> if (entry is JSONObject) entry.getString("value") else entry.toString() }
        )
    }
}
