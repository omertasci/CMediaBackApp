plugins {
    // Keep root clean; module owns Android plugins
    kotlin("android") version "2.0.21" apply false
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}

