BauPlanner FIX96 – Fehler-/Performance-Prüfung

Geprüft am hochgeladenen Stand „Bautagebuch letzter fix.zip“.

Wichtig:
- In dieser Umgebung konnte kein echter Gradle-Build laufen, weil der Gradle Wrapper die Distribution von services.gradle.org laden wollte und hier kein Internetzugriff besteht.
- Die Prüfung erfolgte deshalb statisch: Projektstruktur, Kotlin-Dateien, offensichtliche Klammer-/Package-Probleme, Suchprüfung nach zuletzt eingebauten Funktionen und Performance-Bremsen.

Gefunden / bestätigt:
- App-Sperre per BiometricPrompt ist vorhanden: MainActivity + Einstellung biometrischeAppSperreAktiv.
- Gespeicherte Projekt-Nachweis-PDFs mit Mehrfachauswahl/Löschen sind im ProjektNachweisTab vorhanden.
- Projektname im Projektdetail nutzt PrimaryOrange.
- Termin-Löschen aktualisiert naechsterTermin am Projekt und damit die Startseitenbasis.
- CSV Import/Export enthält erweiterte Kundenfelder.
- Material-Webbildsuche/SerpApi-Struktur ist vorhanden.
- Material-/Kalkulationsfelder sind in BauProjekt persistent vorhanden.

Geändert:
1) gradle.properties auf ein schnelleres Build-Profil gestellt:
   - Gradle/Kotlin inkrementell wieder aktiviert
   - Build Cache aktiviert
   - Parallelisierung aktiviert
   - Worker auf 4 gesetzt
   - Heap moderat auf 8 GB Gradle / 6 GB Kotlin gesetzt

2) Toter alter Material-Rechner-Code aus app/src/main/java/WartungNacharbeitUiPart2.kt entfernt.
   - Der alte Materialrechner war laut früherem Fix entfernt, lag aber noch ungenutzt im Code.
   - Keine Design- oder Funktionsänderung, da keine Stelle diesen Code aufgerufen hat.
   - Entlastet Kotlin/Compose-Kompilierung etwas.

Empfohlener Test in Android Studio:
1. Projekt öffnen.
2. Sync Now.
3. Erst nur diesen Task starten:
   .\gradlew :app:assembleDebug --stacktrace
4. Nicht sofort Clean Project machen.
5. Wenn es bei configuration cache Fehler gibt, testweise diese Zeile in gradle.properties auf false setzen:
   org.gradle.configuration-cache=false

Wenn der Build wieder bei :feature:project_management:compileDebugKotlin hängt:
- Nächster sinnvoller Schritt: ProjektDetailUi/ProjektNachweisTab/ProjektMaterialDialog weiter manuell aufteilen.
