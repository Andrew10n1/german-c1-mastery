package com.example.data.json

import org.json.JSONArray

/** Converts a nullable JSON array of strings into a deduplicated set. */
internal fun JSONArray?.toStringSet(): Set<String> =
    this?.let { array -> (0 until array.length()).map { array.getString(it) }.toSet() }.orEmpty()
