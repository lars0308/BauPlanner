// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
}

// FIX102: AGP 9+ bringt Kotlin-Unterstützung selbst mit.
// Der alte org.jetbrains.kotlin.android-Plugin-Eintrag verursacht sonst:
// "The 'org.jetbrains.kotlin.android' plugin is no longer required for Kotlin support since AGP 9.0".
// Compose-Compiler bleibt aktiv, App-Funktionen bleiben unverändert.
