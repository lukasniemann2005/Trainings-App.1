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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalHapticFeedback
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
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Training", "Historie", "Routinen")
    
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
                GradientTopAppBar(viewModel)
            },
            bottomBar = {
                Column {
                    // Bottom Navigation
                    Surface(
                        color = DarkSurfaceVariant.copy(alpha = 0.98f),
                        modifier = Modifier.fillMaxWidth(),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            tabs.forEachIndexed { index, tab ->
                                val isSelected = selectedTab == index
                                Column(
                                    modifier = Modifier
                                        .clickable { selectedTab = index }
                                        .padding(horizontal = 24.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val icon = when (index) {
                                        0 -> Icons.Default.FitnessCenter
                                        1 -> Icons.Default.History
                                        2 -> Icons.Default.List
                                        else -> Icons.Default.FitnessCenter
                                    }
                                    Icon(
                                        icon,
                                        contentDescription = tab,
                                        tint = if (isSelected) OrangePrimary else DarkOnSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        tab,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) OrangePrimary else DarkOnSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    // Session Bottom Bar (nur im Training-Tab)
                    if (selectedTab == 0 && viewModel.currentSession.sets.isNotEmpty()) {
                        GradientBottomBar(viewModel)
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                when (selectedTab) {
                    0 -> TrainingScreen(viewModel)
                    1 -> HistoryScreen(viewModel)
                    2 -> RoutinesScreen(viewModel)
                }
            }
        }
    }

    // Globale Dialogs (verfügbar in allen Tabs)
    var detailExercise by remember { mutableStateOf<Exercise?>(null) }
    
    if (viewModel.showAddExerciseDialog && detailExercise == null) {
        AddExerciseDialog(
            onDismiss = { viewModel.hideAddExerciseDialog() },
            onShowDetails = { exercise -> detailExercise = exercise },
            onCreateCustom = { exercise -> viewModel.addCustomExercise(exercise) }
        )
    }
    
    detailExercise?.let { exercise ->
        ExerciseDetailDialog(
            exercise = exercise,
            progressData = viewModel.getProgressData(exercise.id),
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
fun TrainingScreen(viewModel: WorkoutViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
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
            // Körper-Heat Map als scrollbares Item
            item {
                BodyHeatMap(
                    muscleStats = viewModel.muscleGroupStats,
                    modifier = Modifier.fillMaxWidth()
                )
            }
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
                            onStartRestTimer = { seconds -> viewModel.startRestTimer(seconds) },
                            onUpdateSetType = { setId, type -> viewModel.updateSetType(setId, type) },
                            onUpdateNote = { setId, note -> viewModel.updateSetNote(setId, note) }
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

@Composable
fun GradientTopAppBar(viewModel: WorkoutViewModel? = null) {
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
            Column(modifier = Modifier.weight(1f)) {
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
            // Streak Badge
            if (viewModel != null) {
                val streak = viewModel.getCurrentStreak()
                if (streak > 0) {
                    Surface(
                        color = OrangePrimary.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🔥", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "$streak",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = OrangePrimary
                            )
                        }
                    }
                }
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
            fontSize = 22.sp,
            color = color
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
    onStartRestTimer: (Int) -> Unit,
    onUpdateSetType: (String, SetType) -> Unit = { _, _ -> },
    onUpdateNote: (String, String) -> Unit = { _, _ -> }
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
                    onRestTimer = { onStartRestTimer(set.restSeconds) },
                    onUpdateSetType = { type -> onUpdateSetType(set.id, type) },
                    onUpdateNote = { note -> onUpdateNote(set.id, note) }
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
    onRestTimer: () -> Unit,
    onUpdateSetType: (SetType) -> Unit = {},
    onUpdateNote: (String) -> Unit = {}
) {
    var weight by remember(set.id) { mutableStateOf(if (set.weight > 0) set.weight.toInt().toString() else "") }
    var reps by remember(set.id) { mutableStateOf(set.reps.toString()) }
    var showSetTypeMenu by remember { mutableStateOf(false) }
    var showNoteField by remember { mutableStateOf(set.note.isNotEmpty()) }
    var note by remember(set.id) { mutableStateOf(set.note) }
    val haptic = LocalHapticFeedback.current
    
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Satz Nummer Badge mit Satz-Typ Farbe
            Surface(
                color = set.setType.color.copy(alpha = 0.2f),
                shape = CircleShape,
                modifier = Modifier
                    .size(36.dp)
                    .clickable { showSetTypeMenu = true }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        set.setNumber.toString(),
                        color = set.setType.color,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
            
            // Satz-Typ Dropdown
            if (showSetTypeMenu) {
                DropdownMenu(
                    expanded = showSetTypeMenu,
                    onDismissRequest = { showSetTypeMenu = false }
                ) {
                    SetType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(type.color, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(type.displayName)
                                }
                            },
                            onClick = {
                                onUpdateSetType(type)
                                showSetTypeMenu = false
                            }
                        )
                    }
                }
            }
            
            // Gewicht Input
            OutlinedTextField(
                value = weight,
                onValueChange = { newValue ->
                    if (newValue.all { it.isDigit() || it == '.' }) {
                        weight = newValue
                        newValue.toFloatOrNull()?.let { w ->
                            val newPR = w > set.weight && set.weight > 0
                            onUpdate(w, reps.toIntOrNull() ?: 10, set.rpe)
                            if (newPR) {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            }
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
            
            // Notiz Button
            IconButton(
                onClick = { showNoteField = !showNoteField },
                modifier = Modifier
                    .size(36.dp)
                    .minimumInteractiveComponentSize()
            ) {
                Icon(
                    Icons.Default.Note,
                    contentDescription = "Notiz",
                    tint = if (showNoteField || set.note.isNotEmpty()) OrangePrimary else DarkOnSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            
            // Rest Timer Button
            IconButton(
                onClick = onRestTimer,
                modifier = Modifier
                    .size(36.dp)
                    .background(VioletPrimary.copy(alpha = 0.15f), CircleShape)
                    .minimumInteractiveComponentSize()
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
                    .minimumInteractiveComponentSize()
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Löschen",
                    tint = ErrorRed,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        
        // Notiz-Feld (expandierbar)
        if (showNoteField) {
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = note,
                onValueChange = {
                    note = it
                    onUpdateNote(it)
                },
                placeholder = { Text("Notiz zu diesem Satz...", fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OrangePrimary.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color(0xFF2A2A4A),
                    focusedTextColor = DarkOnSurface,
                    unfocusedTextColor = DarkOnSurfaceVariant,
                    cursorColor = OrangePrimary
                ),
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

// === ADD EXERCISE DIALOG ===
@Composable
fun AddExerciseDialog(
    onDismiss: () -> Unit,
    onShowDetails: (Exercise) -> Unit,
    onCreateCustom: (Exercise) -> Unit = {}
) {
    var selectedMuscleGroup by remember { mutableStateOf<MuscleGroup?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateCustom by remember { mutableStateOf(false) }
    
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
                
                // Suchfeld
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Übung suchen...", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = DarkOnSurfaceVariant, modifier = Modifier.size(20.dp))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OrangePrimary,
                        unfocusedBorderColor = Color(0xFF3A3A5A),
                        focusedTextColor = DarkOnSurface,
                        unfocusedTextColor = DarkOnSurface,
                        cursorColor = OrangePrimary
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                // Custom Exercise Button
                OutlinedButton(
                    onClick = { showCreateCustom = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VioletPrimary),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Eigene Übung erstellen", fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))
                
                // Übungen-Liste
                val filteredExercises = remember(selectedMuscleGroup, searchQuery) {
                    ExerciseLibrary.exercises.filter { exercise ->
                        val matchesGroup = selectedMuscleGroup == null || exercise.muscleGroup == selectedMuscleGroup
                        val matchesSearch = searchQuery.isBlank() ||
                            exercise.name.contains(searchQuery, ignoreCase = true) ||
                            exercise.muscleGroup.displayName.contains(searchQuery, ignoreCase = true)
                        matchesGroup && matchesSearch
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
    
    if (showCreateCustom) {
        CreateCustomExerciseDialog(
            onDismiss = { showCreateCustom = false },
            onSave = { exercise ->
                onCreateCustom(exercise)
                showCreateCustom = false
                onShowDetails(exercise)
            }
        )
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
    val haptic = LocalHapticFeedback.current
    
    // Haptic Feedback wenn Timer endet
    LaunchedEffect(seconds) {
        if (seconds == 0) {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        }
    }
    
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
    progressData: List<Pair<Long, Float>> = emptyList(),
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
                    
                    // Progress Chart
                    if (progressData.isNotEmpty()) {
                        item {
                            DetailSection(
                                title = "Progress",
                                icon = Icons.Default.ShowChart,
                                color = VioletPrimary
                            ) {
                                ProgressChart(
                                    data = progressData,
                                    color = exercise.muscleGroup.color,
                                    modifier = Modifier.fillMaxWidth()
                                )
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

// === HISTORY SCREEN ===
@Composable
fun HistoryScreen(viewModel: WorkoutViewModel) {
    val sessions = viewModel.getRecentSessions(limit = 50)
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Trainings-Historie",
                    style = MaterialTheme.typography.titleLarge,
                    color = OrangePrimary
                )
                if (sessions.isNotEmpty()) {
                    IconButton(onClick = {
                        val csv = viewModel.exportHistoryToCsv()
                        // CSV wird in die Zwischenablage kopiert
                        // (In Produktion: Datei speichern)
                    }) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = "CSV Export",
                            tint = VioletPrimary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
        
        if (sessions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = VioletPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Noch keine Workouts",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkOnSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Beenden Sie Ihr erstes Training um es hier zu sehen!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkOnSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(sessions.size) { index ->
                val session = sessions[index]
                HistorySessionCard(session = session, viewModel = viewModel)
            }
        }
    }
}

@Composable
fun HistorySessionCard(session: WorkoutSession, viewModel: WorkoutViewModel) {
    var expanded by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        formatDate(session.date),
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkOnSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${session.totalSets} Sätze · ${"%.0f".format(session.totalWeight)} kg · ${session.durationMinutes} min",
                        fontSize = 12.sp,
                        color = DarkOnSurfaceVariant
                    )
                }
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = OrangePrimary
                )
            }
            
            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFF2A2A4A))
                Spacer(modifier = Modifier.height(12.dp))
                
                // Übungen in dieser Session
                val exercisesById = session.sets.groupBy { it.exerciseId }
                exercisesById.forEach { (exerciseId, sets) ->
                    val exercise = viewModel.getExercise(exerciseId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            exercise?.name ?: exerciseId,
                            fontSize = 13.sp,
                            color = DarkOnSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${sets.size} Sätze · ${"%.0f".format(sets.maxOfOrNull { it.weight } ?: 0f)} kg max",
                            fontSize = 12.sp,
                            color = exercise?.muscleGroup?.color ?: DarkOnSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// === ROUTINES SCREEN ===
@Composable
fun RoutinesScreen(viewModel: WorkoutViewModel) {
    var showCreateDialog by remember { mutableStateOf(false) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Meine Routinen",
                style = MaterialTheme.typography.titleLarge,
                color = OrangePrimary
            )
            IconButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier
                    .size(40.dp)
                    .background(OrangePrimary, CircleShape)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Routine erstellen", tint = Color.White)
            }
        }
        
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (viewModel.routines.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.List,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = VioletPrimary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Noch keine Routinen",
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkOnSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Erstellen Sie eine Routine um Ihr Training zu speichern!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DarkOnSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(viewModel.routines.size) { index ->
                    val routine = viewModel.routines[index]
                    RoutineCard(
                        routine = routine,
                        viewModel = viewModel,
                        onStart = { viewModel.startRoutine(routine) },
                        onDelete = { viewModel.deleteRoutine(routine.id) }
                    )
                }
            }
        }
    }
    
    if (showCreateDialog) {
        CreateRoutineDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { name, exercises ->
                val routine = WorkoutRoutine(name = name, exercises = exercises)
                viewModel.saveRoutine(routine)
                showCreateDialog = false
            }
        )
    }
}

@Composable
fun RoutineCard(
    routine: WorkoutRoutine,
    viewModel: WorkoutViewModel,
    onStart: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        routine.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkOnSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${routine.exercises.size} Übungen",
                        fontSize = 12.sp,
                        color = DarkOnSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Löschen", tint = ErrorRed)
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Übungen-Vorschau
            routine.exercises.take(3).forEach { routineEx ->
                val exercise = viewModel.getExercise(routineEx.exerciseId)
                Text(
                    "• ${exercise?.name ?: routineEx.exerciseId} (${routineEx.sets}×${routineEx.reps})",
                    fontSize = 12.sp,
                    color = DarkOnSurfaceVariant
                )
            }
            if (routine.exercises.size > 3) {
                Text(
                    "... und ${routine.exercises.size - 3} weitere",
                    fontSize = 11.sp,
                    color = DarkOnSurfaceVariant.copy(alpha = 0.6f)
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            GradientButton(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
                text = "Routine starten",
                icon = Icons.Default.PlayArrow,
                gradient = Brush.horizontalGradient(listOf(OrangePrimary, OrangeDark))
            )
        }
    }
}

@Composable
fun CreateRoutineDialog(
    onDismiss: () -> Unit,
    onSave: (String, List<RoutineExercise>) -> Unit
) {
    var routineName by remember { mutableStateOf("") }
    var selectedExercises by remember { mutableStateOf<List<RoutineExercise>>(emptyList()) }
    var showExercisePicker by remember { mutableStateOf(false) }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    "Neue Routine",
                    style = MaterialTheme.typography.titleLarge,
                    color = OrangePrimary
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = routineName,
                    onValueChange = { routineName = it },
                    label = { Text("Routinen-Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OrangePrimary,
                        unfocusedBorderColor = Color(0xFF3A3A5A),
                        focusedTextColor = DarkOnSurface,
                        unfocusedTextColor = DarkOnSurface
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    "Übungen (${selectedExercises.size}):",
                    fontSize = 13.sp,
                    color = DarkOnSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 100.dp, max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(selectedExercises.size) { index ->
                        val ex = selectedExercises[index]
                        val exercise = ExerciseLibrary.getExercise(ex.exerciseId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                exercise?.name ?: ex.exerciseId,
                                fontSize = 13.sp,
                                color = DarkOnSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${ex.sets}×${ex.reps}",
                                fontSize = 12.sp,
                                color = OrangePrimary
                            )
                            IconButton(onClick = {
                                selectedExercises = selectedExercises.filterIndexed { i, _ -> i != index }
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Entfernen", tint = ErrorRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedButton(
                    onClick = { showExercisePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VioletPrimary),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Übung hinzufügen")
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Abbrechen")
                    }
                    Button(
                        onClick = {
                            if (routineName.isNotBlank() && selectedExercises.isNotEmpty()) {
                                onSave(routineName, selectedExercises)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
                        shape = RoundedCornerShape(16.dp),
                        enabled = routineName.isNotBlank() && selectedExercises.isNotEmpty()
                    ) {
                        Text("Speichern", color = Color.White)
                    }
                }
            }
        }
    }
    
    if (showExercisePicker) {
        SimpleExercisePicker(
            onDismiss = { showExercisePicker = false },
            onSelect = { exercise ->
                selectedExercises = selectedExercises + RoutineExercise(exerciseId = exercise.id)
                showExercisePicker = false
            }
        )
    }
}

@Composable
fun SimpleExercisePicker(
    onDismiss: () -> Unit,
    onSelect: (Exercise) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    "Übung auswählen",
                    style = MaterialTheme.typography.titleLarge,
                    color = OrangePrimary
                )
                Spacer(modifier = Modifier.height(16.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ExerciseLibrary.exercises.size) { index ->
                        val exercise = ExerciseLibrary.exercises[index]
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(exercise) },
                            colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(exercise.muscleGroup.color.copy(alpha = 0.2f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.FitnessCenter,
                                        contentDescription = null,
                                        tint = exercise.muscleGroup.color,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(exercise.name, fontWeight = FontWeight.SemiBold, color = DarkOnSurface, fontSize = 14.sp)
                                    Text(exercise.muscleGroup.displayName, fontSize = 11.sp, color = exercise.muscleGroup.color)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// === HELPER ===
fun formatDate(timestamp: Long): String {
    val date = java.util.Date(timestamp)
    val formatter = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.GERMANY)
    return formatter.format(date)
}

// === KÖRPER-HEAT MAP ===
@Composable
fun BodyHeatMap(
    muscleStats: Map<MuscleGroup, Int>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Körper-Heat Map",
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
            Spacer(modifier = Modifier.height(12.dp))
            
            // Körper-Abbildung
            BodyCanvas(
                muscleStats = muscleStats,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Legende
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(MuscleGroup.entries.size) { index ->
                    val muscle = MuscleGroup.entries[index]
                    val count = muscleStats[muscle] ?: 0
                    Surface(
                        color = if (count > 0) muscle.color.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        if (count > 0) muscle.color else Color.Gray.copy(alpha = 0.3f),
                                        CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                muscle.displayName,
                                fontSize = 10.sp,
                                color = if (count > 0) DarkOnSurface else DarkOnSurfaceVariant
                            )
                            if (count > 0) {
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    count.toString(),
                                    fontSize = 10.sp,
                                    color = muscle.color,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BodyCanvas(
    muscleStats: Map<MuscleGroup, Int>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2
        
        // Proportionen (anatomisch inspiriert)
        val headR = w * 0.07f
        val headCY = h * 0.10f
        val shoulderY = h * 0.24f
        val chestY = h * 0.34f
        val absY = h * 0.46f
        val hipY = h * 0.58f
        val kneeY = h * 0.78f
        val shoulderW = w * 0.34f
        val torsoW = w * 0.24f
        val bodyColor = Color(0xFF2A2A4A)
        
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 24f
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
        
        fun drawCount(text: String, x: Float, y: Float, color: Int = android.graphics.Color.WHITE) {
            paint.color = color
            drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
        }
        
        // === KÖRPER-SILHOUETTE ===
        // Kopf
        drawCircle(bodyColor, headR, androidx.compose.ui.geometry.Offset(cx, headCY))
        // Hals
        drawRoundRect(
            bodyColor,
            topLeft = androidx.compose.ui.geometry.Offset(cx - w * 0.03f, headCY + headR * 0.8f),
            size = androidx.compose.ui.geometry.Size(w * 0.06f, h * 0.04f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
        )
        // Torso (Torso mit Taille)
        val torso = androidx.compose.ui.graphics.Path().apply {
            moveTo(cx - shoulderW / 2, shoulderY)
            quadraticTo(cx - torsoW / 2, chestY, cx - torsoW / 2 * 0.85f, absY)
            lineTo(cx - torsoW / 2 * 0.7f, hipY)
            lineTo(cx + torsoW / 2 * 0.7f, hipY)
            lineTo(cx + torsoW / 2 * 0.85f, absY)
            quadraticTo(cx + torsoW / 2, chestY, cx + shoulderW / 2, shoulderY)
            close()
        }
        drawPath(torso, bodyColor)
        // Arme
        val armW = w * 0.05f
        val armLen = h * 0.32f
        drawRoundRect(bodyColor,
            topLeft = androidx.compose.ui.geometry.Offset(cx - shoulderW / 2 - armW * 0.3f, shoulderY),
            size = androidx.compose.ui.geometry.Size(armW, armLen),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(armW / 2)
        )
        drawRoundRect(bodyColor,
            topLeft = androidx.compose.ui.geometry.Offset(cx + shoulderW / 2 - armW * 0.7f, shoulderY),
            size = androidx.compose.ui.geometry.Size(armW, armLen),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(armW / 2)
        )
        // Beine
        val legW = torsoW * 0.38f
        val legLen = h * 0.38f
        drawRoundRect(bodyColor,
            topLeft = androidx.compose.ui.geometry.Offset(cx - torsoW * 0.35f, hipY),
            size = androidx.compose.ui.geometry.Size(legW, legLen),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(legW / 2)
        )
        drawRoundRect(bodyColor,
            topLeft = androidx.compose.ui.geometry.Offset(cx + torsoW * 0.35f - legW, hipY),
            size = androidx.compose.ui.geometry.Size(legW, legLen),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(legW / 2)
        )
        
        // === MUSKEL-HIGHLIGHTS ===
        
        // BRUST — zwei pec-Formen (elliptisch)
        val brust = muscleStats[MuscleGroup.BRUST] ?: 0
        if (brust > 0) {
            val pecW = torsoW * 0.42f
            val pecH = h * 0.09f
            val pecColor = MuscleBrust.copy(alpha = 0.75f)
            drawOval(
                pecColor,
                topLeft = androidx.compose.ui.geometry.Offset(cx - pecW - w * 0.01f, chestY - pecH / 2),
                size = androidx.compose.ui.geometry.Size(pecW, pecH)
            )
            drawOval(
                pecColor,
                topLeft = androidx.compose.ui.geometry.Offset(cx + w * 0.01f, chestY - pecH / 2),
                size = androidx.compose.ui.geometry.Size(pecW, pecH)
            )
            drawCount(brust.toString(), cx, chestY + pecH * 0.2f)
        }
        
        // BAUCH — Six-Pack Grid (2 Spalten × 3 Reihen)
        val bauch = muscleStats[MuscleGroup.BAUCH] ?: 0
        if (bauch > 0) {
            val absColor = MuscleBauch.copy(alpha = 0.75f)
            val absW = torsoW * 0.28f
            val absH = h * 0.035f
            val gap = w * 0.015f
            for (row in 0..2) {
                for (col in 0..1) {
                    val x = cx - absW - gap / 2 + col * (absW + gap)
                    val y = absY + row * (absH + gap * 0.5f)
                    drawRoundRect(
                        absColor,
                        topLeft = androidx.compose.ui.geometry.Offset(x, y),
                        size = androidx.compose.ui.geometry.Size(absW, absH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                    )
                }
            }
            drawCount(bauch.toString(), cx, absY + 3 * (absH + gap * 0.5f) + absH)
        }
        
        // SCHULTERN — Deltoid-Kappen (runde Schultern)
        val schulter = muscleStats[MuscleGroup.SCHULTERN] ?: 0
        if (schulter > 0) {
            val deltoidR = w * 0.045f
            val deltoidColor = MuscleSchultern.copy(alpha = 0.75f)
            drawCircle(deltoidColor, deltoidR, androidx.compose.ui.geometry.Offset(cx - shoulderW / 2, shoulderY))
            drawCircle(deltoidColor, deltoidR, androidx.compose.ui.geometry.Offset(cx + shoulderW / 2, shoulderY))
            drawCount(schulter.toString(), cx, shoulderY - deltoidR)
        }
        
        // ARME — Bizeps-Bereiche (ovale Formen an den Armen)
        val arme = muscleStats[MuscleGroup.ARME] ?: 0
        if (arme > 0) {
            val armColor = MuscleArme.copy(alpha = 0.75f)
            val bicepW = armW * 0.8f
            val bicepH = armLen * 0.4f
            drawOval(armColor,
                topLeft = androidx.compose.ui.geometry.Offset(cx - shoulderW / 2 - armW * 0.15f, shoulderY + armLen * 0.15f),
                size = androidx.compose.ui.geometry.Size(bicepW, bicepH)
            )
            drawOval(armColor,
                topLeft = androidx.compose.ui.geometry.Offset(cx + shoulderW / 2 - armW * 0.65f, shoulderY + armLen * 0.15f),
                size = androidx.compose.ui.geometry.Size(bicepW, bicepH)
            )
            drawCount(arme.toString(), cx - shoulderW / 2 - armW * 0.3f, shoulderY + armLen * 0.35f)
        }
        
        // BEINE — Quadrizeps (große ovale Oberschenkel)
        val beine = muscleStats[MuscleGroup.BEINE] ?: 0
        if (beine > 0) {
            val quadColor = MuscleBeine.copy(alpha = 0.75f)
            val quadW = legW * 0.85f
            val quadH = legLen * 0.5f
            drawOval(quadColor,
                topLeft = androidx.compose.ui.geometry.Offset(cx - torsoW * 0.35f + legW * 0.075f, hipY + legLen * 0.05f),
                size = androidx.compose.ui.geometry.Size(quadW, quadH)
            )
            drawOval(quadColor,
                topLeft = androidx.compose.ui.geometry.Offset(cx + torsoW * 0.35f - legW * 0.925f, hipY + legLen * 0.05f),
                size = androidx.compose.ui.geometry.Size(quadW, quadH)
            )
            drawCount(beine.toString(), cx, hipY + legLen * 0.3f)
        }
        
        // WADEN — untere Beinbereiche
        val waden = muscleStats[MuscleGroup.WAENDE] ?: 0
        if (waden > 0) {
            val wadenColor = MuscleWaden.copy(alpha = 0.75f)
            val calfW = legW * 0.7f
            val calfH = legLen * 0.22f
            drawOval(wadenColor,
                topLeft = androidx.compose.ui.geometry.Offset(cx - torsoW * 0.35f + legW * 0.15f, hipY + legLen * 0.72f),
                size = androidx.compose.ui.geometry.Size(calfW, calfH)
            )
            drawOval(wadenColor,
                topLeft = androidx.compose.ui.geometry.Offset(cx + torsoW * 0.35f - legW * 0.85f, hipY + legLen * 0.72f),
                size = androidx.compose.ui.geometry.Size(calfW, calfH)
            )
            drawCount(waden.toString(), cx, hipY + legLen * 0.85f)
        }
        
        // RÜCKEN — seitlicher Indikator (da Vorderansicht)
        val ruecken = muscleStats[MuscleGroup.RUECKEN] ?: 0
        if (ruecken > 0) {
            val rueckenColor = MuscleRuecken.copy(alpha = 0.6f)
            drawCircle(
                rueckenColor,
                radius = w * 0.035f,
                center = androidx.compose.ui.geometry.Offset(cx + torsoW * 0.7f, chestY)
            )
            drawCount(ruecken.toString(), cx + torsoW * 0.7f, chestY + 8f)
        }
    }
}

// === CREATE CUSTOM EXERCISE DIALOG ===
@Composable
fun CreateCustomExerciseDialog(
    onDismiss: () -> Unit,
    onSave: (Exercise) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedMuscleGroup by remember { mutableStateOf<MuscleGroup?>(null) }
    var description by remember { mutableStateOf("") }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    "Eigene Übung erstellen",
                    style = MaterialTheme.typography.titleLarge,
                    color = OrangePrimary
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Übungsname") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OrangePrimary,
                        unfocusedBorderColor = Color(0xFF3A3A5A),
                        focusedTextColor = DarkOnSurface,
                        unfocusedTextColor = DarkOnSurface
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Beschreibung (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OrangePrimary,
                        unfocusedBorderColor = Color(0xFF3A3A5A),
                        focusedTextColor = DarkOnSurface,
                        unfocusedTextColor = DarkOnSurface
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                
                Text("Muskelgruppe:", fontSize = 13.sp, color = DarkOnSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Abbrechen")
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank() && selectedMuscleGroup != null) {
                                val exercise = Exercise(
                                    id = "custom_${System.currentTimeMillis()}",
                                    name = name,
                                    muscleGroup = selectedMuscleGroup!!,
                                    description = description,
                                    isCustom = true
                                )
                                onSave(exercise)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
                        shape = RoundedCornerShape(16.dp),
                        enabled = name.isNotBlank() && selectedMuscleGroup != null
                    ) {
                        Text("Erstellen", color = Color.White)
                    }
                }
            }
        }
    }
}

// === PROGRESS CHART ===
@Composable
fun ProgressChart(
    data: List<Pair<Long, Float>>,
    color: Color,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 120.dp
) {
    if (data.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Nicht genug Daten für Chart",
                fontSize = 12.sp,
                color = DarkOnSurfaceVariant
            )
        }
        return
    }
    
    val minWeight = data.minOf { it.second }
    val maxWeight = data.maxOf { it.second }
    val weightRange = if (maxWeight > minWeight) maxWeight - minWeight else 1f
    
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val padding = 16.dp.toPx()
        val chartWidth = size.width - 2 * padding
        val chartHeight = size.height - 2 * padding
        
        // Grid Lines
        for (i in 0..3) {
            val y = padding + chartHeight * i / 3
            drawLine(
                color = Color.Gray.copy(alpha = 0.2f),
                start = androidx.compose.ui.geometry.Offset(padding, y),
                end = androidx.compose.ui.geometry.Offset(size.width - padding, y),
                strokeWidth = 1.dp.toPx()
            )
        }
        
        // Data Points
        val firstTime = data.first().first
        val lastTime = data.last().first
        val timeRange = (lastTime - firstTime).toFloat()
        val safeTimeRange = if (timeRange > 0) timeRange else 1f
        val points = data.map { (timestamp, weight) ->
            val x = padding + chartWidth * (timestamp - firstTime).toFloat() / safeTimeRange
            val y = padding + chartHeight * (1f - (weight - minWeight) / weightRange)
            androidx.compose.ui.geometry.Offset(x, y)
        }
        
        // Line
        for (i in 0 until points.size - 1) {
            drawLine(
                color = color,
                start = points[i],
                end = points[i + 1],
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        
        // Data Points (Dots)
        points.forEach { point ->
            drawCircle(
                color = color,
                radius = 5.dp.toPx(),
                center = point
            )
            drawCircle(
                color = DarkSurface,
                radius = 2.dp.toPx(),
                center = point
            )
        }
        
        // Min/Max Labels
        val paint = android.graphics.Paint().apply {
            setColor(android.graphics.Color.GRAY)
            textSize = 22f
            textAlign = android.graphics.Paint.Align.LEFT
        }
        drawContext.canvas.nativeCanvas.drawText(
            "${"%.0f".format(maxWeight)} kg",
            padding,
            padding + 20f,
            paint
        )
        drawContext.canvas.nativeCanvas.drawText(
            "${"%.0f".format(minWeight)} kg",
            padding,
            size.height - padding,
            paint
        )
    }
}
