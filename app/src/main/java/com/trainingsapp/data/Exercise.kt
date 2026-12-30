package com.trainingsapp.data

import androidx.compose.ui.graphics.Color
import com.trainingsapp.ui.theme.*

// === DEFAULT CONSTANTS ===
object WorkoutDefaults {
    const val DEFAULT_REPS = 10
    const val DEFAULT_RPE = 7
    const val DEFAULT_REST_SECONDS = 90
    const val MILLIS_PER_MINUTE = 60000L
    const val EPEY_REP_DIVISOR = 30f
}

enum class MuscleGroup(val displayName: String, val color: Color) {
    BRUST("Brust", MuscleBrust),
    RUECKEN("Rücken", MuscleRuecken),
    BEINE("Beine", MuscleBeine),
    SCHULTERN("Schultern", MuscleSchultern),
    ARME("Arme", MuscleArme),
    BAUCH("Bauch", MuscleBauch),
    WAENDE("Waden", MuscleWaden)
}

data class Exercise(
    val id: String,
    val name: String,
    val muscleGroup: MuscleGroup,
    val description: String = ""
)

data class WorkoutSet(
    val id: String = java.util.UUID.randomUUID().toString(),
    val exerciseId: String,
    val setNumber: Int,
    val weight: Float,
    val reps: Int,
    val rpe: Int = WorkoutDefaults.DEFAULT_RPE,
    val restSeconds: Int = WorkoutDefaults.DEFAULT_REST_SECONDS,
    val isPersonalRecord: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class WorkoutSession(
    val id: String = java.util.UUID.randomUUID().toString(),
    val date: Long = System.currentTimeMillis(),
    val sets: List<WorkoutSet> = emptyList(),
    val notes: String = ""
) {
    val totalSets: Int get() = sets.size
    
    // Cached Berechnungen für Performance
    val totalWeight: Float by lazy { sets.sumOf { it.weight * it.reps }.toFloat() }
    val totalReps: Int by lazy { sets.sumOf { it.reps } }
    val durationMinutes: Int by lazy {
        if (sets.isEmpty()) return@lazy 0
        val firstSet = sets.minByOrNull { it.timestamp } ?: return@lazy 0
        val lastSet = sets.maxByOrNull { it.timestamp } ?: return@lazy 0
        ((lastSet.timestamp - firstSet.timestamp) / WorkoutDefaults.MILLIS_PER_MINUTE).toInt()
    }
}

// Vordefinierte Übungen für verschiedene Muskelgruppen
object ExerciseLibrary {
    val exercises = listOf(
        // Brust
        Exercise("bench_press", "Bankdrücken", MuscleGroup.BRUST, "Hanteldrücken auf der Bank"),
        Exercise("incline_press", "Schrägbankdrücken", MuscleGroup.BRUST, "Drücken mit erhöhter Bank"),
        Exercise("fly", "Butterfly", MuscleGroup.BRUST, "Öffnen mit Kurzhanteln"),
        Exercise("push_up", "Liegestütz", MuscleGroup.BRUST, "Klassischer Liegestütz"),
        Exercise("dips", "Dips", MuscleGroup.BRUST, "Absenken zwischen parallelen Stangen"),
        
        // Rücken
        Exercise("pull_up", "Klimmzug", MuscleGroup.RUECKEN, "Auftiehen an der Stange"),
        Exercise("row", "Rudern", MuscleGroup.RUECKEN, "Hanteln rudern"),
        Exercise("lat_pulldown", "Latzug", MuscleGroup.RUECKEN, "Ablassen an der Maschine"),
        Exercise("deadlift", "Kreuzheben", MuscleGroup.RUECKEN, "Heben vom Boden"),
        Exercise("barbell_row", "Langhantel-Rudern", MuscleGroup.RUECKEN, "Rudern mit Langhantel"),
        
        // Beine
        Exercise("squat", "Kniebeuge", MuscleGroup.BEINE, "Kniebeugen mit Hantel"),
        Exercise("lunges", "Ausfallschritte", MuscleGroup.BEINE, "Schrittausfall"),
        Exercise("leg_press", "Beinpresse", MuscleGroup.BEINE, "Drücken mit Beinpresse"),
        Exercise("leg_curl", "Beinbeuger", MuscleGroup.BEINE, "Beugen am Beinbeuger"),
        Exercise("leg_extension", "Beinstrecker", MuscleGroup.BEINE, "Strecken am Beinstrecker"),
        Exercise("calf_raise", "Wadenheben", MuscleGroup.WAENDE, "Heben der Fersen"),
        
        // Schultern
        Exercise("shoulder_press", "Schulterdrücken", MuscleGroup.SCHULTERN, "Drücken über Kopf"),
        Exercise("lateral_raise", "Seitheben", MuscleGroup.SCHULTERN, "Heben zur Seite"),
        Exercise("front_raise", "Vorderstehen", MuscleGroup.SCHULTERN, "Heben nach vorne"),
        Exercise("shrug", "Schulterheben", MuscleGroup.SCHULTERN, "Hochziehen der Schultern"),
        
        // Arme
        Exercise("bicep_curl", "Bizepscurls", MuscleGroup.ARME, "Beugen der Arme"),
        Exercise("tricep_extension", "Trizepsstrecken", MuscleGroup.ARME, "Strecken der Arme"),
        Exercise("hammer_curl", "Hammercurls", MuscleGroup.ARME, "Curls mit neutralem Griff"),
        Exercise("tricep_dip", "Trizepsdips", MuscleGroup.ARME, "Dips für Trizeps"),
        
        // Bauch
        Exercise("crunch", "Crunches", MuscleGroup.BAUCH, "Bauchèbe"),
        Exercise("plank", "Plank", MuscleGroup.BAUCH, "Unterarmstütz"),
        Exercise("russian_twist", "Russische Drehung", MuscleGroup.BAUCH, "Drehen mit Gewicht"),
        Exercise("leg_raise", "Beinheben", MuscleGroup.BAUCH, "Heben der Beine im Liegen")
    )
    
    // Performance-Optimierung: Map für O(1) Lookup
    val exerciseMap: Map<String, Exercise> = exercises.associateBy { it.id }
    
    fun getExercise(id: String): Exercise? = exerciseMap[id]
}
