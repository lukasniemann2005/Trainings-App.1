package com.trainingsapp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.trainingsapp.data.*

class WorkoutViewModel : ViewModel() {
    var currentSession by mutableStateOf(WorkoutSession())
        private set
    
    var showAddExerciseDialog by mutableStateOf(false)
        private set
    
    var showRestTimer by mutableStateOf(false)
        private set
    
    var restTimerSeconds by mutableStateOf(0)
        private set
    
    var personalRecords by mutableStateOf<Map<String, Float>>(emptyMap())
        private set
    
    var workoutHistory by mutableStateOf<List<WorkoutSession>>(emptyList())
        private set
    
    // === CACHED WERTE (werden in updateSession aktualisiert) ===
    private var cachedExercisesInSession by mutableStateOf<Map<String, Int>>(emptyMap())
    private var cachedLastWeights by mutableStateOf<Map<String, Float>>(emptyMap())
    private var cachedMuscleGroupStats by mutableStateOf<Map<MuscleGroup, Int>>(emptyMap())
    private var historyIndex by mutableStateOf<Map<String, List<WorkoutSet>>>(emptyMap())
    
    // === BERECHNETE PROPERTIES (nur lesen, keine Side-Effects) ===
    val exercisesInSession: Map<String, Int> get() = cachedExercisesInSession
    val muscleGroupStats: Map<MuscleGroup, Int> get() = cachedMuscleGroupStats
    
    fun addExerciseToSession(exercise: Exercise) {
        val newSet = createNewSet(exercise.id)
        updateSession { it.copy(sets = it.sets + newSet) }
        showAddExerciseDialog = false
    }
    
    fun addSet(exerciseId: String) {
        val newSet = createNewSet(exerciseId)
        updateSession { it.copy(sets = it.sets + newSet) }
    }
    
    fun updateSet(setId: String, weight: Float, reps: Int, rpe: Int) {
        updateSession { session ->
            session.copy(
                sets = session.sets.map { set ->
                    if (set.id == setId) {
                        val isPR = checkPersonalRecord(set.exerciseId, weight)
                        set.copy(weight = weight, reps = reps, rpe = rpe, isPersonalRecord = isPR)
                    } else set
                }
            )
        }
    }
    
    fun removeSet(setId: String) {
        updateSession { it.copy(sets = it.sets.filter { set -> set.id != setId }) }
    }
    
    fun startRestTimer(seconds: Int) {
        restTimerSeconds = seconds
        showRestTimer = true
    }
    
    fun tickRestTimer() {
        if (restTimerSeconds > 0) {
            restTimerSeconds--
            if (restTimerSeconds == 0) {
                showRestTimer = false
            }
        }
    }
    
    fun closeRestTimer() {
        showRestTimer = false
        restTimerSeconds = 0
    }
    
    fun finishWorkout() {
        if (currentSession.sets.isNotEmpty()) {
            workoutHistory = workoutHistory + currentSession
            updatePersonalRecords()
            updateHistoryIndex()
            currentSession = WorkoutSession()
            updateCaches()
        }
    }
    
    fun showAddExerciseDialog() {
        showAddExerciseDialog = true
    }
    
    fun hideAddExerciseDialog() {
        showAddExerciseDialog = false
    }
    
    // Optimiert: Nutzt ExerciseLibrary Map für O(1) Lookup
    fun getExercise(exerciseId: String): Exercise? = ExerciseLibrary.getExercise(exerciseId)
    
    // Cached Last Weight für O(1) Access
    fun getLastWeight(exerciseId: String): Float = cachedLastWeights[exerciseId] ?: 0f
    
    // Optimiert: Nutzt History Index statt flatMap über alle Workouts
    fun getExerciseHistory(exerciseId: String): List<WorkoutSet> = historyIndex[exerciseId] ?: emptyList()
    
    fun calculateOneRepMax(weight: Float, reps: Int): Float {
        return weight * (1 + reps / WorkoutDefaults.EPEY_REP_DIVISOR)
    }
    
    // === PRIVATE HELPERS ===
    
    // DRY: Gemeinsame Set-Erstellung für addExerciseToSession und addSet
    private fun createNewSet(exerciseId: String): WorkoutSet {
        val setCount = currentSession.sets.count { it.exerciseId == exerciseId }
        return WorkoutSet(
            exerciseId = exerciseId,
            setNumber = setCount + 1,
            weight = getLastWeight(exerciseId),
            reps = WorkoutDefaults.DEFAULT_REPS,
            rpe = WorkoutDefaults.DEFAULT_RPE,
            restSeconds = WorkoutDefaults.DEFAULT_REST_SECONDS
        )
    }
    
    // Zentrale Update-Methode: aktualisiert Session UND alle Caches
    private fun updateSession(update: (WorkoutSession) -> WorkoutSession) {
        currentSession = update(currentSession)
        updateCaches()
    }
    
    // Berechnet alle Caches neu basierend auf currentSession
    private fun updateCaches() {
        cachedExercisesInSession = currentSession.sets
            .groupBy { it.exerciseId }
            .mapValues { it.value.size }
        
        cachedMuscleGroupStats = currentSession.sets
            .mapNotNull { ExerciseLibrary.getExercise(it.exerciseId) }
            .groupingBy { it.muscleGroup }
            .eachCount()
        
        // Last Weights nur für Übungen in aktueller Session aktualisieren
        val sessionExerciseIds = currentSession.sets.map { it.exerciseId }.toSet()
        cachedLastWeights = cachedLastWeights.filterKeys { it in sessionExerciseIds } +
            sessionExerciseIds.associateWith { exerciseId ->
                getExerciseHistory(exerciseId).firstOrNull()?.weight ?: 0f
            }
    }
    
    // Baut Index für schnelle History-Queries
    private fun updateHistoryIndex() {
        historyIndex = workoutHistory
            .flatMap { it.sets }
            .groupBy { it.exerciseId }
            .mapValues { (_, sets) -> sets.sortedByDescending { it.timestamp } }
    }
    
    private fun checkPersonalRecord(exerciseId: String, weight: Float): Boolean {
        val currentPR = personalRecords[exerciseId] ?: 0f
        return weight > currentPR
    }
    
    private fun updatePersonalRecords() {
        val newPRs = personalRecords.toMutableMap()
        currentSession.sets.forEach { set ->
            val currentPR = newPRs[set.exerciseId] ?: 0f
            if (set.weight > currentPR) {
                newPRs[set.exerciseId] = set.weight
            }
        }
        personalRecords = newPRs
    }
}
