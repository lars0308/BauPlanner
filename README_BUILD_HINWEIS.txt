BauPlanner Build-Hinweis
========================

Diese Version ändert keine App-Funktionen. Es wurde nur gradle.properties entschärft,
damit Android Studio nicht mehrere schwere Kotlin/Compose-Module parallel kompiliert.

Bitte in Android Studio NICHT "Assemble Project" verwenden, wenn dadurch AndroidTest-Tasks mitgebaut werden.
Besser:

1) Rechts Gradle-Fenster öffnen
2) app > Tasks > build > assembleDebug ausführen

oder im Terminal im Projektordner:

    .\gradlew :app:assembleDebug --stacktrace

Wenn du nur testen/installieren willst, reicht auch der grüne Play-Button.

Zeitgrenzen:
- 0-5 Minuten: normal beim ersten Build
- 5-10 Minuten: noch okay
- ab 15 Minuten bei :feature:project_management:compileDebugKotlin abbrechen

