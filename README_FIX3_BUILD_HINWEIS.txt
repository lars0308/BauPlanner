Bautagebuch_BUILDERRORS_FIXED_3

Aenderung:
- Gradle/Kotlin RAM-Einstellungen entschärft.
- org.gradle.parallel=false und org.gradle.workers.max=1 gesetzt, damit nicht mehrere schwere Module gleichzeitig RAM ziehen.
- Gradle-Heap kleiner, Kotlin-Daemon groesser, weil der Fehler bei compileDebugKotlin/GC overhead auftritt.

Wichtig zum Test:
1. Android Studio schließen.
2. Falls möglich PC neu starten oder mindestens alle OpenJDK/Gradle/Java Prozesse beenden.
3. Dieses Projekt öffnen.
4. Nicht Build > Assemble Project nehmen, sondern im Terminal:
   .\gradlew :app:assembleDebug --no-parallel --stacktrace
5. Wenn das erfolgreich ist, App per grünem Play Button starten.

Wenn es weiterhin bei :feature:project_management:compileDebugKotlin mit OutOfMemoryError scheitert,
muss als nächstes das project_management-Modul selbst weiter zerlegt werden.
