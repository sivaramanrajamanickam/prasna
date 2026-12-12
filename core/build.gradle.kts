plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    testImplementation("junit:junit:4.13.2")
}

tasks.test {
    // The NASA JPL Horizons comparison only runs when asked (CI sets this).
    environment("HORIZONS_CHECK", System.getenv("HORIZONS_CHECK") ?: "")
    testLogging { events("passed", "failed", "skipped"); showStandardStreams = true }
}
