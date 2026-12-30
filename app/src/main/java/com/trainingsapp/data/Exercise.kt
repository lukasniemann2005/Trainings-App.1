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
    val description: String = "",
    val primaryMuscles: List<String> = emptyList(),
    val secondaryMuscles: List<String> = emptyList(),
    val instructions: List<String> = emptyList()
)

// === SATZ-TYPEN ===
enum class SetType(val displayName: String, val color: Color) {
    NORMAL("Normal", Color(0xFF9E9E9E)),
    WARMUP("Warm-up", Color(0xFF4CAF50)),
    DROP_SET("Drop Set", Color(0xFFFF9800)),
    FAILURE("Failure", Color(0xFFF44336))
}

data class WorkoutSet(
    val id: String = java.util.UUID.randomUUID().toString(),
    val exerciseId: String,
    val setNumber: Int,
    val weight: Float,
    val reps: Int,
    val rpe: Int = WorkoutDefaults.DEFAULT_RPE,
    val restSeconds: Int = WorkoutDefaults.DEFAULT_REST_SECONDS,
    val isPersonalRecord: Boolean = false,
    val setType: SetType = SetType.NORMAL,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class WorkoutSession(
    val id: String = java.util.UUID.randomUUID().toString(),
    val date: Long = System.currentTimeMillis(),
    val sets: List<WorkoutSet> = emptyList(),
    val notes: String = ""
) {
    val totalSets: Int by lazy { sets.size }
    val totalWeight: Float by lazy { sets.sumOf { it.weight.toDouble() * it.reps }.toFloat() }
    val totalReps: Int by lazy { sets.sumOf { it.reps } }
    val durationMinutes: Int by lazy {
        if (sets.isEmpty()) return@lazy 0
        val firstSet = sets.minByOrNull { it.timestamp } ?: return@lazy 0
        val lastSet = sets.maxByOrNull { it.timestamp } ?: return@lazy 0
        ((lastSet.timestamp - firstSet.timestamp) / WorkoutDefaults.MILLIS_PER_MINUTE).toInt()
    }
}

// === ROUTINEN (gespeicherte Workout-Pläne) ===
data class RoutineExercise(
    val exerciseId: String,
    val sets: Int = 3,
    val reps: Int = WorkoutDefaults.DEFAULT_REPS,
    val weight: Float = 0f,
    val restSeconds: Int = WorkoutDefaults.DEFAULT_REST_SECONDS
)

data class WorkoutRoutine(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val exercises: List<RoutineExercise> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

// === ÜBUNGS-BIBLIOTHEK MIT DETAILLIERTEN INFOS ===
object ExerciseLibrary {
    val exercises = listOf(
        // ============ BRUST ============
        Exercise(
            id = "bench_press",
            name = "Bankdrücken",
            muscleGroup = MuscleGroup.BRUST,
            description = "Hanteldrücken auf der Bank",
            primaryMuscles = listOf("Brust (Pectoralis major)", "Trizeps"),
            secondaryMuscles = listOf("Vorderdelta", "Rücken (Latissimus)", "Unterarme"),
            instructions = listOf(
                "Auf der Bank auslegen, Füße fest am Boden",
                "Griff etwas breiter als schulterbreit",
                "Stange kontrolliert zur Brust absenken",
                "Brust leicht berühren lassen",
                "Explosiv nach oben drücken, Ellenbogen nicht durchstrecken"
            )
        ),
        Exercise(
            id = "incline_press",
            name = "Schrägbankdrücken",
            muscleGroup = MuscleGroup.BRUST,
            description = "Drücken mit erhöhter Bank",
            primaryMuscles = listOf("Obere Brust", "Vorderdelta", "Trizeps"),
            secondaryMuscles = listOf("Mittlere Brust", "Unterarme"),
            instructions = listOf(
                "Bank auf 30-45° Grad einstellen",
                "Füße stabil am Boden platzieren",
                "Hantel kontrolliert absenken",
                "Obere Brust spannen",
                "Kraftvoll nach oben drücken"
            )
        ),
        Exercise(
            id = "fly",
            name = "Butterfly",
            muscleGroup = MuscleGroup.BRUST,
            description = "Öffnen mit Kurzhanteln",
            primaryMuscles = listOf("Brust (Pectoralis major)"),
            secondaryMuscles = listOf("Vorderdelta", "Unterarme"),
            instructions = listOf(
                "Auf Bank oder Maschine auslegen",
                "Arme leicht gebeugt halten",
                "Hanteln langsam seitlich öffnen",
                "Brust dehnen bis zur Dehnung",
                "Kontrolliert zusammenführen"
            )
        ),
        Exercise(
            id = "push_up",
            name = "Liegestütz",
            muscleGroup = MuscleGroup.BRUST,
            description = "Klassischer Liegestütz",
            primaryMuscles = listOf("Brust", "Trizeps"),
            secondaryMuscles = listOf("Bauch", "Schultern", "Rücken"),
            instructions = listOf(
                "In Plank-Position gehen, Hände unter Schultern",
                "Körper bildet eine gerade Linie",
                "Ellenbogen beugen und absenken",
                "Brust fast den Boden berühren",
                "Kraftvoll nach oben drücken"
            )
        ),
        Exercise(
            id = "dips",
            name = "Dips",
            muscleGroup = MuscleGroup.BRUST,
            description = "Absenken zwischen parallelen Stangen",
            primaryMuscles = listOf("Untere Brust", "Trizeps"),
            secondaryMuscles = listOf("Vorderdelta", "Rücken"),
            instructions = listOf(
                "An den Stangen aufstützen, Arme gestreckt",
                "Körper leicht nach vorne lehnen für Brust-Fokus",
                "Kontrolliert absenken bis 90° Winkel",
                "Schultern nicht hochziehen",
                "Kraftvoll nach oben drücken"
            )
        ),
        
        // ============ RÜCKEN ============
        Exercise(
            id = "pull_up",
            name = "Klimmzug",
            muscleGroup = MuscleGroup.RUECKEN,
            description = "Auftiehen an der Stange",
            primaryMuscles = listOf("Rücken (Latissimus dorsi)", "Bizeps"),
            secondaryMuscles = listOf("Unterarme", "Schultern", "Bauch"),
            instructions = listOf(
                "An der Stange hängen, Arme gestreckt",
                "Griff etwas breiter als schulterbreit",
                "Bauch anspannen, Körper stabil",
                "Kontrolliert nach oben ziehen bis Kinn über Stange",
                "Langsam absenken in gestreckte Position"
            )
        ),
        Exercise(
            id = "row",
            name = "Rudern",
            muscleGroup = MuscleGroup.RUECKEN,
            description = "Hanteln rudern",
            primaryMuscles = listOf("Rücken (Mittlerer Rücken)", "Bizeps"),
            secondaryMuscles = listOf("Unterarme", "Hinterdelta"),
            instructions = listOf(
                "Oberkörper nach vorne beugen, Rücken gerade",
                "Hanteln hängen lassen, Arme gestreckt",
                "Ellenbogen nach hinten ziehen",
                "Schulterblätter zusammenziehen",
                "Kontrolliert zurück in Ausgangsposition"
            )
        ),
        Exercise(
            id = "lat_pulldown",
            name = "Latzug",
            muscleGroup = MuscleGroup.RUECKEN,
            description = "Ablassen an der Maschine",
            primaryMuscles = listOf("Rücken (Latissimus)", "Bizeps"),
            secondaryMuscles = listOf("Unterarme", "Hinterdelta"),
            instructions = listOf(
                "An der Maschine sitzt, Oberschenkel fixieren",
                "Stange breit greifen",
                "Stange zur Brust ziehen, Ellenbogen nach unten",
                "Schulterblätter nach hinten und unten",
                "Kontrolliert nach oben lassen"
            )
        ),
        Exercise(
            id = "deadlift",
            name = "Kreuzheben",
            muscleGroup = MuscleGroup.RUECKEN,
            description = "Heben vom Boden",
            primaryMuscles = listOf("Rücken (Erector spinae)", "Gesäß", "Beinbeuger"),
            secondaryMuscles = listOf("Unterarme", "Bauch", "Trapezius"),
            instructions = listOf(
                "Füße hüftbreit, Stange über dem Mittelfuß",
                "Rücken gerade, Bauch angespannt",
                "Stange greifen, Schultern über der Stange",
                "Mit den Beinen heben, Stange nah am Körper",
                "Oben Gesäß anspannen, nicht nach hinten lehnen"
            )
        ),
        Exercise(
            id = "barbell_row",
            name = "Langhantel-Rudern",
            muscleGroup = MuscleGroup.RUECKEN,
            description = "Rudern mit Langhantel",
            primaryMuscles = listOf("Rücken (Mittlerer Rücken)", "Bizeps"),
            secondaryMuscles = listOf("Unterarme", "Hinterdelta", "Unterer Rücken"),
            instructions = listOf(
                "Oberkörper ~45° nach vorne beugen",
                "Rücken absolut gerade halten",
                "Stange hängt vor den Füßen",
                "Stange zum Bauch ziehen, Ellenbogen eng am Körper",
                "Kontrolliert absetzen"
            )
        ),
        
        // ============ BEINE ============
        Exercise(
            id = "squat",
            name = "Kniebeuge",
            muscleGroup = MuscleGroup.BEINE,
            description = "Kniebeugen mit Hantel",
            primaryMuscles = listOf("Quadrizeps", "Gesäß", "Beinbeuger"),
            secondaryMuscles = listOf("Rücken (Erector spinae)", "Bauch", "Waden"),
            instructions = listOf(
                "Füße schulterbreit, Zehen leicht nach außen",
                "Stange auf dem oberen Rücken (nicht Nacken!)",
                "Bauch anspannen, Rücken gerade",
                "Kniebeuge bis Oberschenkel parallel zum Boden",
                "Knie zeigen in Zehenrichtung, Fersen am Boden"
            )
        ),
        Exercise(
            id = "lunges",
            name = "Ausfallschritte",
            muscleGroup = MuscleGroup.BEINE,
            description = "Schrittausfall",
            primaryMuscles = listOf("Quadrizeps", "Gesäß"),
            secondaryMuscles = listOf("Beinbeuger", "Waden", "Bauch"),
            instructions = listOf(
                "Aufrecht stehen, Füße hüftbreit",
                "Großen Schritt nach vorne machen",
                "Beide Knie auf 90° beugen",
                "Vorderes Knie über dem Fußknöchel",
                "Mit der hinteren Ferse nach vorne drücken"
            )
        ),
        Exercise(
            id = "leg_press",
            name = "Beinpresse",
            muscleGroup = MuscleGroup.BEINE,
            description = "Drücken mit Beinpresse",
            primaryMuscles = listOf("Quadrizeps", "Gesäß"),
            secondaryMuscles = listOf("Beinbeuger", "Waden"),
            instructions = listOf(
                "Auf der Maschine sitzt, Rücken an der Lehne",
                "Füße schulterbreit auf der Plattform",
                "Sicherungshebel lösen",
                "Plattform kontrolliert absenken bis 90° Knie",
                "Kraftvoll zurückdrücken, Knie nicht durchstrecken"
            )
        ),
        Exercise(
            id = "leg_curl",
            name = "Beinbeuger",
            muscleGroup = MuscleGroup.BEINE,
            description = "Beugen am Beinbeuger",
            primaryMuscles = listOf("Beinbeuger (Hamstrings)"),
            secondaryMuscles = listOf("Waden", "Gesäß"),
            instructions = listOf(
                "Auf der Maschine liegt oder sitzt",
                "Rollenpolster hinter den Waden positionieren",
                "Kontrolliert die Fersen zum Gesäß ziehen",
                "Kurz halten am obersten Punkt",
                "Langsam zurück in Ausgangsposition"
            )
        ),
        Exercise(
            id = "leg_extension",
            name = "Beinstrecker",
            muscleGroup = MuscleGroup.BEINE,
            description = "Strecken am Beinstrecker",
            primaryMuscles = listOf("Quadrizeps"),
            secondaryMuscles = listOf("Hüftbeuger"),
            instructions = listOf(
                "Auf der Maschine sitzt, Rückenlehne verstellen",
                "Rollenpolster vor den Unterschenkeln",
                "Beine kontrolliert nach oben strecken",
                "Kurz am obersten Punkt halten",
                "Langsam absenken, nicht fallen lassen"
            )
        ),
        Exercise(
            id = "calf_raise",
            name = "Wadenheben",
            muscleGroup = MuscleGroup.WAENDE,
            description = "Heben der Fersen",
            primaryMuscles = listOf("Waden (Gastrocnemius, Soleus)"),
            secondaryMuscles = listOf("Unterarme", "Bauch"),
            instructions = listOf(
                "Aufrecht stehen oder an Maschine",
                "Vor dem Fußballen auf eine Kante stellen",
                "Fersen langsam nach unten senken (Dehnung)",
                "Dann auf die Zehenspitzen hochheben",
                "Oben kurz halten, kontrolliert absenken"
            )
        ),
        
        // ============ SCHULTERN ============
        Exercise(
            id = "shoulder_press",
            name = "Schulterdrücken",
            muscleGroup = MuscleGroup.SCHULTERN,
            description = "Drücken über Kopf",
            primaryMuscles = listOf("Schultern (Deltoideus)", "Trizeps"),
            secondaryMuscles = listOf("Obere Brust", "Trapezius", "Bauch"),
            instructions = listOf(
                "Im Stehen oder Sitzen, Hanteln auf Schulterhöhe",
                "Bauch anspannen, Rücken gerade",
                "Hanteln über den Kopf drücken",
                "Oben Arme fast gestreckt, nicht überstrecken",
                "Kontrolliert zurück auf Schulterhöhe"
            )
        ),
        Exercise(
            id = "lateral_raise",
            name = "Seitheben",
            muscleGroup = MuscleGroup.SCHULTERN,
            description = "Heben zur Seite",
            primaryMuscles = listOf("Seitlicher Delta (Schulter)"),
            secondaryMuscles = listOf("Trapezius", "Unterarme"),
            instructions = listOf(
                "Aufrecht stehen, Hanteln neben den Oberschenkeln",
                "Arme leicht gebeugt halten",
                "Hanteln seitlich bis auf Schulterhöhe heben",
                "Ellenbogen leicht nach vorne zeigen",
                "Kontrolliert absenken"
            )
        ),
        Exercise(
            id = "front_raise",
            name = "Vorderstehen",
            muscleGroup = MuscleGroup.SCHULTERN,
            description = "Heben nach vorne",
            primaryMuscles = listOf("Vorderer Delta (Schulter)"),
            secondaryMuscles = listOf("Obere Brust", "Trapezius"),
            instructions = listOf(
                "Aufrecht stehen, Hanteln vor den Oberschenkeln",
                "Arme gestreckt oder leicht gebeugt",
                "Hanteln nach vorne bis auf Schulterhöhe heben",
                "Nicht zu hoch heben (Schulterblatt Stabilisieren)",
                "Kontrolliert absenken"
            )
        ),
        Exercise(
            id = "shrug",
            name = "Schulterheben",
            muscleGroup = MuscleGroup.SCHULTERN,
            description = "Hochziehen der Schultern",
            primaryMuscles = listOf("Trapezius (obere Fasern)"),
            secondaryMuscles = listOf("Unterarme", "Hinterdelta"),
            instructions = listOf(
                "Aufrecht stehen, Hanteln in den Händen",
                "Arme gestreckt hanging",
                "Schultern direkt nach oben ziehen (nicht rotieren)",
                "Oben kurz halten, Spannen",
                "Langsam absenken"
            )
        ),
        
        // ============ ARME ============
        Exercise(
            id = "bicep_curl",
            name = "Bizepscurls",
            muscleGroup = MuscleGroup.ARME,
            description = "Beugen der Arme",
            primaryMuscles = listOf("Bizeps"),
            secondaryMuscles = listOf("Unterarme", "Vorderdelta"),
            instructions = listOf(
                "Aufrecht stehen, Hanteln in den Händen",
                "Ellenbogen eng am Körper fixieren",
                "Unterarme nach oben beugen",
                "Oben Bizeps vollständig kontrahieren",
                "Kontrolliert absenken, nicht schwingen"
            )
        ),
        Exercise(
            id = "tricep_extension",
            name = "Trizepsstrecken",
            muscleGroup = MuscleGroup.ARME,
            description = "Strecken der Arme",
            primaryMuscles = listOf("Trizeps"),
            secondaryMuscles = listOf("Unterarme"),
            instructions = listOf(
                "Über dem Kopf oder seitlich, Hantel halten",
                "Oberarme stillhalten, nur Unterarme bewegen",
                "Unterarme hinter den Kopf beugen",
                "Dann Arme wieder strecken",
                "Kontrolliert, kein Schwung"
            )
        ),
        Exercise(
            id = "hammer_curl",
            name = "Hammercurls",
            muscleGroup = MuscleGroup.ARME,
            description = "Curls mit neutralem Griff",
            primaryMuscles = listOf("Bizeps", "Brachialis", "Unterarme"),
            secondaryMuscles = listOf("Vorderdelta"),
            instructions = listOf(
                "Hanteln mit neutralem Griff (Handflächen zeigen aufeinander)",
                "Ellenbogen eng am Körper",
                "Unterarme nach oben beugen",
                "Oben kurz halten",
                "Kontrolliert absenken"
            )
        ),
        Exercise(
            id = "tricep_dip",
            name = "Trizepsdips",
            muscleGroup = MuscleGroup.ARME,
            description = "Dips für Trizeps",
            primaryMuscles = listOf("Trizeps"),
            secondaryMuscles = listOf("Brust", "Vorderdelta"),
            instructions = listOf(
                "An Parallelen Stühlen oder Bank rand stehen",
                "Körper leicht nach vorne gelehnt für Trizeps-Fokus",
                "Kontrolliert absenken bis 90° Ellenbogen",
                "Schultern nicht hochziehen",
                "Kraftvoll nach oben drücken"
            )
        ),
        
        // ============ BAUCH ============
        Exercise(
            id = "crunch",
            name = "Crunches",
            muscleGroup = MuscleGroup.BAUCH,
            description = "Bauchèbe",
            primaryMuscles = listOf("Gerader Bauchmuskel (Rectus abdominis)"),
            secondaryMuscles = listOf("Hüftbeuger", "Schräge Bauchmuskeln"),
            instructions = listOf(
                "Auf dem Rücken liegen, Knie gebeugt, Füße am Boden",
                "Hände hinter dem Kopf oder auf der Brust",
                "Oberkörper kurz anheben (Schulterblätter vom Boden)",
                "Bauch anspannen, nicht am Nacken ziehen",
                "Kontrolliert zurücklegen"
            )
        ),
        Exercise(
            id = "plank",
            name = "Plank",
            muscleGroup = MuscleGroup.BAUCH,
            description = "Unterarmstütz",
            primaryMuscles = listOf("Gerader Bauchmuskel", "Quere Bauchmuskeln"),
            secondaryMuscles = listOf("Schultern", "Rücken", "Gesäß"),
            instructions = listOf(
                "Auf Unterarme und Zehenspitzen abstützen",
                "Körper bildet eine gerade Linie von Kopf bis Fersen",
                "Bauch und Gesäß anspannen",
                "Nicht durchhängen lassen oder Gesäß hochstrecken",
                "Gleichmäßig atmen, Position halten"
            )
        ),
        Exercise(
            id = "russian_twist",
            name = "Russische Drehung",
            muscleGroup = MuscleGroup.BAUCH,
            description = "Drehen mit Gewicht",
            primaryMuscles = listOf("Schräge Bauchmuskeln (Obliques)"),
            secondaryMuscles = listOf("Gerader Bauchmuskel", "Hüftbeuger"),
            instructions = listOf(
                "Im Sitzen, Oberkörper leicht nach hinten lehnen",
                "Füße am Boden oder in der Luft",
                "Gewicht (Hantel/Kettlebell) mit beiden Händen halten",
                "Oberkörper kontrolliert von Seite zu Seite drehen",
                "Bauch angespannt halten, nicht mit den Hüften schwingen"
            )
        ),
        Exercise(
            id = "leg_raise",
            name = "Beinheben",
            muscleGroup = MuscleGroup.BAUCH,
            description = "Heben der Beine im Liegen",
            primaryMuscles = listOf("Unterer Bauch", "Hüftbeuger"),
            secondaryMuscles = listOf("Gerader Bauchmuskel", "Quadrizeps"),
            instructions = listOf(
                "Auf dem Rücken liegen, Arme neben dem Körper",
                "Beine gestreckt oder leicht gebeugt",
                "Beine kontrolliert anheben bis 90° zur Körper",
                "Unterer Rücken am Boden halten (nicht abheben!)",
                "Kontrolliert absenken ohne Schwung"
            )
        )
    )
    
    // Performance-Optimierung: Map für O(1) Lookup
    val exerciseMap: Map<String, Exercise> = exercises.associateBy { it.id }
    
    fun getExercise(id: String): Exercise? = exerciseMap[id]
}
