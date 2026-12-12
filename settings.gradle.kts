val jvmOnly = System.getenv("JVM_ONLY") != null

pluginManagement {
    repositories {
        if (System.getenv("JVM_ONLY") == null) google()
        maven("https://repo1.maven.org/maven2")
        gradlePluginPortal()
    }
    plugins {
        id("com.android.application") version "8.12.0"
        id("org.jetbrains.kotlin.android") version "2.2.10"
        id("org.jetbrains.kotlin.plugin.compose") version "2.2.10"
        id("org.jetbrains.kotlin.jvm") version "2.2.10"
        id("org.jetbrains.kotlin.plugin.serialization") version "2.2.10"
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        if (!jvmOnly) google()
        maven("https://repo1.maven.org/maven2")
    }
}
rootProject.name = "Prasna"
include(":core", ":ai")
// The Android app needs the Android SDK; set JVM_ONLY=1 to build/test the
// pure-Kotlin modules on a machine without it.
if (!jvmOnly) include(":app")
