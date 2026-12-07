package com.englearn.shared

/** Reads English text aloud. Each platform supplies its own. */
interface Speaker {
    fun speak(text: String, slow: Boolean = false)
}
