FIX97 Compiler/Performance

- Kotlin von 2.2.10 auf 2.2.20 gehoben.
- Kotlin-Android Plugin sauber ergänzt; Compose-Compiler Plugin getrennt angewendet.
- Compose buildFeatures in Modulen aktiviert.
- Projektinterne .kotlin/.gradle/build-Caches aus ZIP entfernt.
- Configuration Cache und Kotlin Incremental Compile temporär deaktiviert, damit der Kotlin-FIR-Compilerfehler nicht aus kaputten inkrementellen Zuständen wiederkommt.

Nach dem Entpacken in Android Studio bitte einmal:
File > Invalidate Caches / Restart
Dann:
./gradlew clean :app:assembleDebug --stacktrace
