package com.example.data.json

import org.json.JSONArray

/** Converts a nullable JSON array of strings into a deduplicated set. */
internal fun JSONArray?.toStringSet(): Set<String> =
    this?.let { array -> (0 until array.length()).map { array.getString(it) }.toSet() }.orEmpty()

/** Converts a nullable JSON array to a list using optString, preserving blanks and duplicates. */
internal fun JSONArray?.toStringList(): List<String> =
    this?.let { array -> (0 until array.length()).map { array.optString(it) } }.orEmpty()

/** Converts a nullable JSON array to a list, filtering blank values while preserving order and duplicates. */
internal fun JSONArray?.toNonBlankStringList(): List<String> =
    this?.let { array -> (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) } }.orEmpty()


/** Maps JSONArray entries without changing the existing non-null get() semantics. */
internal inline fun <T> JSONArray.map(transform: (Any?) -> T): List<T> =
    (0 until length()).map { transform(get(it)) }
