plugins {
    id("com.android.application") version "9.5.3" apply false
    // AGP 9.x provides Kotlin support itself; keep Compose compiler aligned
    // with the built-in Kotlin Gradle Plugin version for AGP 9.5 (2.2.10).
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
}