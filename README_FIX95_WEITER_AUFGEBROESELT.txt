FIX95 – Kotlin-Dateien weiter aufgeteilt

Ziel:
- Keine Designänderungen
- Keine Funktionsänderungen
- Nur große Kotlin-Dateien in mehrere kleinere Dateien aufgeteilt

Geändert:
- 19 große Kotlin-Dateien wurden in zusätzliche *_SplitX.kt Dateien zerlegt.
- Top-Level-Funktionen/Klassen/Composables wurden nur verschoben, nicht inhaltlich verändert.
- Besonders betroffen: Common UI, PDF-Utils, Startseite, Kunden/Service, Kalender, Materialrechner, Mockup-Dateien und Core.

Nicht sauber automatisch teilbar ohne Funktionsrisiko:
- app/src/main/java/BauPlannerAppMain.kt
- feature/project_management/.../WartungNacharbeitUiPart1.kt
- feature/pdf/.../EinstellungenPdfUtils_EinstellungenScreen.kt
- feature/maintenance/.../WartungNacharbeitUiPart1.kt

Diese Dateien enthalten sehr große zusammenhängende Blöcke/Funktionen/Composables. Die sollte man nur manuell weiter zerlegen, damit keine Klammern, States oder lokale Funktionen kaputtgehen.

Empfohlen nach dem Entpacken:
1. Android Studio komplett schließen
2. Projekt öffnen
3. File > Sync Project with Gradle Files
4. Danach Terminal:
   .\gradlew :app:assembleDebug --stacktrace

Wenn Buildfehler entstehen, bitte die erste rote Fehlermeldung schicken.
