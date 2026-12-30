# Trainings-App

Eine Android-App zum Tracking von Krafttrainings-Workouts mit Muskeltracking, Satzverwaltung und Statistiken.

## Features

### Design
- Orange- und Violett-Farbschema (Dark Mode optimiert)
- Animierte Statistiken und Charts
- Gesture Controls für schnelles Logging

### Übungen & Muskelgruppen
- Vordefinierte Übungen für 7 Muskelgruppen (Brust, Rücken, Beine, Schultern, Arme, Bauch, Waden)
- Visuelle Muskelgruppen-Übersicht (Heatmap)
- Eigene Übungen erstellbar

### Trainingssätze
- Hinzufügen von Sätzen pro Übung
- Veränderbare Gewichts- und Wiederholungsanzeige
- RPE Tracking (Rate of Perceived Exertion, 1-10)

### Must-Have Features
- **Rest Timer**: Automatischer Countdown zwischen Sätzen
- **Personal Records (PRs)**: Automatische Erkennung von Bestleistungen
- **Übungs-Historie**: Vorherige Werte anzeigen

### Statistiken
- Gesamtanzahl Sätze
- Gesamtvolumen (Sätze × Wiederholungen × Gewicht)
- One-Rep-Max Berechnung (Epley Formel)
- Muskelgruppen-Statistiken

## Tech Stack

- **Sprache**: Kotlin
- **UI**: Jetpack Compose
- **Architektur**: MVVM (ViewModel)
- **Min SDK**: 26 (Android 8.0)
- **Target SDK**: 34 (Android 14)

## Projektstruktur

```
app/src/main/java/com/trainingsapp/
├── MainActivity.kt          # Hauptaktivität
├── data/
│   └── Exercise.kt          # Data Models & Exercise Library
├── ui/
│   ├── theme/
│   │   ├── Color.kt         # Orange/Violett Farbschema
│   │   └── Theme.kt         # Material Theme
│   └── WorkoutApp.kt        # Haupt-UI Composable
└── viewmodel/
    └── WorkoutViewModel.kt  # Workout-Logik
```

## Build

```bash
./gradlew assembleDebug
```

## Anforderungen

- Android Studio Hedgehog oder neuer
- JDK 17
- Gradle 8.7+
