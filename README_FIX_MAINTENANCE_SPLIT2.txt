BauPlanner Fix - Maintenance weiter aufgeteilt

Basis: Bautagebuch_FIX_REMOVE_RECHNER_PROJECT_SPLIT.zip

Geändert:
- feature/maintenance/src/main/java/com/example/bautagebuch/maintenance/WartungNacharbeitUiPart1.kt weiter verkleinert
- große Wartung/Nacharbeit-Dialog-Schritte aus WartungNacharbeitUiPart1.kt ausgelagert
- neu:
  - WartungNacharbeitDialogStepsA.kt
  - WartungNacharbeitDialogStepsB.kt
  - WartungNacharbeitDialogStepsC.kt

Nicht geändert:
- Materialrechner bleibt entfernt
- SerpApi/Materialbilder bleiben drin
- Aussehen und Funktion der Wartung/Nacharbeit sollen gleich bleiben
- Projektmaterial/Websuche bleibt unverändert

Test:
1. Projekt öffnen
2. Sync Now
3. Build > Assemble Project
4. Nicht Clean Project, außer Android Studio verlangt es ausdrücklich
