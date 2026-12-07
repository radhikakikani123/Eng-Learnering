// Pure Kotlin: no Android plugin, so Android imports cannot compile here.
plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    // api: the app sees the serializable course types.
    api(libs.serialization.json)
    testImplementation(libs.junit)
}

// Fails the build on any broken content file.
tasks.register<JavaExec>("validateContent") {
    group = "verification"
    description = "Checks the course JSON files."
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass = "com.englearn.shared.content.ValidateContentKt"
    args(rootProject.file("app/src/main/assets/course").absolutePath)
}
