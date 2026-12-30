package com.trainingsapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trainingsapp.data.*
import com.trainingsapp.ui.theme.*
import com.trainingsapp.viewmodel.WorkoutViewModel
import kotlinx.coroutines.delay

@Composable
fun WorkoutApp(viewModel: WorkoutViewModel = viewModel()) {
    // Rest Timer Countdown
    LaunchedEffect(viewModel.showRestTimer) {
        while (viewModel.showRestTimer && viewModel.restTimerSeconds > 0) {
            delay(1000)
            viewModel.tickRestTimer()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Trainingstracker", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            if (viewModel.currentSession.sets.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Sätze: ${viewModel.currentSession.totalSets}",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                "Volumen: ${"%.1f".format(viewModel.currentSession.totalWeight)} kg",
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Button(
                            onClick = { viewModel.finishWorkout() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Beenden")
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // Muskelgruppen-Übersicht (Körper-Abbildung)
            MuscleMapCard(
                muscleStats = viewModel.getMuscleGroupStats(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Aktive Übungen
            Text(
                "Aktuelle Übungen",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val exercisesInSession = viewModel.currentSession.sets
                    .groupBy { it.exerciseId }
                    .mapValues { it.value.size }

                if (exercisesInSession.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.FitnessCenter,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Noch keine Übungen hinzugefügt",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(exercisesInSession.toList()) { (exerciseId, setCount) ->
                        val exercise = ExerciseLibrary.exercises.find { it.id == exerciseId }
                        exercise?.let { ex ->
                            ExerciseCard(
                                exercise = ex,
                                sets = viewModel.currentSession.sets.filter { it.exerciseId == exerciseId },
                                lastWeight = viewModel.getLastWeight(exerciseId),
                                onUpdateSet = { setId, weight, reps, rpe ->
                                    viewModel.updateSet(setId, weight, reps, rpe)
                                },
                                onRemoveSet = { setId -> viewModel.removeSet(setId) },
                                onAddSet = {
                                    val newSet = WorkoutSet(
                                        exerciseId = exerciseId,
                                        setNumber = setCount + 1,
                                        weight = lastWeight,
                                        reps = 10
                                    )
                                    viewModel.currentSession.let { session ->
                                        // Füge Set hinzu durch Update
                                    }
                                },
                                onStartRestTimer = { seconds -> viewModel.startRestTimer(seconds) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Button zum Hinzufügen von Übungen
            Button(
                onClick = { viewModel.showAddExerciseDialog() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Übung hinzufügen")
            }
        }
    }

    // Dialog zum Hinzufügen von Übungen
    if (viewModel.showAddExerciseDialog) {
        AddExerciseDialog(
            onDismiss = { viewModel.hideAddExerciseDialog() },
            onSelect = { exercise -> viewModel.addExerciseToSession(exercise) }
        )
    }

    // Rest Timer Overlay
    if (viewModel.showRestTimer) {
        RestTimerOverlay(
            seconds = viewModel.restTimerSeconds,
            onClose = { viewModel.closeRestTimer() }
        )
    }
}

@Composable
fun MuscleMapCard(
    muscleStats: Map<MuscleGroup, Int>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Trainierte Muskelgruppen",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            // Vereinfachte Körper-Abbildung mit farbigen Kreisen
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MuscleGroup.entries.chunked(4).forEach { row ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        row.forEach { muscle ->
                            val count = muscleStats[muscle] ?: 0
                            val isTrained = count > 0
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        color = if (isTrained) muscle.color else Color.Gray.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isTrained) {
                                    Text(
                                        count.toString(),
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                muscle.displayName,
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExerciseCard(
    exercise: Exercise,
    sets: List<WorkoutSet>,
    lastWeight: Float,
    onUpdateSet: (String, Float, Int, Int) -> Unit,
    onRemoveSet: (String) -> Unit,
    onAddSet: () -> Unit,
    onStartRestTimer: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        exercise.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        exercise.muscleGroup.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = exercise.muscleGroup.color
                    )
                }
                if (lastWeight > 0) {
                    AssistChip(
                        onClick = { },
                        label = { Text("Letztes: ${lastWeight}kg", fontSize = 10.sp) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            
            // Sätze
            sets.forEach { set ->
                SetRow(
                    set = set,
                    onUpdate = { weight, reps, rpe -> onUpdateSet(set.id, weight, reps, rpe) },
                    onRemove = { onRemoveSet(set.id) },
                    onRestTimer = { onStartRestTimer(set.restSeconds) }
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            
            // Button zum Hinzufügen eines Satzes
            TextButton(
                onClick = onAddSet,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Satz hinzufügen", fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun SetRow(
    set: WorkoutSet,
    onUpdate: (Float, Int, Int) -> Unit,
    onRemove: () -> Unit,
    onRestTimer: () -> Unit
) {
    var weight by remember { mutableStateOf(set.weight.toString()) }
    var reps by remember { mutableStateOf(set.reps.toString()) }
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "Satz ${set.setNumber}",
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(50.dp)
        )
        
        OutlinedTextField(
            value = weight,
            onValueChange = { newValue ->
                weight = newValue
                newValue.toFloatOrNull()?.let { w -> onUpdate(w, reps.toIntOrNull() ?: 10, set.rpe) }
            },
            label = { Text("kg", fontSize = 10.sp) },
            modifier = Modifier.width(80.dp),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
        
        OutlinedTextField(
            value = reps,
            onValueChange = { newValue ->
                reps = newValue
                newValue.toIntOrNull()?.let { r -> onUpdate(weight.toFloatOrNull() ?: 0f, r, set.rpe) }
            },
            label = { Text("Wdh", fontSize = 10.sp) },
            modifier = Modifier.width(70.dp),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.secondary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
        
        if (set.isPersonalRecord) {
            Icon(
                Icons.Default.Star,
                contentDescription = "Personal Record",
                tint = Color(0xFFFFD700),
                modifier = Modifier.size(20.dp)
            )
        }
        
        IconButton(
            onClick = onRestTimer,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                Icons.Default.Timer,
                contentDescription = "Rest Timer",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
        }
        
        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                Icons.Default.Delete,
                contentDescription = "Löschen",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun AddExerciseDialog(
    onDismiss: () -> Unit,
    onSelect: (Exercise) -> Unit
) {
    var selectedMuscleGroup by remember { mutableStateOf<MuscleGroup?>(null) }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Übung hinzufügen",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                // Muskelgruppen-Filter
                Text("Muskelgruppe:", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedMuscleGroup == null,
                            onClick = { selectedMuscleGroup = null },
                            label = { Text("Alle") }
                        )
                    }
                    items(MuscleGroup.entries.size) { index ->
                        val muscle = MuscleGroup.entries[index]
                        FilterChip(
                            selected = selectedMuscleGroup == muscle,
                            onClick = { selectedMuscleGroup = muscle },
                            label = { Text(muscle.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = muscle.color,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                
                // Übungen-Liste
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val filteredExercises = ExerciseLibrary.exercises.filter { exercise ->
                        selectedMuscleGroup == null || exercise.muscleGroup == selectedMuscleGroup
                    }
                    
                    items(filteredExercises.size) { index ->
                        val exercise = filteredExercises[index]
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(exercise) },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        exercise.name,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        exercise.muscleGroup.displayName,
                                        fontSize = 12.sp,
                                        color = exercise.muscleGroup.color
                                    )
                                }
                                Icon(
                                    Icons.Default.AddCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Abbrechen")
                }
            }
        }
    }
}

@Composable
fun RestTimerOverlay(
    seconds: Int,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose) {
        Card(
            modifier = Modifier
                .size(200.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.Timer,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "%d:%02d".format(seconds / 60, seconds % 60),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Pause",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Text("Überspringen")
                }
            }
        }
    }
}
