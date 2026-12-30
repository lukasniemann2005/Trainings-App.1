package com.trainingsapp.data

enum class MuscleGroup(val displayName: String, val color: androidx.compose.ui.graphics.Color) {
    BRUST("Brust", androidx.compose.ui.graphics.Color(0xFFFF6B35)),
    RUECKEN("Rücken", androidx.compose.ui.graphics.Color(0xFF9B5DE5)),
    BEINE("Beine", androidx.compose.ui.graphics.Color(0xFFFF8C61)),
    SCHULTERN("Schultern", androidx.compose.ui.graphics.Color(0xFFB983F0)),
    ARME("Arme", androidx.compose.ui.graphics.Color(0xFFE55A2B)),
    BAUCH("Bauch", androidx.compose.ui.graphics.Color(0xFF7B3FB8)),
    WAENDE("Waden", androidx.compose.ui.graphics.Color(0xFFFFB983))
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
    val rpe: Int = 7, // Rate of Perceived Exertion (1-10)
    val restSeconds: Int = 90,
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
    val totalWeight: Float get() = sets.sumOf { it.weight * it.reps }.toFloat()
    val totalReps: Int get() = sets.sumOf { it.reps }
    val durationMinutes: Int get() {
        if (sets.isEmpty()) return 0
        val firstSet = sets.minByOrNull { it.timestamp } ?: return 0
        val lastSet = sets.maxByOrNull { it.timestamp } ?: return 0
        return ((lastSet.timestamp - firstSet.timestamp) / 60000).toInt()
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
}
