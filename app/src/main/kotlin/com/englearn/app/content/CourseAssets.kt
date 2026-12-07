package com.englearn.app.content

import android.content.res.AssetManager
import com.englearn.shared.content.ContentParser
import com.englearn.shared.content.Day

/** Reads one day from assets/course. Throws if the file is missing or broken. */
fun AssetManager.loadDay(day: Int): Day {
    val name = "day%02d.json".format(java.util.Locale.ROOT, day)
    val text = open("course/$name").bufferedReader().use { it.readText() }
    return ContentParser.parseDay(name, text)
}
