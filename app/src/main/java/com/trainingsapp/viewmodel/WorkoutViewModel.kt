package com.trainingsapp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.trainingsapp.data.*

class WorkoutViewModel : ViewModel() {
    var currentSession by mutableStateOf(WorkoutSession())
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
    
    fun selectExercise(exercise: Exercise) {
        selectedExercise = exercise
    }
    
    fun addExerciseToSession(exercise: Exercise) {
        val newSet = WorkoutSet(
            exerciseId = exercise.id,
            setNumber = currentSession.sets.count { it.exerciseId == exercise.id } + 1,
            weight = 0f,
            reps = 10,
            rpe = 7,
            restSeconds = 90
        )
        currentSession = currentSession.copy(
            sets = currentSession.sets + newSet
        )
        showAddExerciseDialog = false
    }
    
    fun updateSet(setId: String, weight: Float, reps: Int, rpe: Int) {
        currentSession = currentSession.copy(
            sets = currentSession.sets.map { set ->
                if (set.id == setId) {
                    // Prüfe auf Personal Record
                    val isPR = checkPersonalRecord(set.exerciseId, weight)
                    set.copy(weight = weight, reps = reps, rpe = rpe, isPersonalRecord = isPR)
                } else set
            }
        )
    }
    
    fun removeSet(setId: String) {
        currentSession = currentSession.copy(
            sets = currentSession.sets.filter { it.id != setId }
        )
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
            // Update Personal Records
            updatePersonalRecords()
            currentSession = WorkoutSession()
        }
    }
    
    fun showAddExerciseDialog() {
        showAddExerciseDialog = true
    }
    
    fun hideAddExerciseDialog() {
        showAddExerciseDialog = false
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
    
    fun getExerciseHistory(exerciseId: String): List<WorkoutSet> {
        return workoutHistory.flatMap { session ->
            session.sets.filter { it.exerciseId == exerciseId }
        }.sortedByDescending { it.timestamp }
    }
    
    fun getLastWeight(exerciseId: String): Float {
        return getExerciseHistory(exerciseId).firstOrNull()?.weight ?: 0f
    }
    
    fun calculateOneRepMax(weight: Float, reps: Int): Float {
        // Epley Formel: weight * (1 + reps/30)
        return weight * (1 + reps / 30f)
    }
    
    fun getMuscleGroupStats(): Map<MuscleGroup, Int> {
        val stats = mutableMapOf<MuscleGroup, Int>()
        currentSession.sets.forEach { set ->
            val exercise = ExerciseLibrary.exercises.find { it.id == set.exerciseId }
            exercise?.let { ex ->
                stats[ex.muscleGroup] = (stats[ex.muscleGroup] ?: 0) + 1
            }
        }
        return stats
    }
}
