BauPlanner FIX94 - Fix93 weiter aufgeteilt

Diese Version basiert auf BauPlanner_FIX93_Ausgelagert_Alle.zip.
Die großen Dateien wurden weiter in kleinere .kt-Dateien zerlegt, ohne Funktionen absichtlich zu deaktivieren.

Eingebaute kleine Fixes:
- Gewerk / Frist wurde zu Terminbeschreibung geändert
- Beispiel-E-Mail email@beispiel.de im Projekt-Nachweis entfernt
- Uhrzeit-Picker nutzt gespeicherte Uhrzeit oder 08:00 statt aktuelle Uhrzeit

Einfügen:
1. Im Ordner app/src/main/java/com/example/bautagebuch/ alte BauPlanner-.kt-Dateien sichern oder löschen.
2. Alle .kt Dateien aus dieser ZIP genau in diesen Ordner kopieren.
3. Theme-Dateien Color.kt/Theme.kt/Type.kt bleiben in ui/theme.
4. Build > Clean Project, dann Build > Assemble Project.

Wichtig: Keine alten Backup-Dateien mit .kt-Endung im Ordner lassen.
