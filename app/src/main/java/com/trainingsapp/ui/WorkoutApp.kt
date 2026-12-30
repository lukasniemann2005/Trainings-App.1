package com.trainingsapp.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trainingsapp.data.*
import com.trainingsapp.ui.theme.*
import com.trainingsapp.viewmodel.WorkoutViewModel

@Composable
fun WorkoutApp(viewModel: WorkoutViewModel = viewModel()) {
    // Animierter Hintergrund mit Gradient (gecacht)
    val backgroundGradient = remember {
        Brush.verticalGradient(listOf(DarkBackground, DarkSurface, DarkSurfaceVariant))
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundGradient)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                GradientTopAppBar()
            },
            bottomBar = {
                if (viewModel.currentSession.sets.isNotEmpty()) {
                    GradientBottomBar(viewModel)
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
            ) {
                // Muskelgruppen-Übersicht mit Progress Rings
                MuscleMapCard(
                    muscleStats = viewModel.muscleGroupStats,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Aktive Übungen Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Aktuelle Übungen",
                        style = MaterialTheme.typography.titleLarge,
                        color = OrangePrimary
                    )
                    if (viewModel.exercisesInSession.isNotEmpty()) {
                        Surface(
                            color = VioletPrimary.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                "${viewModel.exercisesInSession.size} Übungen",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                color = VioletLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Übungen-Liste
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (viewModel.exercisesInSession.isEmpty()) {
                        item {
                            EmptyStateCard()
                        }
                    } else {
                        items(viewModel.exerciseIdList) { exerciseId ->
                            val exercise = viewModel.getExercise(exerciseId)
                            exercise?.let { ex ->
                                ExerciseCard(
                                    exercise = ex,
                                    sets = viewModel.getSetsForExercise(exerciseId),
                                    lastWeight = viewModel.getLastWeight(exerciseId),
                                    onUpdateSet = { setId, weight, reps, rpe ->
                                        viewModel.updateSet(setId, weight, reps, rpe)
                                    },
                                    onRemoveSet = { setId -> viewModel.removeSet(setId) },
                                    onAddSet = { viewModel.addSet(exerciseId) },
                                    onStartRestTimer = { seconds -> viewModel.startRestTimer(seconds) }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Button zum Hinzufügen von Übungen (Gradient gecacht)
                val addButtonGradient = remember {
                    Brush.horizontalGradient(listOf(VioletPrimary, VioletDark))
                }
                GradientButton(
                    onClick = { viewModel.showAddExerciseDialog() },
                    modifier = Modifier.fillMaxWidth(),
                    text = "Übung hinzufügen",
                    icon = Icons.Default.Add,
                    gradient = addButtonGradient
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Dialog zum Hinzufügen von Übungen mit Detailansicht
    var detailExercise by remember { mutableStateOf<Exercise?>(null) }
    
    if (viewModel.showAddExerciseDialog && detailExercise == null) {
        AddExerciseDialog(
            onDismiss = { viewModel.hideAddExerciseDialog() },
            onShowDetails = { exercise -> detailExercise = exercise }
        )
    }
    
    detailExercise?.let { exercise ->
        ExerciseDetailDialog(
            exercise = exercise,
            onDismiss = { detailExercise = null },
            onAddToWorkout = {
                viewModel.addExerciseToSession(exercise)
                detailExercise = null
                viewModel.hideAddExerciseDialog()
            },
            onBack = { detailExercise = null }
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
fun GradientTopAppBar() {
    Surface(
        color = DarkSurface.copy(alpha = 0.95f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(OrangeGradient, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.FitnessCenter,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    "Trainingstracker",
                    style = MaterialTheme.typography.titleLarge,
                    color = DarkOnSurface
                )
                Text(
                    "Dein Fitness Companion",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkOnSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun GradientBottomBar(viewModel: WorkoutViewModel) {
    Surface(
        color = DarkSurfaceVariant.copy(alpha = 0.98f),
        modifier = Modifier.fillMaxWidth(),
        shadowElevation = 16.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Statistiken Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatItem(
                    icon = Icons.Default.List,
                    value = "${viewModel.currentSession.totalSets}",
                    label = "Sätze",
                    color = OrangePrimary
                )
                StatItem(
                    icon = Icons.Default.FitnessCenter,
                    value = "${"%.0f".format(viewModel.currentSession.totalWeight)}",
                    label = "kg Volumen",
                    color = VioletPrimary
                )
                StatItem(
                    icon = Icons.Default.Repeat,
                    value = "${viewModel.currentSession.totalReps}",
                    label = "Wdh",
                    color = OrangeLight
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFF3A3A5A))
            Spacer(modifier = Modifier.height(12.dp))
            
            // Beenden Button
            GradientButton(
                onClick = { viewModel.finishWorkout() },
                modifier = Modifier.fillMaxWidth(),
                text = "Training beenden",
                icon = Icons.Default.CheckCircle,
                gradient = OrangeGradient
            )
        }
    }
}

@Composable
fun StatItem(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            value,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = DarkOnSurface
        )
        Text(
            label,
            fontSize = 10.sp,
            color = DarkOnSurfaceVariant
        )
    }
}

@Composable
fun GradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    gradient: Brush
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .height(52.dp)
            .shadow(8.dp, RoundedCornerShape(20.dp)),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        contentPadding = PaddingValues(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

// === MUSKELGRUPPEN KARTE MIT PROGRESS RINGS ===
@Composable
fun MuscleMapCard(
    muscleStats: Map<MuscleGroup, Int>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Muskel-Aktivität",
                    style = MaterialTheme.typography.titleMedium,
                    color = OrangePrimary
                )
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    tint = VioletPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            
            // Progress Rings Grid - 2 Rows mit je 4 Spalten, dann 3
            val muscles = MuscleGroup.entries.toList()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Erste Reihe: 4 Muskeln
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    muscles.take(4).forEach { muscle ->
                        MuscleProgressItem(
                            muscle = muscle,
                            count = muscleStats[muscle] ?: 0,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                // Zweite Reihe: 3 Muskeln
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    muscles.drop(4).forEach { muscle ->
                        MuscleProgressItem(
                            muscle = muscle,
                            count = muscleStats[muscle] ?: 0,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Leerer Platz für Symmetrie
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun MuscleProgressItem(
    muscle: MuscleGroup,
    count: Int,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = if (count > 0) 1f else 0f,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "progress"
    )
    
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Hintergrund Ring
            Canvas(modifier = Modifier.size(48.dp)) {
                drawCircle(
                    color = Color.Gray.copy(alpha = 0.2f),
                    style = Stroke(width = 4.dp.toPx())
                )
            }
            // Progress Ring
            if (animatedProgress > 0) {
                Canvas(modifier = Modifier.size(48.dp)) {
                    drawArc(
                        color = muscle.color,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            // Count oder Icon
            if (count > 0) {
                Text(
                    count.toString(),
                    color = muscle.color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            } else {
                Icon(
                    Icons.Default.FitnessCenter,
                    contentDescription = null,
                    tint = Color.Gray.copy(alpha = 0.3f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            muscle.displayName,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            color = if (count > 0) DarkOnSurface else DarkOnSurfaceVariant
        )
    }
}

// === EMPTY STATE ===
@Composable
fun EmptyStateCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(VioletPrimary.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.FitnessCenter,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = VioletPrimary
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Bereit für dein Training?",
                style = MaterialTheme.typography.titleMedium,
                color = DarkOnSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Füge deine erste Übung hinzu und starte dein Workout!",
                style = MaterialTheme.typography.bodyMedium,
                color = DarkOnSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// === EXERCISE CARD ===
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
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header mit Muskelgruppen-Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkOnSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = exercise.muscleGroup.color.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            exercise.muscleGroup.displayName,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            fontSize = 11.sp,
                            color = exercise.muscleGroup.color,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (lastWeight > 0) {
                    Surface(
                        color = VioletPrimary.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.History,
                                contentDescription = null,
                                tint = VioletLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "${"%.0f".format(lastWeight)} kg",
                                fontSize = 11.sp,
                                color = VioletLight,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFF2A2A4A))
            Spacer(modifier = Modifier.height(12.dp))
            
            // Header Row für Sätze
            if (sets.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Satz", fontSize = 11.sp, color = DarkOnSurfaceVariant, modifier = Modifier.width(50.dp))
                    Text("Gewicht", fontSize = 11.sp, color = DarkOnSurfaceVariant, modifier = Modifier.width(80.dp))
                    Text("Wdh", fontSize = 11.sp, color = DarkOnSurfaceVariant, modifier = Modifier.width(70.dp))
                    Spacer(modifier = Modifier.width(76.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            // Sätze
            sets.forEach { set ->
                SetRow(
                    set = set,
                    onUpdate = { weight, reps, rpe -> onUpdateSet(set.id, weight, reps, rpe) },
                    onRemove = { onRemoveSet(set.id) },
                    onRestTimer = { onStartRestTimer(set.restSeconds) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            // Add Set Button
            OutlinedButton(
                onClick = onAddSet,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = OrangePrimary
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, OrangePrimary.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Satz hinzufügen", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// === SET ROW ===
@Composable
fun SetRow(
    set: WorkoutSet,
    onUpdate: (Float, Int, Int) -> Unit,
    onRemove: () -> Unit,
    onRestTimer: () -> Unit
) {
    var weight by remember(set.id) { mutableStateOf(if (set.weight > 0) set.weight.toInt().toString() else "") }
    var reps by remember(set.id) { mutableStateOf(set.reps.toString()) }
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Satz Nummer Badge
        Surface(
            color = OrangePrimary.copy(alpha = 0.15f),
            shape = CircleShape,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    set.setNumber.toString(),
                    color = OrangePrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
        
        // Gewicht Input
        OutlinedTextField(
            value = weight,
            onValueChange = { newValue ->
                if (newValue.all { it.isDigit() || it == '.' }) {
                    weight = newValue
                    newValue.toFloatOrNull()?.let { w ->
                        onUpdate(w, reps.toIntOrNull() ?: 10, set.rpe)
                    }
                }
            },
            placeholder = { Text("kg", fontSize = 11.sp) },
            modifier = Modifier.width(80.dp),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, textAlign = TextAlign.Center),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = OrangePrimary,
                unfocusedBorderColor = Color(0xFF3A3A5A),
                focusedTextColor = DarkOnSurface,
                unfocusedTextColor = DarkOnSurface,
                cursorColor = OrangePrimary
            ),
            shape = RoundedCornerShape(18.dp)
        )
        
        // Wiederholungen Input
        OutlinedTextField(
            value = reps,
            onValueChange = { newValue ->
                if (newValue.all { it.isDigit() }) {
                    reps = newValue
                    newValue.toIntOrNull()?.let { r ->
                        onUpdate(weight.toFloatOrNull() ?: 0f, r, set.rpe)
                    }
                }
            },
            placeholder = { Text("Wdh", fontSize = 11.sp) },
            modifier = Modifier.width(70.dp),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, textAlign = TextAlign.Center),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = VioletPrimary,
                unfocusedBorderColor = Color(0xFF3A3A5A),
                focusedTextColor = DarkOnSurface,
                unfocusedTextColor = DarkOnSurface,
                cursorColor = VioletPrimary
            ),
            shape = RoundedCornerShape(18.dp)
        )
        
        // PR Badge
        if (set.isPersonalRecord) {
            Icon(
                Icons.Default.Star,
                contentDescription = "Personal Record",
                tint = PRGold,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Spacer(modifier = Modifier.width(20.dp))
        }
        
        // Rest Timer Button
        IconButton(
            onClick = onRestTimer,
            modifier = Modifier
                .size(36.dp)
                .background(VioletPrimary.copy(alpha = 0.15f), CircleShape)
        ) {
            Icon(
                Icons.Default.Timer,
                contentDescription = "Rest Timer",
                tint = VioletLight,
                modifier = Modifier.size(18.dp)
            )
        }
        
        // Delete Button
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .size(36.dp)
                .background(ErrorRed.copy(alpha = 0.15f), CircleShape)
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Löschen",
                tint = ErrorRed,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// === ADD EXERCISE DIALOG ===
@Composable
fun AddExerciseDialog(
    onDismiss: () -> Unit,
    onShowDetails: (Exercise) -> Unit
) {
    var selectedMuscleGroup by remember { mutableStateOf<MuscleGroup?>(null) }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(28.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Übung hinzufügen",
                        style = MaterialTheme.typography.titleLarge,
                        color = OrangePrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Schließen", tint = DarkOnSurfaceVariant)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                
                // Muskelgruppen Filter
                Text("Filter nach Muskelgruppe:", fontSize = 13.sp, color = DarkOnSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedMuscleGroup == null,
                            onClick = { selectedMuscleGroup = null },
                            label = { Text("Alle", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OrangePrimary,
                                selectedLabelColor = Color.White,
                                containerColor = DarkSurfaceVariant,
                                labelColor = DarkOnSurfaceVariant
                            )
                        )
                    }
                    items(MuscleGroup.entries.size) { index ->
                        val muscle = MuscleGroup.entries[index]
                        FilterChip(
                            selected = selectedMuscleGroup == muscle,
                            onClick = { selectedMuscleGroup = muscle },
                            label = { Text(muscle.displayName, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = muscle.color,
                                selectedLabelColor = Color.White,
                                containerColor = DarkSurfaceVariant,
                                labelColor = DarkOnSurfaceVariant
                            )
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color(0xFF2A2A4A))
                Spacer(modifier = Modifier.height(8.dp))
                
                // Übungen-Liste
                val filteredExercises = remember(selectedMuscleGroup) {
                    ExerciseLibrary.exercises.filter { exercise ->
                        selectedMuscleGroup == null || exercise.muscleGroup == selectedMuscleGroup
                    }
                }
                
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredExercises) { exercise ->
                        ExerciseSelectionItem(
                            exercise = exercise,
                            onClick = { onShowDetails(exercise) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExerciseSelectionItem(exercise: Exercise, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(exercise.muscleGroup.color.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.FitnessCenter,
                        contentDescription = null,
                        tint = exercise.muscleGroup.color,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(exercise.name, fontWeight = FontWeight.SemiBold, color = DarkOnSurface)
                    Text(
                        exercise.muscleGroup.displayName,
                        fontSize = 11.sp,
                        color = exercise.muscleGroup.color
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = "Details ansehen",
                    tint = VioletPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = DarkOnSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// === REST TIMER OVERLAY ===
@Composable
fun RestTimerOverlay(
    seconds: Int,
    onClose: () -> Unit
) {
    val progress by animateFloatAsState(
        targetValue = if (seconds > 0) {
            seconds.toFloat() / WorkoutDefaults.DEFAULT_REST_SECONDS.toFloat()
        } else 0f,
        animationSpec = tween(1000, easing = LinearEasing),
        label = "timer"
    )
    
    Dialog(onDismissRequest = onClose) {
        Card(
            modifier = Modifier.size(240.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(32.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(120.dp)) {
                        drawCircle(
                            color = Color.Gray.copy(alpha = 0.2f),
                            style = Stroke(width = 8.dp.toPx())
                        )
                        drawArc(
                            brush = OrangeGradient,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "%d:%02d".format(seconds / 60, seconds % 60),
                            style = MaterialTheme.typography.headlineMedium,
                            color = OrangePrimary
                        )
                        Text(
                            "Pause",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkOnSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Überspringen", color = Color.White)
                }
            }
        }
    }
}

// === EXERCISE DETAIL DIALOG ===
@Composable
fun ExerciseDetailDialog(
    exercise: Exercise,
    onDismiss: () -> Unit,
    onAddToWorkout: () -> Unit,
    onBack: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 700.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(28.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Header mit Zurück-Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Zurück", tint = DarkOnSurfaceVariant)
                    }
                    Text(
                        exercise.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = OrangePrimary,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.width(48.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
                
                // Muskelgruppen Badge
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = exercise.muscleGroup.color.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            exercise.muscleGroup.displayName,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontSize = 12.sp,
                            color = exercise.muscleGroup.color,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                
                // Description
                if (exercise.description.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        exercise.description,
                        fontSize = 13.sp,
                        color = DarkOnSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color(0xFF2A2A4A))
                Spacer(modifier = Modifier.height(16.dp))
                
                // Scrollbarer Inhalt
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Primär beanspruchte Muskeln
                    item {
                        DetailSection(
                            title = "Primär beansprucht",
                            icon = Icons.Default.FitnessCenter,
                            color = OrangePrimary
                        ) {
                            exercise.primaryMuscles.forEach { muscle ->
                                MuscleTag(muscle, OrangePrimary)
                            }
                        }
                    }
                    
                    // Sekundär beanspruchte Muskeln
                    if (exercise.secondaryMuscles.isNotEmpty()) {
                        item {
                            DetailSection(
                                title = "Sekundär beansprucht",
                                icon = Icons.Default.Star,
                                color = VioletPrimary
                            ) {
                                exercise.secondaryMuscles.forEach { muscle ->
                                    MuscleTag(muscle, VioletPrimary)
                                }
                            }
                        }
                    }
                    
                    // Ausführungsanleitung
                    if (exercise.instructions.isNotEmpty()) {
                        item {
                            DetailSection(
                                title = "Ausführung",
                                icon = Icons.Default.List,
                                color = OrangeLight
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    exercise.instructions.forEachIndexed { index, instruction ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Surface(
                                                color = OrangePrimary.copy(alpha = 0.15f),
                                                shape = CircleShape,
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        "${index + 1}",
                                                        color = OrangePrimary,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                instruction,
                                                fontSize = 13.sp,
                                                color = DarkOnSurface,
                                                lineHeight = 18.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkOnSurfaceVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Zurück")
                    }
                    Button(
                        onClick = onAddToWorkout,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hinzufügen", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DetailSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    content: @Composable () -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = color)
        }
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
fun MuscleTag(muscle: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.padding(end = 6.dp, bottom = 6.dp)
    ) {
        Text(
            muscle,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            fontSize = 12.sp,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}
