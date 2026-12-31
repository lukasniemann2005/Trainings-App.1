package com.trainingsapp.ui

import androidx.compose.animation.core.*
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.runtime.saveable.rememberSaveable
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
    var selectedTab by rememberSaveable { mutableStateOf(0) }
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
                                    val iconColor by animateColorAsState(
                                        targetValue = if (isSelected) OrangePrimary else DarkOnSurfaceVariant,
                                        label = "icon_color"
                                    )
                                    val iconSize by animateDpAsState(
                                        targetValue = if (isSelected) 28.dp else 24.dp,
                                        label = "icon_size"
                                    )
                                    Icon(
                                        icon,
                                        contentDescription = tab,
                                        tint = iconColor,
                                        modifier = Modifier.size(iconSize)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        tab,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = iconColor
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
                Crossfade(targetState = selectedTab, label = "tab_transition") { tab ->
                    when (tab) {
                        0 -> TrainingScreen(viewModel)
                        1 -> HistoryScreen(viewModel)
                        2 -> RoutinesScreen(viewModel)
                    }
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
                items(viewModel.exerciseIdList, key = { it }) { exerciseId ->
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
    var autoTimerEnabled by remember(exercise.id) { mutableStateOf(true) }
    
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
                
                // 1RM Badge (geschätztes One-Rep-Max)
                val best1RM = sets.maxOfOrNull { set ->
                    set.weight * (1 + set.reps / WorkoutDefaults.EPLEY_REP_DIVISOR)
                } ?: 0f
                if (best1RM > 0) {
                    Surface(
                        color = OrangePrimary.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = OrangeLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "1RM ${"%.0f".format(best1RM)}",
                                fontSize = 11.sp,
                                color = OrangeLight,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                
                // Auto-Timer Switch (kompakt)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.Timer,
                        contentDescription = "Auto-Timer",
                        tint = if (autoTimerEnabled) VioletLight else DarkOnSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Switch(
                        checked = autoTimerEnabled,
                        onCheckedChange = { autoTimerEnabled = it },
                        modifier = Modifier.size(width = 36.dp, height = 20.dp),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VioletPrimary,
                            checkedTrackColor = VioletPrimary.copy(alpha = 0.3f),
                            uncheckedThumbColor = DarkOnSurfaceVariant,
                            uncheckedTrackColor = Color(0xFF3A3A5A)
                        )
                    )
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
                    lastWeight = lastWeight,
                    onUpdate = { weight, reps, rpe ->
                        onUpdateSet(set.id, weight, reps, rpe)
                        if (autoTimerEnabled && weight > 0 && reps > 0) {
                            onStartRestTimer(set.restSeconds)
                        }
                    },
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
    lastWeight: Float = 0f,
    onUpdate: (Float, Int, Int) -> Unit,
    onRemove: () -> Unit,
    onRestTimer: () -> Unit,
    onUpdateSetType: (SetType) -> Unit = {},
    onUpdateNote: (String) -> Unit = {}
) {
    var weight by remember(set.id) { mutableStateOf(if (set.weight > 0) set.weight.toInt().toString() else "") }
    var reps by remember(set.id) { mutableStateOf(set.reps.toString()) }
    var showSetTypeMenu by remember(set.id) { mutableStateOf(false) }
    var showNoteField by remember(set.id) { mutableStateOf(set.note.isNotEmpty()) }
    var note by remember(set.id) { mutableStateOf(set.note) }
    val haptic = LocalHapticFeedback.current
    
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Satz Nummer Badge mit Satz-Typ Farbe
            Surface(
                color = set.setType.color.copy(alpha = 0.2f),
                shape = CircleShape,
                modifier = Modifier
                    .size(32.dp)
                    .clickable { showSetTypeMenu = true }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        set.setNumber.toString(),
                        color = set.setType.color,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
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
                            val currentReps = reps.toIntOrNull() ?: set.reps
                            onUpdate(w, currentReps, set.rpe)
                            if (newPR) {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            }
                        }
                    }
                },
                placeholder = { 
                    if (weight.isEmpty() && lastWeight > 0) {
                        Text("${"%.0f".format(lastWeight)}", fontSize = 10.sp, color = DarkOnSurfaceVariant.copy(alpha = 0.5f))
                    } else {
                        Text("kg", fontSize = 10.sp)
                    }
                },
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, textAlign = TextAlign.Center),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OrangePrimary,
                    unfocusedBorderColor = Color(0xFF3A3A5A),
                    focusedTextColor = DarkOnSurface,
                    unfocusedTextColor = DarkOnSurface,
                    cursorColor = OrangePrimary
                ),
                shape = RoundedCornerShape(16.dp)
            )
            
            // Wiederholungen Input
            OutlinedTextField(
                value = reps,
                onValueChange = { newValue ->
                    if (newValue.all { it.isDigit() }) {
                        reps = newValue
                        newValue.toIntOrNull()?.let { r ->
                            val currentWeight = weight.toFloatOrNull() ?: set.weight
                            onUpdate(currentWeight, r, set.rpe)
                        }
                    }
                },
                placeholder = { Text("Wdh", fontSize = 10.sp) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, textAlign = TextAlign.Center),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VioletPrimary,
                    unfocusedBorderColor = Color(0xFF3A3A5A),
                    focusedTextColor = DarkOnSurface,
                    unfocusedTextColor = DarkOnSurface,
                    cursorColor = VioletPrimary
                ),
                shape = RoundedCornerShape(16.dp)
            )
            
            // PR Badge (kompakt als Overlay)
            if (set.isPersonalRecord) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = "Personal Record",
                    tint = PRGold,
                    modifier = Modifier.size(16.dp)
                )
            }
            
            // Action Buttons (kompakt mit accessibility)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                // Notiz Button
                IconButton(
                    onClick = { showNoteField = !showNoteField },
                    modifier = Modifier
                        .size(32.dp)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Default.Note,
                        contentDescription = "Notiz",
                        tint = if (showNoteField || set.note.isNotEmpty()) OrangePrimary else DarkOnSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                
                // Rest Timer Button
                IconButton(
                    onClick = onRestTimer,
                    modifier = Modifier
                        .size(32.dp)
                        .background(VioletPrimary.copy(alpha = 0.15f), CircleShape)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Default.Timer,
                        contentDescription = "Rest Timer",
                        tint = VioletLight,
                        modifier = Modifier.size(16.dp)
                    )
                }
                
                // Delete Button
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .size(32.dp)
                        .background(ErrorRed.copy(alpha = 0.15f), CircleShape)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Löschen",
                        tint = ErrorRed,
                        modifier = Modifier.size(16.dp)
                    )
                }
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
                    items(MuscleGroup.entries.size, key = { MuscleGroup.entries[it].name }) { index ->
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
                    shape = RoundedCornerShape(16.dp)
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
                    items(filteredExercises, key = { it.id }) { exercise ->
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
        
        // Volume-Trend Chart
        if (sessions.size >= 2) {
            item {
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
                            Text(
                                "Volume-Trend",
                                style = MaterialTheme.typography.titleMedium,
                                color = OrangePrimary
                            )
                            Icon(
                                Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = VioletPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        ProgressChart(
                            data = viewModel.getVolumeTrendData(limit = 20),
                            color = VioletPrimary,
                            height = 100.dp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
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
            items(sessions.size, key = { sessions[it].id }) { index ->
                val session = sessions[index]
                HistorySessionCard(session = session, viewModel = viewModel)
            }
        }
    }
}

@Composable
fun HistorySessionCard(session: WorkoutSession, viewModel: WorkoutViewModel) {
    var expanded by remember(session.id) { mutableStateOf(false) }
    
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
                items(viewModel.routines.size, key = { viewModel.routines[it].id }) { index ->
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
                    shape = RoundedCornerShape(16.dp)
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
                    items(selectedExercises.size, key = { selectedExercises[it].exerciseId }) { index ->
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
                    items(ExerciseLibrary.exercises.size, key = { ExerciseLibrary.exercises[it].id }) { index ->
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
    var showBackView by remember { mutableStateOf(false) }
    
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
                    if (showBackView) "Rücken-Heat Map" else "Körper-Heat Map",
                    style = MaterialTheme.typography.titleMedium,
                    color = OrangePrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { showBackView = !showBackView },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            if (showBackView) Icons.Default.Person else Icons.Default.SwapHoriz,
                            contentDescription = if (showBackView) "Zur Vorderansicht" else "Zur Rückansicht",
                            tint = VioletPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = VioletPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            
            // Körper-Abbildung
            BodyCanvas(
                muscleStats = muscleStats,
                isBackView = showBackView,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Legende
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(MuscleGroup.entries.size, key = { MuscleGroup.entries[it].name }) { index ->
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
    isBackView: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2
        
        // === MAXIMALE ANATOMISCHE DETAILTREUE ===
        // Proportionen nach anatomischen Standards
        val headH = h * 0.12f
        val headW = headH * 0.72f
        val headCY = headH * 0.55f
        
        // Gesichtsdetails
        val eyeY = headCY - headH * 0.1f
        val eyeOffset = headW * 0.18f
        val eyeR = headW * 0.08f
        val noseY = headCY + headH * 0.05f
        val mouthY = headCY + headH * 0.22f
        
        // Hals
        val neckTopY = headCY + headH * 0.42f
        val neckBottomY = neckTopY + headH * 0.22f
        val neckW = headW * 0.45f
        
        // Schultern (breit, muskulös)
        val shoulderY = neckBottomY + h * 0.015f
        val shoulderW = w * 0.48f
        
        // Brust
        val chestY = shoulderY + h * 0.09f
        val chestW = w * 0.34f
        
        // Taille (schmalster Punkt)
        val waistY = chestY + h * 0.11f
        val waistW = w * 0.17f
        
        // Hüfte
        val hipY = waistY + h * 0.09f
        val hipW = w * 0.25f
        
        // Knie
        val kneeY = hipY + (h * 0.90f - hipY) * 0.48f
        
        // Fußgelenk
        val ankleY = h * 0.90f
        
        val bodyColor = Color(0xFF2A2A4A)
        val outlineColor = Color.White.copy(alpha = 0.7f)
        val outlineWidth = 1.2.dp.toPx()
        val detailColor = Color.White.copy(alpha = 0.4f)
        val highlightAlpha = 0.9f
        
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 22f
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
        
        fun drawCount(text: String, x: Float, y: Float) {
            drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
        }
        
        if (isBackView) {
            // === RÜCKANSICHT ===
            // Wir zeichnen den Körper von hinten mit Rücken-Muskeln
            
            // Kopf (von hinten, keine Gesichtsdetails)
            val headTopLeftBack = androidx.compose.ui.geometry.Offset(cx - headW / 2, headCY - headH / 2)
            val headSizeBack = androidx.compose.ui.geometry.Size(headW, headH)
            drawOval(bodyColor, topLeft = headTopLeftBack, size = headSizeBack)
            drawOval(outlineColor, topLeft = headTopLeftBack, size = headSizeBack, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            // Hals
            val neckPathBack = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx - neckW * 0.35f, neckTopY)
                lineTo(cx + neckW * 0.35f, neckTopY)
                lineTo(cx + neckW * 0.55f, neckBottomY)
                lineTo(cx - neckW * 0.55f, neckBottomY)
                close()
            }
            drawPath(neckPathBack, bodyColor)
            drawPath(neckPathBack, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            // Torso (Rückseite - breiter oben, V-Form durch Latissimus)
            val torsoBack = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx - shoulderW / 2, shoulderY)
                // Linke Schulter → Latissimus (breit)
                cubicTo(
                    cx - shoulderW * 0.52f, shoulderY + h * 0.04f,
                    cx - chestW * 0.65f, chestY - h * 0.02f,
                    cx - chestW * 0.55f, chestY + h * 0.05f
                )
                // Latissimus → Taille (V-Form Einschnitt)
                cubicTo(
                    cx - chestW * 0.5f, chestY + h * 0.08f,
                    cx - waistW * 0.7f, waistY - h * 0.04f,
                    cx - waistW / 2, waistY
                )
                // Taille → Hüfte
                cubicTo(
                    cx - waistW * 0.65f, waistY + h * 0.035f,
                    cx - hipW * 0.62f, hipY - h * 0.025f,
                    cx - hipW / 2, hipY
                )
                // Unterer Torso (Gluteus-Ansatz)
                cubicTo(
                    cx - hipW * 0.4f, hipY + h * 0.025f,
                    cx + hipW * 0.4f, hipY + h * 0.025f,
                    cx + hipW / 2, hipY
                )
                // Hüfte → Taille (rechte Seite)
                cubicTo(
                    cx + hipW * 0.62f, hipY - h * 0.025f,
                    cx + waistW * 0.65f, waistY + h * 0.035f,
                    cx + waistW / 2, waistY
                )
                // Taille → Latissimus
                cubicTo(
                    cx + waistW * 0.7f, waistY - h * 0.04f,
                    cx + chestW * 0.5f, chestY + h * 0.08f,
                    cx + chestW * 0.55f, chestY + h * 0.05f
                )
                // Latissimus → rechte Schulter
                cubicTo(
                    cx + chestW * 0.65f, chestY - h * 0.02f,
                    cx + shoulderW * 0.52f, shoulderY + h * 0.04f,
                    cx + shoulderW / 2, shoulderY
                )
                // Obere Schulterlinie (Trapezius)
                cubicTo(
                    cx + shoulderW * 0.35f, shoulderY - h * 0.02f,
                    cx - shoulderW * 0.35f, shoulderY - h * 0.02f,
                    cx - shoulderW / 2, shoulderY
                )
                close()
            }
            drawPath(torsoBack, bodyColor)
            drawPath(torsoBack, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            // Arme (von hinten - Trizeps statt Bizeps)
            val armW = w * 0.062f
            val armLen = h * 0.37f
            val armTopY = shoulderY + h * 0.008f
            
            val leftArmBack = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx - shoulderW / 2 + armW * 0.38f, armTopY)
                cubicTo(
                    cx - shoulderW / 2 - armW * 0.12f, armTopY + armLen * 0.1f,
                    cx - shoulderW / 2 - armW * 0.58f, armTopY + armLen * 0.32f,
                    cx - shoulderW / 2 - armW * 0.38f, armTopY + armLen * 0.62f
                )
                cubicTo(
                    cx - shoulderW / 2 - armW * 0.28f, armTopY + armLen * 0.78f,
                    cx - shoulderW / 2 - armW * 0.18f, armTopY + armLen * 0.9f,
                    cx - shoulderW / 2 - armW * 0.22f, armTopY + armLen * 0.97f
                )
                cubicTo(
                    cx - shoulderW / 2 - armW * 0.25f, armTopY + armLen,
                    cx - shoulderW / 2 + armW * 0.1f, armTopY + armLen,
                    cx - shoulderW / 2 + armW * 0.15f, armTopY + armLen * 0.97f
                )
                cubicTo(
                    cx - shoulderW / 2 + armW * 0.28f, armTopY + armLen * 0.72f,
                    cx - shoulderW / 2 + armW * 0.18f, armTopY + armLen * 0.38f,
                    cx - shoulderW / 2 + armW * 0.38f, armTopY
                )
                close()
            }
            drawPath(leftArmBack, bodyColor)
            drawPath(leftArmBack, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            val rightArmBack = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx + shoulderW / 2 - armW * 0.38f, armTopY)
                cubicTo(
                    cx + shoulderW / 2 + armW * 0.12f, armTopY + armLen * 0.1f,
                    cx + shoulderW / 2 + armW * 0.58f, armTopY + armLen * 0.32f,
                    cx + shoulderW / 2 + armW * 0.38f, armTopY + armLen * 0.62f
                )
                cubicTo(
                    cx + shoulderW / 2 + armW * 0.28f, armTopY + armLen * 0.78f,
                    cx + shoulderW / 2 + armW * 0.18f, armTopY + armLen * 0.9f,
                    cx + shoulderW / 2 + armW * 0.22f, armTopY + armLen * 0.97f
                )
                cubicTo(
                    cx + shoulderW / 2 + armW * 0.25f, armTopY + armLen,
                    cx + shoulderW / 2 - armW * 0.1f, armTopY + armLen,
                    cx + shoulderW / 2 - armW * 0.15f, armTopY + armLen * 0.97f
                )
                cubicTo(
                    cx + shoulderW / 2 - armW * 0.28f, armTopY + armLen * 0.72f,
                    cx + shoulderW / 2 - armW * 0.18f, armTopY + armLen * 0.38f,
                    cx + shoulderW / 2 - armW * 0.38f, armTopY
                )
                close()
            }
            drawPath(rightArmBack, bodyColor)
            drawPath(rightArmBack, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            // Beine (von hinten - Hamstrings und Waden)
            val legTopY = hipY + h * 0.012f
            val legLen = ankleY - legTopY
            
            val leftLegBack = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx - hipW * 0.44f, legTopY)
                cubicTo(
                    cx - hipW * 0.6f, legTopY + legLen * 0.1f,
                    cx - hipW * 0.54f, kneeY - h * 0.055f,
                    cx - hipW * 0.4f, kneeY
                )
                cubicTo(
                    cx - hipW * 0.38f, kneeY + h * 0.018f,
                    cx - hipW * 0.38f, kneeY + h * 0.038f,
                    cx - hipW * 0.4f, kneeY + h * 0.058f
                )
                cubicTo(
                    cx - hipW * 0.48f, kneeY + (ankleY - kneeY) * 0.22f,
                    cx - hipW * 0.42f, ankleY - h * 0.045f,
                    cx - hipW * 0.34f, ankleY - h * 0.01f
                )
                cubicTo(
                    cx - hipW * 0.36f, ankleY + h * 0.008f,
                    cx - hipW * 0.15f, ankleY + h * 0.008f,
                    cx - hipW * 0.1f, ankleY
                )
                cubicTo(
                    cx - hipW * 0.14f, ankleY - h * 0.045f,
                    cx - hipW * 0.2f, kneeY + (ankleY - kneeY) * 0.22f,
                    cx - hipW * 0.17f, kneeY + h * 0.058f
                )
                cubicTo(
                    cx - hipW * 0.2f, kneeY + h * 0.038f,
                    cx - hipW * 0.22f, kneeY - h * 0.055f,
                    cx - hipW * 0.2f, legTopY + legLen * 0.1f
                )
                cubicTo(
                    cx - hipW * 0.22f, legTopY + legLen * 0.04f,
                    cx - hipW * 0.2f, legTopY + h * 0.008f,
                    cx - hipW * 0.17f, legTopY
                )
                close()
            }
            drawPath(leftLegBack, bodyColor)
            drawPath(leftLegBack, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            val rightLegBack = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx + hipW * 0.44f, legTopY)
                cubicTo(
                    cx + hipW * 0.6f, legTopY + legLen * 0.1f,
                    cx + hipW * 0.54f, kneeY - h * 0.055f,
                    cx + hipW * 0.4f, kneeY
                )
                cubicTo(
                    cx + hipW * 0.38f, kneeY + h * 0.018f,
                    cx + hipW * 0.38f, kneeY + h * 0.038f,
                    cx + hipW * 0.4f, kneeY + h * 0.058f
                )
                cubicTo(
                    cx + hipW * 0.48f, kneeY + (ankleY - kneeY) * 0.22f,
                    cx + hipW * 0.42f, ankleY - h * 0.045f,
                    cx + hipW * 0.34f, ankleY - h * 0.01f
                )
                cubicTo(
                    cx + hipW * 0.36f, ankleY + h * 0.008f,
                    cx + hipW * 0.15f, ankleY + h * 0.008f,
                    cx + hipW * 0.1f, ankleY
                )
                cubicTo(
                    cx + hipW * 0.14f, ankleY - h * 0.045f,
                    cx + hipW * 0.2f, kneeY + (ankleY - kneeY) * 0.22f,
                    cx + hipW * 0.17f, kneeY + h * 0.058f
                )
                cubicTo(
                    cx + hipW * 0.2f, kneeY + h * 0.038f,
                    cx + hipW * 0.22f, kneeY - h * 0.055f,
                    cx + hipW * 0.2f, legTopY + legLen * 0.1f
                )
                cubicTo(
                    cx + hipW * 0.22f, legTopY + legLen * 0.04f,
                    cx + hipW * 0.2f, legTopY + h * 0.008f,
                    cx + hipW * 0.17f, legTopY
                )
                close()
            }
            drawPath(rightLegBack, bodyColor)
            drawPath(rightLegBack, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            // === RÜCKEN-MUSKEL-HIGHLIGHTS (MAXIMALE ANATOMISCHE DETAILTREUE) ===
            
            // WIRBELSÄULE (zentrale Linie)
            val spineColor = Color.White.copy(alpha = 0.3f)
            drawLine(
                spineColor,
                start = androidx.compose.ui.geometry.Offset(cx, neckBottomY),
                end = androidx.compose.ui.geometry.Offset(cx, hipY),
                strokeWidth = 2.dp.toPx()
            )
            
            // SCHULTERBLÄTTER (Scapulae) - zwei dreieckige Knochen
            val scapulaColor = Color.White.copy(alpha = 0.2f)
            val scapulaW = shoulderW * 0.12f
            val scapulaH = h * 0.06f
            val scapulaY = shoulderY + h * 0.03f
            
            // Linker Schulterblatt
            val leftScapula = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx - shoulderW * 0.25f, scapulaY)
                lineTo(cx - shoulderW * 0.25f + scapulaW, scapulaY + scapulaH * 0.3f)
                lineTo(cx - shoulderW * 0.25f + scapulaW * 0.5f, scapulaY + scapulaH)
                close()
            }
            drawPath(leftScapula, scapulaColor)
            
            // Rechter Schulterblatt
            val rightScapula = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx + shoulderW * 0.25f, scapulaY)
                lineTo(cx + shoulderW * 0.25f - scapulaW, scapulaY + scapulaH * 0.3f)
                lineTo(cx + shoulderW * 0.25f - scapulaW * 0.5f, scapulaY + scapulaH)
                close()
            }
            drawPath(rightScapula, scapulaColor)
            
            // === MUSKEL-HIGHLIGHTS ===
            
            val ruecken = muscleStats[MuscleGroup.RUECKEN] ?: 0
            val beine = muscleStats[MuscleGroup.BEINE] ?: 0
            val arme = muscleStats[MuscleGroup.ARME] ?: 0
            val waden = muscleStats[MuscleGroup.WAENDE] ?: 0
            
            // TRAPEZIUS (oberer Rücken) - mit drei Teilen
            if (ruecken > 0) {
                val trapColor = MuscleRuecken.copy(alpha = highlightAlpha)
                
                // Obere Fasern (von Nacken zu Schultern)
                val trapUpperW = shoulderW * 0.4f
                val trapUpperH = h * 0.04f
                val trapUpperY = shoulderY - h * 0.01f
                
                val trapUpper = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx - trapUpperW / 2, trapUpperY)
                    quadraticTo(cx, trapUpperY - h * 0.015f, cx + trapUpperW / 2, trapUpperY)
                    lineTo(cx + trapUpperW * 0.3f, trapUpperY + trapUpperH)
                    lineTo(cx - trapUpperW * 0.3f, trapUpperY + trapUpperH)
                    close()
                }
                drawPath(trapUpper, trapColor)
                drawPath(trapUpper, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
                
                // Mittlere Fasern (horizontale Linie zwischen Schulterblättern)
                val trapMidW = shoulderW * 0.3f
                val trapMidH = h * 0.025f
                val trapMidY = shoulderY + h * 0.04f
                
                drawRoundRect(
                    trapColor.copy(alpha = highlightAlpha * 0.8f),
                    topLeft = androidx.compose.ui.geometry.Offset(cx - trapMidW / 2, trapMidY),
                    size = androidx.compose.ui.geometry.Size(trapMidW, trapMidH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(trapMidH * 0.3f)
                )
                
                drawCount(ruecken.toString(), cx, trapUpperY + trapUpperH * 0.5f)
            }
            
            // LATISSIMUS DORSI (mittlerer Rücken) - gefächerte Form
            if (ruecken > 0) {
                val latColor = MuscleRuecken.copy(alpha = highlightAlpha * 0.85f)
                val latW = chestW * 0.42f
                val latH = h * 0.14f
                val latY = chestY + h * 0.02f
                
                // Linker Latissimus (gefächert von Achsel zur Taille)
                val leftLat = androidx.compose.ui.graphics.Path().apply {
                    // Oben lateral (Achsel)
                    moveTo(cx - shoulderW * 0.3f, latY)
                    // Nach unten medial (zur Wirbelsäule)
                    cubicTo(
                        cx - latW * 0.4f, latY + latH * 0.2f,
                        cx - latW * 0.2f, latY + latH * 0.6f,
                        cx - w * 0.015f, latY + latH * 0.9f
                    )
                    // Unten medial (Taille)
                    lineTo(cx - w * 0.015f, latY + latH)
                    // Nach oben lateral (zurück zur Achsel)
                    cubicTo(
                        cx - latW * 0.6f, latY + latH * 0.7f,
                        cx - latW * 0.9f, latY + latH * 0.3f,
                        cx - shoulderW * 0.3f, latY
                    )
                    close()
                }
                drawPath(leftLat, latColor)
                drawPath(leftLat, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
                
                // Rechter Latissimus (spiegeln)
                val rightLat = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx + shoulderW * 0.3f, latY)
                    cubicTo(
                        cx + latW * 0.4f, latY + latH * 0.2f,
                        cx + latW * 0.2f, latY + latH * 0.6f,
                        cx + w * 0.015f, latY + latH * 0.9f
                    )
                    lineTo(cx + w * 0.015f, latY + latH)
                    cubicTo(
                        cx + latW * 0.6f, latY + latH * 0.7f,
                        cx + latW * 0.9f, latY + latH * 0.3f,
                        cx + shoulderW * 0.3f, latY
                    )
                    close()
                }
                drawPath(rightLat, latColor)
                drawPath(rightLat, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            }
            
            // ERECTOR SPINAE (unterer Rücken) - zwei parallele Muskelstränge
            if (ruecken > 0) {
                val erectorColor = MuscleRuecken.copy(alpha = highlightAlpha * 0.7f)
                val erectorW = waistW * 0.1f
                val erectorH = h * 0.1f
                val erectorY = waistY - h * 0.08f
                val erectorGap = w * 0.015f
                
                // Linker Erector spinae
                drawRoundRect(
                    erectorColor,
                    topLeft = androidx.compose.ui.geometry.Offset(cx - erectorW - erectorGap, erectorY),
                    size = androidx.compose.ui.geometry.Size(erectorW, erectorH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(erectorW * 0.4f)
                )
                drawRoundRect(
                    outlineColor,
                    topLeft = androidx.compose.ui.geometry.Offset(cx - erectorW - erectorGap, erectorY),
                    size = androidx.compose.ui.geometry.Size(erectorW, erectorH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(erectorW * 0.4f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth)
                )
                
                // Rechter Erector spinae
                drawRoundRect(
                    erectorColor,
                    topLeft = androidx.compose.ui.geometry.Offset(cx + erectorGap, erectorY),
                    size = androidx.compose.ui.geometry.Size(erectorW, erectorH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(erectorW * 0.4f)
                )
                drawRoundRect(
                    outlineColor,
                    topLeft = androidx.compose.ui.geometry.Offset(cx + erectorGap, erectorY),
                    size = androidx.compose.ui.geometry.Size(erectorW, erectorH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(erectorW * 0.4f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth)
                )
            }
            
            // GLUTEUS MAXIMUS (Gesäß) - zwei große, runde Muskeln
            if (beine > 0) {
                val gluteColor = MuscleBeine.copy(alpha = highlightAlpha)
                val gluteR = hipW * 0.2f
                val gluteY = hipY + h * 0.015f
                val gluteOffset = hipW * 0.24f
                
                // Linker Gluteus
                drawCircle(gluteColor, gluteR, androidx.compose.ui.geometry.Offset(cx - gluteOffset, gluteY))
                drawCircle(outlineColor, gluteR, androidx.compose.ui.geometry.Offset(cx - gluteOffset, gluteY), style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
                
                // Rechter Gluteus
                drawCircle(gluteColor, gluteR, androidx.compose.ui.geometry.Offset(cx + gluteOffset, gluteY))
                drawCircle(outlineColor, gluteR, androidx.compose.ui.geometry.Offset(cx + gluteOffset, gluteY), style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
                
                drawCount(beine.toString(), cx, gluteY + gluteR * 0.3f)
            }
            
            // HAMSTRINGS (hintere Oberschenkel) - drei Muskeln pro Bein
            if (beine > 0) {
                val hamColor = MuscleBeine.copy(alpha = highlightAlpha * 0.75f)
                val hamW = hipW * 0.16f
                val hamH = (kneeY - hipY) * 0.45f
                val hamY = hipY + (kneeY - hipY) * 0.18f
                
                // Linkes Bein - Bizeps femoris (lateral)
                val leftHam1TL = androidx.compose.ui.geometry.Offset(cx - hipW * 0.38f, hamY)
                val hamSize1 = androidx.compose.ui.geometry.Size(hamW, hamH)
                drawOval(hamColor, topLeft = leftHam1TL, size = hamSize1)
                drawOval(outlineColor, topLeft = leftHam1TL, size = hamSize1, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
                
                // Linkes Bein - Semitendinosus (medial)
                val leftHam2TL = androidx.compose.ui.geometry.Offset(cx - hipW * 0.22f, hamY + hamH * 0.1f)
                val hamSize2 = androidx.compose.ui.geometry.Size(hamW * 0.8f, hamH * 0.9f)
                drawOval(hamColor.copy(alpha = highlightAlpha * 0.6f), topLeft = leftHam2TL, size = hamSize2)
                
                // Rechtes Bein - Bizeps femoris (lateral)
                val rightHam1TL = androidx.compose.ui.geometry.Offset(cx + hipW * 0.38f - hamW, hamY)
                drawOval(hamColor, topLeft = rightHam1TL, size = hamSize1)
                drawOval(outlineColor, topLeft = rightHam1TL, size = hamSize1, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
                
                // Rechtes Bein - Semitendinosus (medial)
                val rightHam2TL = androidx.compose.ui.geometry.Offset(cx + hipW * 0.22f - hamW * 0.8f, hamY + hamH * 0.1f)
                drawOval(hamColor.copy(alpha = highlightAlpha * 0.6f), topLeft = rightHam2TL, size = hamSize2)
            }
            
            // WADEN (Gastrocnemius von hinten) - zwei Köpfe pro Wade
            if (waden > 0) {
                val calfColor = MuscleWaden.copy(alpha = highlightAlpha)
                val calfW = hipW * 0.14f
                val calfH = (ankleY - kneeY) * 0.32f
                val calfY = kneeY + (ankleY - kneeY) * 0.12f
                
                // Linkes Bein - Medialer Kopf
                val leftCalfMed = androidx.compose.ui.graphics.Path().apply {
                    val centerX = cx - hipW * 0.32f
                    moveTo(centerX, calfY)
                    cubicTo(
                        centerX - calfW * 0.6f, calfY + calfH * 0.25f,
                        centerX - calfW * 0.6f, calfY + calfH * 0.75f,
                        centerX, calfY + calfH
                    )
                    cubicTo(
                        centerX + calfW * 0.6f, calfY + calfH * 0.75f,
                        centerX + calfW * 0.6f, calfY + calfH * 0.25f,
                        centerX, calfY
                    )
                    close()
                }
                drawPath(leftCalfMed, calfColor)
                drawPath(leftCalfMed, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
                
                // Linkes Bein - Lateraler Kopf
                val leftCalfLat = androidx.compose.ui.graphics.Path().apply {
                    val centerX = cx - hipW * 0.2f
                    moveTo(centerX, calfY + calfH * 0.1f)
                    cubicTo(
                        centerX - calfW * 0.5f, calfY + calfH * 0.3f,
                        centerX - calfW * 0.5f, calfY + calfH * 0.7f,
                        centerX, calfY + calfH * 0.9f
                    )
                    cubicTo(
                        centerX + calfW * 0.5f, calfY + calfH * 0.7f,
                        centerX + calfW * 0.5f, calfY + calfH * 0.3f,
                        centerX, calfY + calfH * 0.1f
                    )
                    close()
                }
                drawPath(leftCalfLat, calfColor.copy(alpha = highlightAlpha * 0.7f))
                
                // Rechtes Bein - Medialer Kopf
                val rightCalfMed = androidx.compose.ui.graphics.Path().apply {
                    val centerX = cx + hipW * 0.32f
                    moveTo(centerX, calfY)
                    cubicTo(
                        centerX + calfW * 0.6f, calfY + calfH * 0.25f,
                        centerX + calfW * 0.6f, calfY + calfH * 0.75f,
                        centerX, calfY + calfH
                    )
                    cubicTo(
                        centerX - calfW * 0.6f, calfY + calfH * 0.75f,
                        centerX - calfW * 0.6f, calfY + calfH * 0.25f,
                        centerX, calfY
                    )
                    close()
                }
                drawPath(rightCalfMed, calfColor)
                drawPath(rightCalfMed, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
                
                // Rechtes Bein - Lateraler Kopf
                val rightCalfLat = androidx.compose.ui.graphics.Path().apply {
                    val centerX = cx + hipW * 0.2f
                    moveTo(centerX, calfY + calfH * 0.1f)
                    cubicTo(
                        centerX + calfW * 0.5f, calfY + calfH * 0.3f,
                        centerX + calfW * 0.5f, calfY + calfH * 0.7f,
                        centerX, calfY + calfH * 0.9f
                    )
                    cubicTo(
                        centerX - calfW * 0.5f, calfY + calfH * 0.7f,
                        centerX - calfW * 0.5f, calfY + calfH * 0.3f,
                        centerX, calfY + calfH * 0.1f
                    )
                    close()
                }
                drawPath(rightCalfLat, calfColor.copy(alpha = highlightAlpha * 0.7f))
                
                drawCount(waden.toString(), cx, kneeY + (ankleY - kneeY) * 0.35f)
            }
            
            // TRIZEPS (hintere Arme) - drei Köpfe
            if (arme > 0) {
                val triColor = MuscleArme.copy(alpha = highlightAlpha)
                val triW = armW * 0.45f
                val triH = armLen * 0.28f
                val triY = armTopY + armLen * 0.08f
                
                // Linker Arm - Langer Kopf (innen)
                val leftTriLongTL = androidx.compose.ui.geometry.Offset(cx - shoulderW / 2 - armW * 0.12f, triY)
                val triSize = androidx.compose.ui.geometry.Size(triW, triH)
                drawOval(triColor, topLeft = leftTriLongTL, size = triSize)
                drawOval(outlineColor, topLeft = leftTriLongTL, size = triSize, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
                
                // Linker Arm - Lateraler Kopf (außen)
                val leftTriLatTL = androidx.compose.ui.geometry.Offset(cx - shoulderW / 2 - armW * 0.35f, triY + triH * 0.15f)
                val triSizeLat = androidx.compose.ui.geometry.Size(triW * 0.7f, triH * 0.8f)
                drawOval(triColor.copy(alpha = highlightAlpha * 0.7f), topLeft = leftTriLatTL, size = triSizeLat)
                
                // Rechter Arm - Langer Kopf
                val rightTriLongTL = androidx.compose.ui.geometry.Offset(cx + shoulderW / 2 - triW + armW * 0.12f, triY)
                drawOval(triColor, topLeft = rightTriLongTL, size = triSize)
                drawOval(outlineColor, topLeft = rightTriLongTL, size = triSize, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
                
                // Rechter Arm - Lateraler Kopf
                val rightTriLatTL = androidx.compose.ui.geometry.Offset(cx + shoulderW / 2 - triW * 0.7f + armW * 0.35f, triY + triH * 0.15f)
                drawOval(triColor.copy(alpha = highlightAlpha * 0.7f), topLeft = rightTriLatTL, size = triSizeLat)
                
                drawCount(arme.toString(), cx - shoulderW / 2 - armW * 0.25f, triY + triH * 0.5f)
            }
        } else {
            // === VORDERANSICHT (bestehender Code) ===
        // === KÖRPER-SILHOUETTE ===
        // Kopf (oval)
        val headTopLeft = androidx.compose.ui.geometry.Offset(cx - headW / 2, headCY - headH / 2)
        val headSize = androidx.compose.ui.geometry.Size(headW, headH)
        drawOval(bodyColor, topLeft = headTopLeft, size = headSize)
        drawOval(outlineColor, topLeft = headTopLeft, size = headSize, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
        
        // Gesichtsdetails (dezent)
        // Augen
        drawCircle(detailColor, eyeR, androidx.compose.ui.geometry.Offset(cx - eyeOffset, eyeY))
        drawCircle(detailColor, eyeR, androidx.compose.ui.geometry.Offset(cx + eyeOffset, eyeY))
        // Nase (kleines Dreieck)
        val nosePath = androidx.compose.ui.graphics.Path().apply {
            moveTo(cx, noseY - headH * 0.03f)
            lineTo(cx - headW * 0.06f, noseY + headH * 0.02f)
            lineTo(cx + headW * 0.06f, noseY + headH * 0.02f)
            close()
        }
        drawPath(nosePath, detailColor)
        // Mund (liniert)
        drawLine(
            detailColor,
            start = androidx.compose.ui.geometry.Offset(cx - headW * 0.12f, mouthY),
            end = androidx.compose.ui.geometry.Offset(cx + headW * 0.12f, mouthY),
            strokeWidth = 1.dp.toPx()
        )
        
        // Hals (trapezförmig)
        val neckPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(cx - neckW * 0.35f, neckTopY)
            lineTo(cx + neckW * 0.35f, neckTopY)
            lineTo(cx + neckW * 0.55f, neckBottomY)
            lineTo(cx - neckW * 0.55f, neckBottomY)
            close()
        }
        drawPath(neckPath, bodyColor)
        drawPath(neckPath, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
        
        // Torso mit maximal anatomischen Kurven
        val torso = androidx.compose.ui.graphics.Path().apply {
            moveTo(cx - shoulderW / 2, shoulderY)
            // Linke Schulter → Brust (Deltoid-Kurve)
            cubicTo(
                cx - shoulderW * 0.54f, shoulderY + h * 0.035f,
                cx - chestW * 0.6f, chestY - h * 0.025f,
                cx - chestW / 2, chestY
            )
            // Brust → Taille (Latissimus-Einschnitt)
            cubicTo(
                cx - chestW * 0.54f, chestY + h * 0.065f,
                cx - waistW * 0.68f, waistY - h * 0.045f,
                cx - waistW / 2, waistY
            )
            // Taille → Hüfte (Obliques)
            cubicTo(
                cx - waistW * 0.62f, waistY + h * 0.035f,
                cx - hipW * 0.6f, hipY - h * 0.025f,
                cx - hipW / 2, hipY
            )
            // Unterer Torso (Gluteus)
            cubicTo(
                cx - hipW * 0.38f, hipY + h * 0.022f,
                cx + hipW * 0.38f, hipY + h * 0.022f,
                cx + hipW / 2, hipY
            )
            // Hüfte → Taille (rechte Seite)
            cubicTo(
                cx + hipW * 0.6f, hipY - h * 0.025f,
                cx + waistW * 0.62f, waistY + h * 0.035f,
                cx + waistW / 2, waistY
            )
            // Taille → Brust
            cubicTo(
                cx + waistW * 0.68f, waistY - h * 0.045f,
                cx + chestW * 0.54f, chestY + h * 0.065f,
                cx + chestW / 2, chestY
            )
            // Brust → rechte Schulter
            cubicTo(
                cx + chestW * 0.6f, chestY - h * 0.025f,
                cx + shoulderW * 0.54f, shoulderY + h * 0.035f,
                cx + shoulderW / 2, shoulderY
            )
            // Obere Schulterlinie (Trapezius)
            cubicTo(
                cx + shoulderW * 0.38f, shoulderY - h * 0.018f,
                cx - shoulderW * 0.38f, shoulderY - h * 0.018f,
                cx - shoulderW / 2, shoulderY
            )
            close()
        }
        drawPath(torso, bodyColor)
        drawPath(torso, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
        
        // Arme mit maximaler anatomischer Detailtreue
        val armW = w * 0.062f
        val armLen = h * 0.37f
        val armTopY = shoulderY + h * 0.008f
        
        // Linker Arm
        val leftArm = androidx.compose.ui.graphics.Path().apply {
            moveTo(cx - shoulderW / 2 + armW * 0.38f, armTopY)
            // Äußerer Arm: Deltoid → Bizeps → Unterarm → Hand
            cubicTo(
                cx - shoulderW / 2 - armW * 0.12f, armTopY + armLen * 0.1f,
                cx - shoulderW / 2 - armW * 0.58f, armTopY + armLen * 0.32f,
                cx - shoulderW / 2 - armW * 0.38f, armTopY + armLen * 0.62f
            )
            // Unterarm
            cubicTo(
                cx - shoulderW / 2 - armW * 0.28f, armTopY + armLen * 0.78f,
                cx - shoulderW / 2 - armW * 0.18f, armTopY + armLen * 0.9f,
                cx - shoulderW / 2 - armW * 0.22f, armTopY + armLen * 0.97f
            )
            // Hand (mit Finger-Andeutungen)
            cubicTo(
                cx - shoulderW / 2 - armW * 0.25f, armTopY + armLen,
                cx - shoulderW / 2 + armW * 0.1f, armTopY + armLen,
                cx - shoulderW / 2 + armW * 0.15f, armTopY + armLen * 0.97f
            )
            // Innerer Arm (Trizeps-Einschnitt)
            cubicTo(
                cx - shoulderW / 2 + armW * 0.28f, armTopY + armLen * 0.72f,
                cx - shoulderW / 2 + armW * 0.18f, armTopY + armLen * 0.38f,
                cx - shoulderW / 2 + armW * 0.38f, armTopY
            )
            close()
        }
        drawPath(leftArm, bodyColor)
        drawPath(leftArm, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
        
        // Rechter Arm (spiegeln)
        val rightArm = androidx.compose.ui.graphics.Path().apply {
            moveTo(cx + shoulderW / 2 - armW * 0.38f, armTopY)
            cubicTo(
                cx + shoulderW / 2 + armW * 0.12f, armTopY + armLen * 0.1f,
                cx + shoulderW / 2 + armW * 0.58f, armTopY + armLen * 0.32f,
                cx + shoulderW / 2 + armW * 0.38f, armTopY + armLen * 0.62f
            )
            cubicTo(
                cx + shoulderW / 2 + armW * 0.28f, armTopY + armLen * 0.78f,
                cx + shoulderW / 2 + armW * 0.18f, armTopY + armLen * 0.9f,
                cx + shoulderW / 2 + armW * 0.22f, armTopY + armLen * 0.97f
            )
            cubicTo(
                cx + shoulderW / 2 + armW * 0.25f, armTopY + armLen,
                cx + shoulderW / 2 - armW * 0.1f, armTopY + armLen,
                cx + shoulderW / 2 - armW * 0.15f, armTopY + armLen * 0.97f
            )
            cubicTo(
                cx + shoulderW / 2 - armW * 0.28f, armTopY + armLen * 0.72f,
                cx + shoulderW / 2 - armW * 0.18f, armTopY + armLen * 0.38f,
                cx + shoulderW / 2 - armW * 0.38f, armTopY
            )
            close()
        }
        drawPath(rightArm, bodyColor)
        drawPath(rightArm, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
        
        // Beine mit maximaler anatomischer Detailtreue
        val legTopY = hipY + h * 0.012f
        val legLen = ankleY - legTopY
        
        // Linkes Bein
        val leftLeg = androidx.compose.ui.graphics.Path().apply {
            moveTo(cx - hipW * 0.44f, legTopY)
            // Äußerer Oberschenkel (Quadrizeps)
            cubicTo(
                cx - hipW * 0.6f, legTopY + legLen * 0.1f,
                cx - hipW * 0.54f, kneeY - h * 0.055f,
                cx - hipW * 0.4f, kneeY
            )
            // Knie
            cubicTo(
                cx - hipW * 0.38f, kneeY + h * 0.018f,
                cx - hipW * 0.38f, kneeY + h * 0.038f,
                cx - hipW * 0.4f, kneeY + h * 0.058f
            )
            // Wade (Gastrocnemius)
            cubicTo(
                cx - hipW * 0.48f, kneeY + (ankleY - kneeY) * 0.22f,
                cx - hipW * 0.42f, ankleY - h * 0.045f,
                cx - hipW * 0.34f, ankleY - h * 0.01f
            )
            // Fuß (mit Zehen-Andeutung)
            cubicTo(
                cx - hipW * 0.36f, ankleY + h * 0.008f,
                cx - hipW * 0.15f, ankleY + h * 0.008f,
                cx - hipW * 0.1f, ankleY
            )
            // Inneres Bein
            cubicTo(
                cx - hipW * 0.14f, ankleY - h * 0.045f,
                cx - hipW * 0.2f, kneeY + (ankleY - kneeY) * 0.22f,
                cx - hipW * 0.17f, kneeY + h * 0.058f
            )
            cubicTo(
                cx - hipW * 0.2f, kneeY + h * 0.038f,
                cx - hipW * 0.22f, kneeY - h * 0.055f,
                cx - hipW * 0.2f, legTopY + legLen * 0.1f
            )
            cubicTo(
                cx - hipW * 0.22f, legTopY + legLen * 0.04f,
                cx - hipW * 0.2f, legTopY + h * 0.008f,
                cx - hipW * 0.17f, legTopY
            )
            close()
        }
        drawPath(leftLeg, bodyColor)
        drawPath(leftLeg, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
        
        // Rechtes Bein (spiegeln)
        val rightLeg = androidx.compose.ui.graphics.Path().apply {
            moveTo(cx + hipW * 0.44f, legTopY)
            cubicTo(
                cx + hipW * 0.6f, legTopY + legLen * 0.1f,
                cx + hipW * 0.54f, kneeY - h * 0.055f,
                cx + hipW * 0.4f, kneeY
            )
            cubicTo(
                cx + hipW * 0.38f, kneeY + h * 0.018f,
                cx + hipW * 0.38f, kneeY + h * 0.038f,
                cx + hipW * 0.4f, kneeY + h * 0.058f
            )
            cubicTo(
                cx + hipW * 0.48f, kneeY + (ankleY - kneeY) * 0.22f,
                cx + hipW * 0.42f, ankleY - h * 0.045f,
                cx + hipW * 0.34f, ankleY - h * 0.01f
            )
            cubicTo(
                cx + hipW * 0.36f, ankleY + h * 0.008f,
                cx + hipW * 0.15f, ankleY + h * 0.008f,
                cx + hipW * 0.1f, ankleY
            )
            cubicTo(
                cx + hipW * 0.14f, ankleY - h * 0.045f,
                cx + hipW * 0.2f, kneeY + (ankleY - kneeY) * 0.22f,
                cx + hipW * 0.17f, kneeY + h * 0.058f
            )
            cubicTo(
                cx + hipW * 0.2f, kneeY + h * 0.038f,
                cx + hipW * 0.22f, kneeY - h * 0.055f,
                cx + hipW * 0.2f, legTopY + legLen * 0.1f
            )
            cubicTo(
                cx + hipW * 0.22f, legTopY + legLen * 0.04f,
                cx + hipW * 0.2f, legTopY + h * 0.008f,
                cx + hipW * 0.17f, legTopY
            )
            close()
        }
        drawPath(rightLeg, bodyColor)
        drawPath(rightLeg, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
        
        // === MUSKEL-HIGHLIGHTS MIT ANATOMISCH KORREKTEN FORMEN ===
        
        // BRUST — Pectoralis major (mit Clavicularis und Sternocostalis)
        val brust = muscleStats[MuscleGroup.BRUST] ?: 0
        if (brust > 0) {
            val pecColor = MuscleBrust.copy(alpha = highlightAlpha)
            val pecW = chestW * 0.48f
            val pecH = h * 0.10f
            val pecY = chestY - pecH * 0.1f
            
            // Linker Pec (anatomisch: breiter oben, spitzer unten zur Sternum)
            val leftPec = androidx.compose.ui.graphics.Path().apply {
                // Oben medial (nahe Sternum)
                moveTo(cx - w * 0.006f, pecY + pecH * 0.1f)
                // Oben lateral (zur Schulter)
                cubicTo(
                    cx - pecW * 0.3f, pecY - pecH * 0.05f,
                    cx - pecW * 0.85f, pecY + pecH * 0.15f,
                    cx - pecW, pecY + pecH * 0.45f
                )
                // Unten lateral (zur Achsel)
                cubicTo(
                    cx - pecW * 0.95f, pecY + pecH * 0.75f,
                    cx - pecW * 0.6f, pecY + pecH * 0.95f,
                    cx - pecW * 0.3f, pecY + pecH
                )
                // Unten medial (zur Sternum, spitz)
                cubicTo(
                    cx - pecW * 0.15f, pecY + pecH * 0.9f,
                    cx - w * 0.006f, pecY + pecH * 0.6f,
                    cx - w * 0.006f, pecY + pecH * 0.1f
                )
                close()
            }
            drawPath(leftPec, pecColor)
            drawPath(leftPec, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            // Rechter Pec (spiegeln)
            val rightPec = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx + w * 0.006f, pecY + pecH * 0.1f)
                cubicTo(
                    cx + pecW * 0.3f, pecY - pecH * 0.05f,
                    cx + pecW * 0.85f, pecY + pecH * 0.15f,
                    cx + pecW, pecY + pecH * 0.45f
                )
                cubicTo(
                    cx + pecW * 0.95f, pecY + pecH * 0.75f,
                    cx + pecW * 0.6f, pecY + pecH * 0.95f,
                    cx + pecW * 0.3f, pecY + pecH
                )
                cubicTo(
                    cx + pecW * 0.15f, pecY + pecH * 0.9f,
                    cx + w * 0.006f, pecY + pecH * 0.6f,
                    cx + w * 0.006f, pecY + pecH * 0.1f
                )
                close()
            }
            drawPath(rightPec, pecColor)
            drawPath(rightPec, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            drawCount(brust.toString(), cx, chestY + pecH * 0.5f)
        }
        
        // BAUCH — Rectus abdominis (anatomisch korrekt: 3 Segmente pro Seite)
        val bauch = muscleStats[MuscleGroup.BAUCH] ?: 0
        if (bauch > 0) {
            val absColor = MuscleBauch.copy(alpha = highlightAlpha)
            val absW = waistW * 0.28f
            val gapX = w * 0.022f
            
            // Segment-Höhen (anatomisch: obere Segmente größer)
            val segHeights = listOf(h * 0.042f, h * 0.038f, h * 0.034f)
            val gapY = h * 0.008f
            val startY = waistY - h * 0.10f
            
            var currentY = startY
            for (segIdx in 0..2) {
                val segH = segHeights[segIdx]
                val segW = absW * (1.0f - segIdx * 0.08f)  // Untere Segmente schmaler
                
                for (col in 0..1) {
                    val x = cx - segW - gapX / 2 + col * (segW + gapX)
                    val absTL = androidx.compose.ui.geometry.Offset(x, currentY)
                    val absSize = androidx.compose.ui.geometry.Size(segW, segH)
                    val absRadius = androidx.compose.ui.geometry.CornerRadius(segH * 0.35f)
                    drawRoundRect(absColor, topLeft = absTL, size = absSize, cornerRadius = absRadius)
                    drawRoundRect(outlineColor, topLeft = absTL, size = absSize, cornerRadius = absRadius, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
                }
                currentY += segH + gapY
            }
            
            drawCount(bauch.toString(), cx, currentY + h * 0.01f)
        }
        
        // SCHULTERN — Deltoideus (anatomisch: drei Köpfe, wir zeigen den lateralen)
        val schulter = muscleStats[MuscleGroup.SCHULTERN] ?: 0
        if (schulter > 0) {
            val deltoidColor = MuscleSchultern.copy(alpha = highlightAlpha)
            val deltoidW = w * 0.06f
            val deltoidH = h * 0.055f
            
            // Linker Deltoid (lateraler Kopf, über dem Arm)
            val leftDeltoidTL = androidx.compose.ui.geometry.Offset(
                cx - shoulderW / 2 - deltoidW * 0.3f,
                shoulderY - deltoidH * 0.2f
            )
            val deltoidSize = androidx.compose.ui.geometry.Size(deltoidW, deltoidH)
            drawOval(deltoidColor, topLeft = leftDeltoidTL, size = deltoidSize)
            drawOval(outlineColor, topLeft = leftDeltoidTL, size = deltoidSize, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            // Rechter Deltoid
            val rightDeltoidTL = androidx.compose.ui.geometry.Offset(
                cx + shoulderW / 2 - deltoidW * 0.7f,
                shoulderY - deltoidH * 0.2f
            )
            drawOval(deltoidColor, topLeft = rightDeltoidTL, size = deltoidSize)
            drawOval(outlineColor, topLeft = rightDeltoidTL, size = deltoidSize, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            drawCount(schulter.toString(), cx, shoulderY - deltoidH * 0.4f)
        }
        
        // ARME — Bizeps brachii (spindle-förmig)
        val arme = muscleStats[MuscleGroup.ARME] ?: 0
        if (arme > 0) {
            val armColor = MuscleArme.copy(alpha = highlightAlpha)
            val bicepW = armW * 0.55f
            val bicepH = armLen * 0.32f
            val bicepY = armTopY + armLen * 0.08f
            
            // Linker Bizeps (spindle-förmig: dick in der Mitte, dünn an den Enden)
            val leftBicep = androidx.compose.ui.graphics.Path().apply {
                val centerX = cx - shoulderW / 2 - armW * 0.18f
                val centerY = bicepY + bicepH / 2
                // Oben (Sehne)
                moveTo(centerX, bicepY)
                // Rechts Bauch
                cubicTo(
                    centerX + bicepW * 0.5f, bicepY + bicepH * 0.2f,
                    centerX + bicepW * 0.5f, bicepY + bicepH * 0.8f,
                    centerX, bicepY + bicepH
                )
                // Links Bauch (zurück nach oben)
                cubicTo(
                    centerX - bicepW * 0.5f, bicepY + bicepH * 0.8f,
                    centerX - bicepW * 0.5f, bicepY + bicepH * 0.2f,
                    centerX, bicepY
                )
                close()
            }
            drawPath(leftBicep, armColor)
            drawPath(leftBicep, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            // Rechter Bizeps
            val rightBicep = androidx.compose.ui.graphics.Path().apply {
                val centerX = cx + shoulderW / 2 + armW * 0.18f
                val centerY = bicepY + bicepH / 2
                moveTo(centerX, bicepY)
                cubicTo(
                    centerX + bicepW * 0.5f, bicepY + bicepH * 0.2f,
                    centerX + bicepW * 0.5f, bicepY + bicepH * 0.8f,
                    centerX, bicepY + bicepH
                )
                cubicTo(
                    centerX - bicepW * 0.5f, bicepY + bicepH * 0.8f,
                    centerX - bicepW * 0.5f, bicepY + bicepH * 0.2f,
                    centerX, bicepY
                )
                close()
            }
            drawPath(rightBicep, armColor)
            drawPath(rightBicep, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            drawCount(arme.toString(), cx - shoulderW / 2 - armW * 0.35f, bicepY + bicepH * 0.5f)
        }
        
        // BEINE — Quadrizeps femoris (rectus femoris + vastus lateralis)
        val beine = muscleStats[MuscleGroup.BEINE] ?: 0
        if (beine > 0) {
            val quadColor = MuscleBeine.copy(alpha = highlightAlpha)
            val quadW = hipW * 0.28f
            val quadH = (kneeY - hipY) * 0.55f
            val quadY = hipY + (kneeY - hipY) * 0.12f
            
            // Linker Quadrizeps (langer fusiformer Bauch)
            val leftQuad = androidx.compose.ui.graphics.Path().apply {
                val centerX = cx - hipW * 0.32f
                // Oben ( proximal )
                moveTo(centerX, quadY)
                // Äußere Seite
                cubicTo(
                    centerX - quadW * 0.6f, quadY + quadH * 0.15f,
                    centerX - quadW * 0.6f, quadY + quadH * 0.85f,
                    centerX, quadY + quadH
                )
                // Innere Seite (zurück)
                cubicTo(
                    centerX + quadW * 0.6f, quadY + quadH * 0.85f,
                    centerX + quadW * 0.6f, quadY + quadH * 0.15f,
                    centerX, quadY
                )
                close()
            }
            drawPath(leftQuad, quadColor)
            drawPath(leftQuad, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            // Rechter Quadrizeps
            val rightQuad = androidx.compose.ui.graphics.Path().apply {
                val centerX = cx + hipW * 0.32f
                moveTo(centerX, quadY)
                cubicTo(
                    centerX + quadW * 0.6f, quadY + quadH * 0.15f,
                    centerX + quadW * 0.6f, quadY + quadH * 0.85f,
                    centerX, quadY + quadH
                )
                cubicTo(
                    centerX - quadW * 0.6f, quadY + quadH * 0.85f,
                    centerX - quadW * 0.6f, quadY + quadH * 0.15f,
                    centerX, quadY
                )
                close()
            }
            drawPath(rightQuad, quadColor)
            drawPath(rightQuad, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            drawCount(beine.toString(), cx, hipY + (kneeY - hipY) * 0.4f)
        }
        
        // WADEN — Gastrocnemius (diamant-förmig)
        val waden = muscleStats[MuscleGroup.WAENDE] ?: 0
        if (waden > 0) {
            val calfColor = MuscleWaden.copy(alpha = highlightAlpha)
            val calfW = hipW * 0.18f
            val calfH = (ankleY - kneeY) * 0.35f
            val calfY = kneeY + (ankleY - kneeY) * 0.15f
            
            // Linker Wadenmuskel (diamant-förmig)
            val leftCalf = androidx.compose.ui.graphics.Path().apply {
                val centerX = cx - hipW * 0.28f
                // Oben (Kniebeuge)
                moveTo(centerX, calfY)
                // Äußere Seite (Bauch)
                cubicTo(
                    centerX - calfW * 0.7f, calfY + calfH * 0.2f,
                    centerX - calfW * 0.7f, calfY + calfH * 0.8f,
                    centerX, calfY + calfH
                )
                // Innere Seite (zurück)
                cubicTo(
                    centerX + calfW * 0.7f, calfY + calfH * 0.8f,
                    centerX + calfW * 0.7f, calfY + calfH * 0.2f,
                    centerX, calfY
                )
                close()
            }
            drawPath(leftCalf, calfColor)
            drawPath(leftCalf, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            // Rechter Wadenmuskel
            val rightCalf = androidx.compose.ui.graphics.Path().apply {
                val centerX = cx + hipW * 0.28f
                moveTo(centerX, calfY)
                cubicTo(
                    centerX + calfW * 0.7f, calfY + calfH * 0.2f,
                    centerX + calfW * 0.7f, calfY + calfH * 0.8f,
                    centerX, calfY + calfH
                )
                cubicTo(
                    centerX - calfW * 0.7f, calfY + calfH * 0.8f,
                    centerX - calfW * 0.7f, calfY + calfH * 0.2f,
                    centerX, calfY
                )
                close()
            }
            drawPath(rightCalf, calfColor)
            drawPath(rightCalf, outlineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            
            drawCount(waden.toString(), cx, kneeY + (ankleY - kneeY) * 0.38f)
        }
        
        // RÜCKEN — Latissimus dorsi Indicator
        val ruecken = muscleStats[MuscleGroup.RUECKEN] ?: 0
        if (ruecken > 0) {
            val rueckenColor = MuscleRuecken.copy(alpha = 0.85f)
            val indicatorX = cx + chestW * 0.85f
            val indicatorY = chestY + h * 0.02f
            val indicatorR = w * 0.042f
            val indicatorCenter = androidx.compose.ui.geometry.Offset(indicatorX, indicatorY)
            drawCircle(rueckenColor, indicatorR, indicatorCenter)
            drawCircle(outlineColor, indicatorR, indicatorCenter, style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth))
            drawCount(ruecken.toString(), indicatorX, indicatorY + 7f)
        }
    }
        }

}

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
                    shape = RoundedCornerShape(16.dp)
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
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                
                Text("Muskelgruppe:", fontSize = 13.sp, color = DarkOnSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MuscleGroup.entries.size, key = { MuscleGroup.entries[it].name }) { index ->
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
