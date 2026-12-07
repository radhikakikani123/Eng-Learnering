package com.englearn.shared

/** Turns one spoken sentence into text. Each platform supplies its own. */
interface Listener {
    /** Calls back once, unless [cancel] comes first. */
    fun listen(onResult: (Heard) -> Unit)

    fun cancel()
}

sealed interface Heard {
    /** The recognizer's guesses, best first. */
    data class Words(val guesses: List<String>) : Heard

    data object Silence : Heard

    data object NoConnection : Heard

    data object Failed : Heard

    /** Listening cannot work here: no permission, or no English. */
    data object Unavailable : Heard
}
