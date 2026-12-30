package com.trainingsapp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.trainingsapp.data.*

class WorkoutViewModel : ViewModel() {
    var currentSession by mutableStateOf( WorkoutSession())
        private set
    
    var selectedExercise by mutableStateOf<Exercise?>(null)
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
    
    // Cached Werte für Performance
    private var cachedExercisesInSession by mutableStateOf<Map<String, Int>>(emptyMap())
    private var cachedLastWeights by mutableStateOf<Map<String, Float>>(emptyMap())
    
    // Berechnete Properties mit Caching
    val exercisesInSession: Map<String, Int>
        get() {
            if (cachedExercisesInSession.isEmpty() && currentSession.sets.isNotEmpty()) {
                cachedExercisesInSession = currentSession.sets
                    .groupBy { it.exerciseId }
                    .mapValues { it.value.size }
            }
            return cachedExercisesInSession
        }
    
    val muscleGroupStats: Map<MuscleGroup, Int>
        get() {
            val stats = mutableMapOf<MuscleGroup, Int>()
            currentSession.sets.forEach { set ->
                ExerciseLibrary.getExercise(set.exerciseId)?.let { ex ->
                    stats[ex.muscleGroup] = (stats[ex.muscleGroup] ?: 0) + 1
                }
            }
            return stats
        }
    
    fun selectExercise(exercise: Exercise) {
        selectedExercise = exercise
    }
    
    fun addExerciseToSession(exercise: Exercise) {
        val newSet = WorkoutSet(
            exerciseId = exercise.id,
            setNumber = currentSession.sets.count { it.exerciseId == exercise.id } + 1,
            weight = getLastWeight(exercise.id),
            reps = 10,
            rpe = 7,
            restSeconds = 90
        )
        updateSession { it.copy(sets = it.sets + newSet) }
        showAddExerciseDialog = false
        invalidateCaches()
    }
    
    // NEU: Fehlende addSet Methode (Bug #2 behoben)
    fun addSet(exerciseId: String) {
        val setCount = currentSession.sets.count { it.exerciseId == exerciseId }
        val newSet = WorkoutSet(
            exerciseId = exerciseId,
            setNumber = setCount + 1,
            weight = getLastWeight(exerciseId),
            reps = 10,
            rpe = 7,
            restSeconds = 90
        )
        updateSession { it.copy(sets = it.sets + newSet) }
        invalidateCaches()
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
        invalidateCaches()
    }
    
    fun removeSet(setId: String) {
        updateSession { it.copy(sets = it.sets.filter { set -> set.id != setId }) }
        invalidateCaches()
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
            currentSession = WorkoutSession()
            invalidateCaches()
        }
    }
    
    fun showAddExerciseDialog() {
        showAddExerciseDialog = true
    }
    
    fun hideAddExerciseDialog() {
        showAddExerciseDialog = false
    }
    
    // Optimiert: Nutzt ExerciseLibrary Map statt linearer Suche
    fun getExercise(exerciseId: String): Exercise? = ExerciseLibrary.getExercise(exerciseId)
    
    // Optimiert: Cached Last Weights
    fun getLastWeight(exerciseId: String): Float {
        return cachedLastWeights[exerciseId] ?: run {
            val weight = getExerciseHistory(exerciseId).firstOrNull()?.weight ?: 0f
            cachedLastWeights = cachedLastWeights + (exerciseId to weight)
            weight
        }
    }
    
    fun getExerciseHistory(exerciseId: String): List<WorkoutSet> {
        return workoutHistory.flatMap { session ->
            session.sets.filter { it.exerciseId == exerciseId }
        }.sortedByDescending { it.timestamp }
    }
    
    fun calculateOneRepMax(weight: Float, reps: Int): Float {
        return weight * (1 + reps / 30f)
    }
    
    // Helper Methods
    private fun updateSession(update: (WorkoutSession) -> WorkoutSession) {
        currentSession = update(currentSession)
    }
    
    private fun invalidateCaches() {
        cachedExercisesInSession = emptyMap()
        cachedLastWeights = emptyMap()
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
