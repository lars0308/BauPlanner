FIX105 – Compilerfehler + CSV-Import

Geändert:
- WartungNacharbeitUiPart1.kt: zwei ungenutzte Compose-State-Variablen entfernt, die den Kotlin/FIR-Compiler bei der Analyse an der gemeldeten Stelle aus dem Tritt gebracht haben.
- gradle.properties: 32-GB-RAM-Profil stabilisiert (parallel aus, max. 2 Worker, mehr Heap für Gradle/Kotlin-Daemon).
- CSV-Kundenimport: Vorname und Nachname als eigene Importfelder ergänzt.
- CSV-Kundenimport: Wenn Firma/Kundenname leer ist, wird automatisch Vorname + Nachname als Kundenname verwendet.
- Import-Dialog: Kundenimport ist jetzt möglich, wenn Firmenname ODER Vorname/Nachname zugeordnet ist.

Nach dem Entpacken:
1. Android Studio schließen.
2. Im Projektordner optional .gradle/.kotlin/build-Ordner löschen, falls vorhanden.
3. Android Studio öffnen.
4. Terminal:
   .\gradlew --stop
   .\gradlew clean :app:assembleDebug --stacktrace
