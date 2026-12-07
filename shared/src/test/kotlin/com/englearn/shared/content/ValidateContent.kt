package com.englearn.shared.content

import java.io.File
import kotlin.system.exitProcess

/** Run by the Gradle task :shared:validateContent before every app build. */
fun main(args: Array<String>) {
    val folder = File(args.single())
    val files = folder.listFiles().orEmpty()
        .filterNot { it.name.startsWith(".") }
        .associate { it.name to if (it.isFile) it.readText() else "" }
    val errors = ContentValidator.validateFiles(files)
    if (errors.isEmpty()) {
        println("Content OK: ${files.size} day file(s)")
        return
    }
    errors.forEach { System.err.println(it) }
    System.err.println("Content check failed: ${errors.size} problem(s) in $folder")
    exitProcess(1)
}
