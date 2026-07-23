BauPlanner FIX98 - Kotlin Internal Compiler Error behoben

Problem im Screenshot:
- :app:compileDebugKotlin bricht mit org.jetbrains.kotlin.util.FileAnalysisException ab.
- Ursache im Stacktrace: Kotlin FIR/K2 Body/DataFlow Analyzer
  "Trie-based persistent vector should have at least 33 elements".
- Das ist kein normaler Codefehler mit Zeilennummer, sondern ein Kotlin-Compiler-Internal-Error.

Fix in diesem Paket:
- Root build.gradle.kts erweitert.
- Alle KotlinCompile-Tasks werden vorerst auf languageVersion/apiVersion 1.9 gesetzt.
- Dadurch wird der problematische FIR/K2-Analysepfad umgangen.
- Keine App-Funktion und kein Design wurde bewusst geändert.

Wichtig nach dem Entpacken:
1. Android Studio schließen.
2. Im Projektordner löschen, falls vorhanden:
   - .gradle
   - app/build
   - core/build
   - feature/*/build
   - ui/*/build
3. Android Studio öffnen.
4. File > Invalidate Caches / Restart.
5. Danach ausführen:
   .\gradlew clean :app:assembleDebug --stacktrace

Hinweis:
Die App-Datei BauPlannerAppMain.kt ist weiterhin sehr groß. Für die nächste Performance-Runde
sollte diese Haupt-Composable weiter aufgeteilt werden, weil genau solche großen Compose-Funktionen
Kotlin/FIR stark belasten.
