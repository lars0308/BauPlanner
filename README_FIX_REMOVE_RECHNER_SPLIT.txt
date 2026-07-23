BauPlanner Fix: Material-Rechner entfernt + project_management entlastet

Änderungen:
- Modul :feature:calculator entfernt (settings.gradle.kts + app/build.gradle.kts angepasst)
- Globaler Materialbereich nutzt jetzt nur noch die Materialverwaltung, ohne alten Rechner-Tab
- Neue Datei app/src/main/java/GlobalMaterialBereichUi.kt
- Wartung/Nacharbeit aus :feature:project_management in neues Modul :feature:maintenance verschoben
- MaterialRechnerProjektBox und ungenutzte Materialrechner-Helfer aus WartungNacharbeitUiPart2 entfernt

Ziel:
- weniger Compose/Kotlin-Code im project_management-Modul
- schnellerer Build
- keine Änderung am Aussehen der bestehenden Materialverwaltung / Projektverwaltung, außer dass der alte Material-Rechner entfernt ist

Testen:
1. ZIP als komplettes Projekt öffnen oder Dateien vollständig ersetzen.
2. local.properties mit SERPAPI_KEY beibehalten.
3. Sync Now.
4. Build > Assemble Project (nicht Clean, wenn nicht nötig).
