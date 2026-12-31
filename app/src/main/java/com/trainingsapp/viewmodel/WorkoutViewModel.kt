package com.trainingsapp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trainingsapp.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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
    
    var routines by mutableStateOf<List<WorkoutRoutine>>(emptyList())
        private set
    
    var customExercises by mutableStateOf<List<Exercise>>(emptyList())
        private set
    
    // === GAMIFICATION ===
    var totalXP by mutableStateOf(0)
        private set
    
    fun getCurrentLevel(): Int = totalXP / 100 + 1
    
    fun getXPForNextLevel(): Int = (getCurrentLevel()) * 100
    
    fun getMilestones(): List<Pair<String, Boolean>> {
        val streak = cachedStreak
        return listOf(
            "Erstes Workout" to (workoutHistory.size >= 1),
            "10 Workouts" to (workoutHistory.size >= 10),
            "50 Workouts" to (workoutHistory.size >= 50),
            "100 Workouts" to (workoutHistory.size >= 100),
            "7-Tage Streak" to (streak >= 7),
            "30-Tage Streak" to (streak >= 30)
        )
    }
    
    fun addXP(amount: Int) {
        totalXP += amount
    }
    
    // Map für O(1) Lookup der custom exercises (wird bei Änderung neu erstellt)
    private var customExercisesMap by mutableStateOf<Map<String, Exercise>>(emptyMap())
    
    // === CACHED WERTE ===
    private var cachedExercisesInSession by mutableStateOf<Map<String, Int>>(emptyMap())
    private var cachedLastWeights by mutableStateOf<Map<String, Float>>(emptyMap())
    private var cachedMuscleGroupStats by mutableStateOf<Map<MuscleGroup, Int>>(emptyMap())
    private var historyIndex by mutableStateOf<Map<String, List<WorkoutSet>>>(emptyMap())
    private var cachedSetsByExercise by mutableStateOf<Map<String, List<WorkoutSet>>>(emptyMap())
    private var cachedExerciseIdList by mutableStateOf<List<String>>(emptyList())
    
    // === TIMER COROUTINE ===
    private var restTimerJob: Job? = null
    
    // === BERECHNETE PROPERTIES ===
    val exercisesInSession: Map<String, Int> get() = cachedExercisesInSession
    val muscleGroupStats: Map<MuscleGroup, Int> get() = cachedMuscleGroupStats
    val exerciseIdList: List<String> get() = cachedExerciseIdList
    
    // Sets gruppiert nach exerciseId für O(1) Access in UI
    fun getSetsForExercise(exerciseId: String): List<WorkoutSet> = cachedSetsByExercise[exerciseId] ?: emptyList()
    
    fun addExerciseToSession(exercise: Exercise) {
        val newSet = createNewSet(exercise.id)
        updateSession({ it.copy(sets = it.sets + newSet) }, recalculateCaches = true)
        showAddExerciseDialog = false
    }
    
    fun addSet(exerciseId: String) {
        val newSet = createNewSet(exerciseId)
        updateSession({ it.copy(sets = it.sets + newSet) }, recalculateCaches = true)
    }
    
    fun updateSet(setId: String, weight: Float, reps: Int, rpe: Int) {
        // Wert-Update: Keine Cache-Neuberechnung nötig (Structur unverändert)
        var validUpdate = false
        updateSession({ session ->
            session.copy(
                sets = session.sets.map { set ->
                    if (set.id == setId) {
                        // PR nur setzen wenn weight > current PR, nie zurücksetzen
                        val currentPR = personalRecords[set.exerciseId] ?: 0f
                        val isPR = set.isPersonalRecord || weight > currentPR
                        validUpdate = weight > 0 && reps > 0
                        set.copy(weight = weight, reps = reps, rpe = rpe, isPersonalRecord = isPR)
                    } else set
                }
            )
        }, recalculateCaches = false)
        if (validUpdate) addXP(10) // 10 XP nur bei gültigen Werten
    }
    
    fun updateSetType(setId: String, setType: SetType) {
        updateSession({ session ->
            session.copy(
                sets = session.sets.map { set ->
                    if (set.id == setId) set.copy(setType = setType) else set
                }
            )
        }, recalculateCaches = false)
    }
    
    fun updateSetNote(setId: String, note: String) {
        updateSession({ session ->
            session.copy(
                sets = session.sets.map { set ->
                    if (set.id == setId) set.copy(note = note) else set
                }
            )
        }, recalculateCaches = false)
    }
    
    fun removeSet(setId: String) {
        updateSession({ it.copy(sets = it.sets.filter { set -> set.id != setId }) }, recalculateCaches = true)
    }
    
    // === TIMER: Lokaler Counter in Coroutine ===
    fun startRestTimer(seconds: Int) {
        restTimerJob?.cancel()
        restTimerSeconds = seconds
        showRestTimer = true
        restTimerJob = viewModelScope.launch {
            var remaining = seconds
            while (isActive && remaining > 0) {
                delay(1000)
                remaining--
                restTimerSeconds = remaining
            }
            showRestTimer = false
            restTimerSeconds = 0
        }
    }
    
    fun closeRestTimer() {
        restTimerJob?.cancel()
        restTimerJob = null
        showRestTimer = false
        restTimerSeconds = 0
    }
    
    override fun onCleared() {
        restTimerJob?.cancel()
        super.onCleared()
    }
    
    fun finishWorkout() {
        if (currentSession.sets.isNotEmpty()) {
            workoutHistory = workoutHistory + currentSession
            updatePersonalRecords()
            updateHistoryIndex()
            currentSession = WorkoutSession()
            updateCaches()
            addXP(50) // 50 XP pro Workout
        }
    }
    
    fun showAddExerciseDialog() {
        showAddExerciseDialog = true
    }
    
    fun hideAddExerciseDialog() {
        showAddExerciseDialog = false
    }
    
    fun getExercise(exerciseId: String): Exercise? {
        return ExerciseLibrary.getExercise(exerciseId) ?: customExercisesMap[exerciseId]
    }
    
    fun getLastWeight(exerciseId: String): Float = cachedLastWeights[exerciseId] ?: 0f
    
    fun getExerciseHistory(exerciseId: String): List<WorkoutSet> = historyIndex[exerciseId] ?: emptyList()
    
    fun calculateOneRepMax(weight: Float, reps: Int): Float {
        return weight * (1 + reps / WorkoutDefaults.EPLEY_REP_DIVISOR)
    }
    
    // === ROUTINEN-VERWALTUNG ===
    fun saveRoutine(routine: WorkoutRoutine) {
        routines = routines + routine
    }
    
    fun deleteRoutine(routineId: String) {
        routines = routines.filter { it.id != routineId }
    }
    
    fun startRoutine(routine: WorkoutRoutine) {
        // Routine als neue Session starten — alle Übungen hinzufügen
        val allSets = mutableListOf<WorkoutSet>()
        routine.exercises.forEach { routineEx ->
            val exercise = getExercise(routineEx.exerciseId) ?: return@forEach
            repeat(routineEx.sets) { setIdx ->
                allSets.add(WorkoutSet(
                    exerciseId = routineEx.exerciseId,
                    setNumber = setIdx + 1,
                    weight = routineEx.weight,
                    reps = routineEx.reps,
                    rpe = WorkoutDefaults.DEFAULT_RPE,
                    restSeconds = routineEx.restSeconds
                ))
            }
        }
        if (allSets.isNotEmpty()) {
            currentSession = WorkoutSession(sets = allSets)
            updateCaches()
        }
    }
    
    // === HISTORIE ===
    fun getRecentSessions(limit: Int = 10): List<WorkoutSession> {
        return workoutHistory.sortedByDescending { it.date }.take(limit)
    }
    
    // === FORTSCHRITTSDATEN für Charts ===
    fun getProgressData(exerciseId: String): List<Pair<Long, Float>> {
        val millisPerDay = WorkoutDefaults.MILLIS_PER_DAY
        return getExerciseHistory(exerciseId)
            .groupBy { it.timestamp / millisPerDay }
            .map { (day, sets) ->
                val maxWeight = sets.maxOfOrNull { it.weight } ?: 0f
                day * millisPerDay to maxWeight
            }
            .sortedBy { it.first }
    }
    
    // === VOLUME-TREND für Gesamtvolumen über Zeit ===
    fun getVolumeTrendData(limit: Int = 20): List<Pair<Long, Float>> {
        return workoutHistory
            .sortedBy { it.date }
            .takeLast(limit)
            .map { session ->
                session.date to session.totalWeight
            }
    }
    
    // === CUSTOM EXERCISES ===
    fun addCustomExercise(exercise: Exercise) {
        val updated = exercise.copy(isCustom = true)
        customExercises = customExercises + updated
        customExercisesMap = customExercisesMap + (updated.id to updated)
    }
    
    fun deleteCustomExercise(exerciseId: String) {
        customExercises = customExercises.filter { it.id != exerciseId }
        customExercisesMap = customExercisesMap - exerciseId
    }
    
    fun getAllExercises(): List<Exercise> {
        return ExerciseLibrary.exercises + customExercises
    }
    
    // === WORKOUT TIME HEATMAP ===
    // Aggregiert Workouts nach Wochentag (0=So, 6=Sa) und Stunde (0-23)
    // Rückgabe: Map<Pair<Int, Int>, Float> (wochentag, stunde) -> trainingsdauer in Minuten
    fun getWorkoutTimeHeatmap(): Map<Pair<Int, Int>, Float> {
        val cal = java.util.Calendar.getInstance()
        val result = mutableMapOf<Pair<Int, Int>, Float>()
        
        workoutHistory.forEach { session ->
            cal.timeInMillis = session.date
            val dayOfWeek = cal.get(java.util.Calendar.DAY_OF_WEEK) - 1 // 0=So, 6=Sa
            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val key = Pair(dayOfWeek, hour)
            val duration = session.durationMinutes.toFloat()
            result[key] = (result[key] ?: 0f) + duration
        }
        
        return result
    }
    
    // === CSV EXPORT ===
    private fun escapeCsv(value: String): String {
        return "\"" + value.replace("\"", "\"\"") + "\""
    }
    
    fun exportHistoryToCsv(): String {
        val sb = StringBuilder()
        sb.append("Datum,Übung,Satz,Gewicht(kg),Wiederholungen,RPE,Satz-Typ,Notiz\n")
        val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.GERMANY)
        workoutHistory.sortedByDescending { it.date }.forEach { session ->
            val dateStr = dateFormat.format(java.util.Date(session.date))
            session.sets.forEach { set ->
                val exerciseName = getExercise(set.exerciseId)?.name ?: set.exerciseId
                sb.append("${escapeCsv(dateStr)},${escapeCsv(exerciseName)},${set.setNumber},${set.weight},${set.reps},${set.rpe},${escapeCsv(set.setType.displayName)},${escapeCsv(set.note)}\n")
            }
        }
        return sb.toString()
    }
    
    // === STREAKS (gecacht für Performance) ===
    private var cachedStreak by mutableStateOf(0)
    
    fun getCurrentStreak(): Int = cachedStreak
    
    private fun calculateStreak(): Int {
        if (workoutHistory.isEmpty()) return 0
        
        val cal = java.util.Calendar.getInstance()
        val today = cal.get(java.util.Calendar.DAY_OF_YEAR)
        val todayYear = cal.get(java.util.Calendar.YEAR)
        
        // Letztes Trainingstag
        val lastWorkoutTimestamp = workoutHistory.maxOfOrNull { it.date } ?: return 0
        cal.timeInMillis = lastWorkoutTimestamp
        val lastWorkoutDay = cal.get(java.util.Calendar.DAY_OF_YEAR)
        val lastWorkoutYear = cal.get(java.util.Calendar.YEAR)
        
        // Streak ist 0 wenn letztes Training nicht heute oder gestern war
        // Schaltjahre berücksichtigen
        val yesterdayCal = java.util.Calendar.getInstance()
        yesterdayCal.timeInMillis = System.currentTimeMillis() - WorkoutDefaults.MILLIS_PER_DAY
        val yesterday = yesterdayCal.get(java.util.Calendar.DAY_OF_YEAR)
        val yesterdayYear = yesterdayCal.get(java.util.Calendar.YEAR)
        
        val isTodayOrYesterday = (lastWorkoutDay == today && lastWorkoutYear == todayYear) ||
            (lastWorkoutDay == yesterday && lastWorkoutYear == yesterdayYear)
        if (!isTodayOrYesterday) return 0
        
        // Streak von letztem Trainingstag rückwärts zählen
        val sortedDays = workoutHistory
            .map { session ->
                cal.timeInMillis = session.date
                cal.get(java.util.Calendar.DAY_OF_YEAR) to cal.get(java.util.Calendar.YEAR)
            }
            .distinct()
            .sortedBy { it.second * 1000 + it.first }
        
        var streak = 0
        var prevDay: Int? = null
        var prevYear: Int? = null
        for ((day, year) in sortedDays.reversed()) {
            if (prevDay == null) {
                streak = 1
                prevDay = day
                prevYear = year
            } else {
                // Vorheriger Tag mit Schaltjahr-Berücksichtigung
                val prevCal = java.util.Calendar.getInstance()
                prevCal.set(prevYear ?: todayYear, cal.get(java.util.Calendar.MONTH), prevDay ?: today)
                prevCal.add(java.util.Calendar.DAY_OF_YEAR, -1)
                val expectedPrevDay = prevCal.get(java.util.Calendar.DAY_OF_YEAR)
                val expectedPrevYear = prevCal.get(java.util.Calendar.YEAR)
                if (day == expectedPrevDay && year == expectedPrevYear) {
                    streak++
                    prevDay = day
                    prevYear = year
                } else {
                    break
                }
            }
        }
        return streak
    }
    
    // === PLATE CALCULATOR ===
    fun calculatePlates(totalWeight: Float, barWeight: Float = 20f): Map<Float, Int> {
        val remaining = totalWeight - barWeight
        if (remaining <= 0) return emptyMap()
        
        val plateSizes = listOf(25f, 20f, 15f, 10f, 5f, 2.5f, 1.25f)
        val result = mutableMapOf<Float, Int>()
        var remainingPerSide = remaining / 2
        
        for (plate in plateSizes) {
            val count = ((remainingPerSide + 0.001f) / plate).toInt() // +0.001 für Float-Rundung
            if (count > 0) {
                result[plate] = count
                remainingPerSide -= count * plate
            }
        }
        return result
    }
    
    // === PRIVATE HELPERS ===
    
    // FIX: Liest historyIndex direkt statt veralteten Cache
    private fun createNewSet(exerciseId: String): WorkoutSet {
        val setCount = cachedExercisesInSession[exerciseId] ?: 0
        val lastWeight = historyIndex[exerciseId]?.firstOrNull()?.weight ?: 0f
        return WorkoutSet(
            exerciseId = exerciseId,
            setNumber = setCount + 1,
            weight = lastWeight,
            reps = WorkoutDefaults.DEFAULT_REPS,
            rpe = WorkoutDefaults.DEFAULT_RPE,
            restSeconds = WorkoutDefaults.DEFAULT_REST_SECONDS
        )
    }
    
    // FIX: recalculateCaches Parameter für Performance
    private fun updateSession(update: (WorkoutSession) -> WorkoutSession, recalculateCaches: Boolean = true) {
        currentSession = update(currentSession)
        if (recalculateCaches) {
            updateCaches()
        }
    }
    
    private fun updateCaches() {
        val setsByExercise = currentSession.sets.groupBy { it.exerciseId }
        
        cachedExercisesInSession = setsByExercise.mapValues { it.value.size }
        cachedSetsByExercise = setsByExercise
        cachedExerciseIdList = setsByExercise.keys.toList()
        
        cachedMuscleGroupStats = currentSession.sets
            .mapNotNull { getExercise(it.exerciseId) }
            .groupingBy { it.muscleGroup }
            .eachCount()
        
        val sessionExerciseIds = currentSession.sets.map { it.exerciseId }.toSet()
        cachedLastWeights = sessionExerciseIds.associateWith { exerciseId ->
            historyIndex[exerciseId]?.firstOrNull()?.weight ?: 0f
        }
        
        cachedStreak = calculateStreak()
    }
    
    private fun updateHistoryIndex() {
        historyIndex = workoutHistory
            .flatMap { it.sets }
            .groupBy { it.exerciseId }
            .mapValues { (_, sets) -> sets.sortedByDescending { it.timestamp } }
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
