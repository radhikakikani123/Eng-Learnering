package com.englearn.shared.content

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class ContentException(message: String, cause: Throwable? = null) : Exception(message, cause)

object ContentParser {
    // Strict on purpose: a misspelled field is an error, not silently dropped.
    private val json = Json

    fun parseDay(fileName: String, text: String): Day =
        try {
            json.decodeFromString(Day.serializer(), text)
        } catch (e: SerializationException) {
            throw ContentException("$fileName: ${e.message}", e)
        }
}
