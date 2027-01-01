package com.trainingsapp.ui

import androidx.compose.animation.core.*
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.ui.focus.onFocusChanged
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
    var selectedMuscleGroup by remember { mutableStateOf<MuscleGroup?>(null) }
    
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
                    selectedMuscleGroup = selectedMuscleGroup,
                    onMuscleGroupClick = { selectedMuscleGroup = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (viewModel.exercisesInSession.isEmpty()) {
                item {
                    EmptyStateCard()
                }
            } else {
                val filteredExerciseIds = viewModel.exerciseIdList.filter { exerciseId ->
                    val exercise = viewModel.getExercise(exerciseId)
                    selectedMuscleGroup == null || exercise?.muscleGroup == selectedMuscleGroup
                }
                items(filteredExerciseIds, key = { it }) { exerciseId ->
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
            
            // Übung hinzufügen Button (scrollable, unter den Sätzen)
            item {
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
            }
            
            // Training beenden Button (scrollable, unter Übung hinzufügen)
            item {
                GradientButton(
                    onClick = { viewModel.finishWorkout() },
                    modifier = Modifier.fillMaxWidth(),
                    text = "Training beenden",
                    icon = Icons.Default.CheckCircle,
                    gradient = OrangeGradient
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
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
            // Streak Badge + Level
            if (viewModel != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Level Badge
                    Surface(
                        color = VioletPrimary.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = VioletPrimary.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("⭐", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Lvl ${viewModel.getCurrentLevel()}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = VioletLight
                            )
                        }
                    }
                    // Streak Badge
                    val streak = viewModel.getCurrentStreak()
                    if (streak > 0) {
                        Surface(
                            color = OrangePrimary.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                width = 1.dp,
                                color = OrangePrimary.copy(alpha = 0.5f)
                            )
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
                                    color = OrangeLight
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
                StatItem(
                    icon = Icons.Default.FitnessCenter,
                    value = "${"%.0f".format(viewModel.currentSession.totalTrainingLoad)}",
                    label = "Load",
                    color = Color(0xFFEF4444)
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFF3A3A5A))
            Spacer(modifier = Modifier.height(12.dp))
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
                                "${if (lastWeight % 1f == 0f) "%.0f".format(lastWeight) else "%.1f".format(lastWeight)} kg",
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
                
                // Auto-Timer Switch (kompakt, nur Switch ohne Icon)
                Switch(
                    checked = autoTimerEnabled,
                    onCheckedChange = { autoTimerEnabled = it },
                    modifier = Modifier.size(width = 32.dp, height = 18.dp),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = VioletPrimary,
                        checkedTrackColor = VioletPrimary.copy(alpha = 0.3f),
                        uncheckedThumbColor = DarkOnSurfaceVariant,
                        uncheckedTrackColor = Color(0xFF3A3A5A)
                    )
                )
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
                    autoTimerEnabled = autoTimerEnabled,
                    onUpdate = { weight, reps, rpe ->
                        onUpdateSet(set.id, weight, reps, rpe)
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
    autoTimerEnabled: Boolean = false,
    onUpdate: (Float, Int, Int) -> Unit,
    onRemove: () -> Unit,
    onRestTimer: () -> Unit,
    onUpdateSetType: (SetType) -> Unit = {},
    onUpdateNote: (String) -> Unit = {}
) {
    var weight by remember(set.id) { mutableStateOf(if (set.weight > 0) {
        if (set.weight % 1f == 0f) set.weight.toInt().toString() else "%.1f".format(set.weight)
    } else "") }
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
                        Text("${if (lastWeight % 1f == 0f) "%.0f".format(lastWeight) else "%.1f".format(lastWeight)}", fontSize = 10.sp, color = DarkOnSurfaceVariant.copy(alpha = 0.5f))
                    } else {
                        Text("kg", fontSize = 10.sp)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focusState ->
                        if (!focusState.isFocused && autoTimerEnabled) {
                            val w = weight.toFloatOrNull()
                            val r = reps.toIntOrNull()
                            if (w != null && w > 0 && r != null && r > 0) {
                                onRestTimer()
                            }
                        }
                    },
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
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focusState ->
                        if (!focusState.isFocused && autoTimerEnabled) {
                            val w = weight.toFloatOrNull()
                            val r = reps.toIntOrNull()
                            if (w != null && w > 0 && r != null && r > 0) {
                                onRestTimer()
                            }
                        }
                    },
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
                        Icons.Default.Edit,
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
        AnimatedVisibility(
            visible = showNoteField,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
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
        // Workout Time Heatmap (Calendar)
        item {
            WorkoutTimeHeatmap(viewModel = viewModel)
        }
        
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
                        val volumeTrendData = remember(viewModel.workoutHistory) {
                            viewModel.getVolumeTrendData(limit = 20)
                        }
                        ProgressChart(
                            data = volumeTrendData,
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
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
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
            
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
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
    selectedMuscleGroup: MuscleGroup? = null,
    onMuscleGroupClick: (MuscleGroup?) -> Unit = {},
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
                    Surface(
                        color = VioletPrimary.copy(alpha = 0.15f),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { showBackView = !showBackView }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.SwapHoriz,
                                contentDescription = if (showBackView) "Zur Vorderansicht" else "Zur Rückansicht",
                                tint = VioletLight,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            
            // Körper-Abbildung
            BodyCanvas(
                muscleStats = muscleStats,
                isBackView = showBackView,
                selectedMuscleGroup = selectedMuscleGroup,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Legende (interaktiv)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(MuscleGroup.entries.size, key = { MuscleGroup.entries[it].name }) { index ->
                    val muscle = MuscleGroup.entries[index]
                    val count = muscleStats[muscle] ?: 0
                    val isSelected = selectedMuscleGroup == muscle
                    Surface(
                        color = when {
                            isSelected -> muscle.color.copy(alpha = 0.4f)
                            count > 0 -> muscle.color.copy(alpha = 0.2f)
                            else -> Color.Gray.copy(alpha = 0.1f)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable {
                            onMuscleGroupClick(if (isSelected) null else muscle)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        if (count > 0 || isSelected) muscle.color else Color.Gray.copy(alpha = 0.3f),
                                        CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                muscle.displayName,
                                fontSize = 10.sp,
                                color = if (count > 0 || isSelected) DarkOnSurface else DarkOnSurfaceVariant,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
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
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Heatmap Legend (Farbskala Low → High)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Low", fontSize = 9.sp, color = DarkOnSurfaceVariant)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .padding(horizontal = 8.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF3B82F6),
                                    Color(0xFF10B981),
                                    Color(0xFFF59E0B),
                                    Color(0xFFF97316),
                                    Color(0xFFEF4444)
                                )
                            ),
                            RoundedCornerShape(4.dp)
                        )
                )
                Text("High", fontSize = 9.sp, color = DarkOnSurfaceVariant)
            }
        }
    }
}

// === SVG PATH PARSER ===
// Parst SVG Path Data Strings (M, L, C, Q, Z Befehle) und rendert sie auf dem Canvas

data class SvgPath(val commands: List<SvgCommand>)

sealed class SvgCommand {
    data class MoveTo(val x: Float, val y: Float) : SvgCommand()
    data class LineTo(val x: Float, val y: Float) : SvgCommand()
    data class CubicTo(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val x: Float, val y: Float) : SvgCommand()
    data class QuadraticTo(val x1: Float, val y1: Float, val x: Float, val y: Float) : SvgCommand()
    object Close : SvgCommand()
}

fun parseSvgPath(d: String, scaleX: Float = 1f, scaleY: Float = 1f, offsetX: Float = 0f, offsetY: Float = 0f): SvgPath {
    val commands = mutableListOf<SvgCommand>()
    val tokens = d.trim().split(Regex("\\s+"))
    var i = 0
    
    fun parseFloat(s: String): Float = s.toFloatOrNull() ?: 0f
    
    while (i < tokens.size) {
        when (tokens[i]) {
            "M", "m" -> {
                if (i + 2 < tokens.size) {
                    val x = parseFloat(tokens[i + 1]) * scaleX + offsetX
                    val y = parseFloat(tokens[i + 2]) * scaleY + offsetY
                    commands.add(SvgCommand.MoveTo(x, y))
                    i += 3
                } else i++
            }
            "L", "l" -> {
                if (i + 2 < tokens.size) {
                    val x = parseFloat(tokens[i + 1]) * scaleX + offsetX
                    val y = parseFloat(tokens[i + 2]) * scaleY + offsetY
                    commands.add(SvgCommand.LineTo(x, y))
                    i += 3
                } else i++
            }
            "C", "c" -> {
                if (i + 6 < tokens.size) {
                    val x1 = parseFloat(tokens[i + 1]) * scaleX + offsetX
                    val y1 = parseFloat(tokens[i + 2]) * scaleY + offsetY
                    val x2 = parseFloat(tokens[i + 3]) * scaleX + offsetX
                    val y2 = parseFloat(tokens[i + 4]) * scaleY + offsetY
                    val x = parseFloat(tokens[i + 5]) * scaleX + offsetX
                    val y = parseFloat(tokens[i + 6]) * scaleY + offsetY
                    commands.add(SvgCommand.CubicTo(x1, y1, x2, y2, x, y))
                    i += 7
                } else i++
            }
            "Q", "q" -> {
                if (i + 4 < tokens.size) {
                    val x1 = parseFloat(tokens[i + 1]) * scaleX + offsetX
                    val y1 = parseFloat(tokens[i + 2]) * scaleY + offsetY
                    val x = parseFloat(tokens[i + 3]) * scaleX + offsetX
                    val y = parseFloat(tokens[i + 4]) * scaleY + offsetY
                    commands.add(SvgCommand.QuadraticTo(x1, y1, x, y))
                    i += 5
                } else i++
            }
            "Z", "z" -> {
                commands.add(SvgCommand.Close)
                i++
            }
            else -> i++
        }
    }
    return SvgPath(commands)
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSvgPath(
    path: SvgPath,
    color: Color,
    style: androidx.compose.ui.graphics.drawscope.Stroke? = null
) {
    val composePath = androidx.compose.ui.graphics.Path()
    for (cmd in path.commands) {
        when (cmd) {
            is SvgCommand.MoveTo -> composePath.moveTo(cmd.x, cmd.y)
            is SvgCommand.LineTo -> composePath.lineTo(cmd.x, cmd.y)
            is SvgCommand.CubicTo -> composePath.cubicTo(cmd.x1, cmd.y1, cmd.x2, cmd.y2, cmd.x, cmd.y)
            is SvgCommand.QuadraticTo -> composePath.quadraticTo(cmd.x1, cmd.y1, cmd.x, cmd.y)
            SvgCommand.Close -> composePath.close()
        }
    }
    if (style != null) {
        drawPath(composePath, color, style = style)
    } else {
        drawPath(composePath, color)
    }
}

// === MUSKEL SVG DATA ===
// viewBox: 0 0 100 200 (normalisiert)
// Jeder Muskel als SVG Path String

object MuscleSvgData {
    // BRUST - Pectoralis major (links + rechts)
    val brustLinks = "M 48 60 C 40 55 30 55 25 62 C 20 70 22 80 30 85 C 38 90 45 88 48 82 Z"
    val brustRechts = "M 52 60 C 60 55 70 55 75 62 C 80 70 78 80 70 85 C 62 90 55 88 52 82 Z"
    
    // BAUCH - Rectus abdominis (8 Segmente)
    val bauchSeg1Links = "M 45 90 L 48 90 L 48 96 L 45 96 Z"
    val bauchSeg1Rechts = "M 52 90 L 55 90 L 55 96 L 52 96 Z"
    val bauchSeg2Links = "M 45 97 L 48 97 L 48 103 L 45 103 Z"
    val bauchSeg2Rechts = "M 52 97 L 55 97 L 55 103 L 52 103 Z"
    val bauchSeg3Links = "M 45 104 L 48 104 L 48 110 L 45 110 Z"
    val bauchSeg3Rechts = "M 52 104 L 55 104 L 55 110 L 52 110 Z"
    val bauchSeg4Links = "M 45 111 L 48 111 L 48 117 L 45 117 Z"
    val bauchSeg4Rechts = "M 52 111 L 55 111 L 55 117 L 52 117 Z"
    
    // SCHULTERN - Deltoideus (links + rechts)
    val schulterLinks = "M 20 55 C 15 50 10 55 12 62 C 14 68 20 70 25 65 Z"
    val schulterRechts = "M 80 55 C 85 50 90 55 88 62 C 86 68 80 70 75 65 Z"
    
    // ARME - Bizeps (links + rechts)
    val armLinks = "M 15 70 C 10 80 10 95 15 105 C 20 95 20 80 15 70 Z"
    val armRechts = "M 85 70 C 90 80 90 95 85 105 C 80 95 80 80 85 70 Z"
    
    // BEINE - Quadrizeps (links + rechts)
    val beinLinks = "M 40 120 C 35 135 35 155 40 170 C 45 155 45 135 40 120 Z"
    val beinRechts = "M 60 120 C 65 135 65 155 60 170 C 55 155 55 135 60 120 Z"
    
    // WADEN - Gastrocnemius (links + rechts)
    val wadeLinks = "M 38 172 C 35 180 35 190 38 195 C 41 190 41 180 38 172 Z"
    val wadeRechts = "M 62 172 C 65 180 65 190 62 195 C 59 190 59 180 62 172 Z"
    
    // === SUB-GROUPS (14 zusätzliche Untergruppen) ===
    
    // UPPER-CHEST (oberer Brustteil)
    val upperChestLinks = "M 48 58 C 42 55 35 55 30 58 C 35 62 42 63 48 62 Z"
    val upperChestRechts = "M 52 58 C 58 55 65 55 70 58 C 65 62 58 63 52 62 Z"
    
    // FRONT-DELTOID (vorderer Deltoid)
    val frontDeltoidLinks = "M 22 52 C 18 50 15 53 16 58 C 18 63 22 63 25 60 Z"
    val frontDeltoidRechts = "M 78 52 C 82 50 85 53 84 58 C 82 63 78 63 75 60 Z"
    
    // INNER-QUAD (innerer Quadrizeps)
    val innerQuadLinks = "M 42 130 C 40 140 40 155 42 165 C 44 155 44 140 42 130 Z"
    val innerQuadRechts = "M 58 130 C 60 140 60 155 58 165 C 56 155 56 140 58 130 Z"
    
    // OUTER-QUAD (äußerer Quadrizeps)
    val outerQuadLinks = "M 38 130 C 35 140 35 155 38 165 C 41 155 41 140 38 130 Z"
    val outerQuadRechts = "M 62 130 C 65 140 65 155 62 165 C 59 155 59 140 62 130 Z"
    
    // TRAPEZIUS (Rücken)
    val trapezius = "M 40 50 C 45 48 55 48 60 50 C 55 55 45 55 40 50 Z"
    
    // LATISSIMUS (Rücken)
    val latLinks = "M 35 65 C 30 75 30 90 35 100 C 40 90 40 75 35 65 Z"
    val latRechts = "M 65 65 C 70 75 70 90 65 100 C 60 90 60 75 65 65 Z"
    
    // GLUTEUS (Rücken)
    val gluteLinks = "M 42 118 C 38 122 38 128 42 130 C 46 128 46 122 42 118 Z"
    val gluteRechts = "M 58 118 C 62 122 62 128 58 130 C 54 128 54 122 58 118 Z"
    
    // HAMSTRINGS (Rücken)
    val hamLinks = "M 40 135 C 38 145 38 160 40 170 C 42 160 42 145 40 135 Z"
    val hamRechts = "M 60 135 C 62 145 62 160 60 170 C 58 160 58 145 60 135 Z"
    
    // SOLEUS (Wade, unterer Teil)
    val soleusLinks = "M 38 185 C 36 190 36 195 38 198 C 40 195 40 190 38 185 Z"
    val soleusRechts = "M 62 185 C 64 190 64 195 62 198 C 60 195 60 190 62 185 Z"
}


@Composable
fun BodyCanvas(
    muscleStats: Map<MuscleGroup, Int>,
    isBackView: Boolean = false,
    selectedMuscleGroup: MuscleGroup? = null,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2

        val headH = h * 0.12f
        val headW = h * 0.085f
        val headCY = h * 0.08f
        val neckTopY = h * 0.135f
        val neckBottomY = h * 0.18f
        val neckW = h * 0.045f
        val shoulderY = h * 0.18f
        val shoulderW = h * 0.31f
        val chestY = h * 0.20f
        val chestW = h * 0.23f
        val waistY = h * 0.43f
        val waistW = h * 0.15f
        val hipY = h * 0.49f
        val hipW = h * 0.21f
        val kneeY = h * 0.72f
        val ankleY = h * 0.94f

        val bodyColor = Color(0xFF1B2540)
        val outlineColor = Color(0xFF8A96B8)
        val outlineWidth = 1.2.dp.toPx()
        val detailColor = outlineColor.copy(alpha = 0.35f)

        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 18f
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }

        fun drawCount(text: String, x: Float, y: Float) {
            drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
        }

        fun getIntensityColor(count: Int): Color = when {
            count <= 0 -> Color.Transparent
            count == 1 -> Color(0xFF3B82F6)
            count == 2 -> Color(0xFF10B981)
            count == 3 -> Color(0xFFF59E0B)
            count == 4 -> Color(0xFFF97316)
            else -> Color(0xFFEF4444)
        }

        fun getMuscleAlpha(count: Int): Float = when {
            count <= 0 -> 0f
            count == 1 -> 0.6f
            count == 2 -> 0.75f
            count == 3 -> 0.85f
            count == 4 -> 0.95f
            else -> 1.0f
        }

        if (isBackView) {
            drawUltrarealisticBackView(
                cx, w, h, headW, headH, headCY, neckTopY, neckBottomY, neckW,
                shoulderY, shoulderW, chestY, chestW, waistY, waistW, hipY, hipW, kneeY, ankleY,
                bodyColor, outlineColor, outlineWidth, detailColor, muscleStats, selectedMuscleGroup,
                ::getIntensityColor, ::getMuscleAlpha, ::drawCount, pulseAlpha
            )
        } else {
            drawUltrarealisticFrontView(
                cx, w, h, headW, headH, headCY, neckTopY, neckBottomY, neckW,
                shoulderY, shoulderW, chestY, chestW, waistY, waistW, hipY, hipW, kneeY, ankleY,
                bodyColor, outlineColor, outlineWidth, detailColor, muscleStats, selectedMuscleGroup,
                ::getIntensityColor, ::getMuscleAlpha, ::drawCount, pulseAlpha
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawReferenceMusclePath(
    path: androidx.compose.ui.graphics.Path,
    group: MuscleGroup,
    count: Int,
    selectedMuscleGroup: MuscleGroup?,
    pulseAlpha: Float,
    getIntensityColor: (Int) -> Color,
    getMuscleAlpha: (Int) -> Float,
    outlineColor: Color,
    outlineWidth: Float,
    alphaScale: Float = 1f
) {
    val selected = selectedMuscleGroup == group
    val baseColor = if (count > 0) getIntensityColor(count) else outlineColor
    val alpha = if (selected) pulseAlpha else if (count > 0) getMuscleAlpha(count) * alphaScale else 0f
    if (alpha > 0) drawPath(path, baseColor.copy(alpha = alpha))
    drawPath(
        path,
        outlineColor.copy(alpha = if (selected) 1f else if (count > 0) 0.65f else 0.30f),
        style = androidx.compose.ui.graphics.drawscope.Stroke(
            width = if (selected) outlineWidth * 2 else outlineWidth
        )
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawReferenceMuscleOval(
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    group: MuscleGroup,
    count: Int,
    selectedMuscleGroup: MuscleGroup?,
    pulseAlpha: Float,
    getIntensityColor: (Int) -> Color,
    getMuscleAlpha: (Int) -> Float,
    outlineColor: Color,
    outlineWidth: Float,
    alphaScale: Float = 1f
) {
    val selected = selectedMuscleGroup == group
    val baseColor = if (count > 0) getIntensityColor(count) else outlineColor
    val alpha = if (selected) pulseAlpha else if (count > 0) getMuscleAlpha(count) * alphaScale else 0f
    val topLeft = androidx.compose.ui.geometry.Offset(centerX - width / 2, centerY - height / 2)
    val ovalSize = androidx.compose.ui.geometry.Size(width, height)
    if (alpha > 0) drawOval(baseColor.copy(alpha = alpha), topLeft = topLeft, size = ovalSize)
    drawOval(
        outlineColor.copy(alpha = if (selected) 1f else if (count > 0) 0.65f else 0.30f),
        topLeft = topLeft,
        size = ovalSize,
        style = androidx.compose.ui.graphics.drawscope.Stroke(
            width = if (selected) outlineWidth * 2 else outlineWidth
        )
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawReferenceMuscleRoundRect(
    centerX: Float,
    topY: Float,
    width: Float,
    height: Float,
    cornerRadius: Float,
    group: MuscleGroup,
    count: Int,
    selectedMuscleGroup: MuscleGroup?,
    pulseAlpha: Float,
    getIntensityColor: (Int) -> Color,
    getMuscleAlpha: (Int) -> Float,
    outlineColor: Color,
    outlineWidth: Float,
    alphaScale: Float = 1f
) {
    val selected = selectedMuscleGroup == group
    val baseColor = if (count > 0) getIntensityColor(count) else outlineColor
    val alpha = if (selected) pulseAlpha else if (count > 0) getMuscleAlpha(count) * alphaScale else 0f
    val topLeft = androidx.compose.ui.geometry.Offset(centerX - width / 2, topY)
    val rectSize = androidx.compose.ui.geometry.Size(width, height)
    val radius = androidx.compose.ui.geometry.CornerRadius(cornerRadius)
    if (alpha > 0) drawRoundRect(baseColor.copy(alpha = alpha), topLeft = topLeft, size = rectSize, cornerRadius = radius)
    drawRoundRect(
        outlineColor.copy(alpha = if (selected) 1f else if (count > 0) 0.65f else 0.30f),
        topLeft = topLeft,
        size = rectSize,
        cornerRadius = radius,
        style = androidx.compose.ui.graphics.drawscope.Stroke(
            width = if (selected) outlineWidth * 2 else outlineWidth
        )
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawReferenceHand(
    centerX: Float,
    topY: Float,
    handW: Float,
    handH: Float,
    side: Int,
    bodyColor: Color,
    outlineColor: Color,
    outlineWidth: Float
) {
    val palmH = handH * 0.55f
    val palmTL = androidx.compose.ui.geometry.Offset(centerX - handW / 2, topY)
    val palmSize = androidx.compose.ui.geometry.Size(handW, palmH)
    drawOval(bodyColor, topLeft = palmTL, size = palmSize)
    drawOval(
        outlineColor,
        topLeft = palmTL,
        size = palmSize,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth)
    )

    val fingerW = handW * 0.19f
    val fingerH = handH * 0.55f
    val fingerY = topY + palmH * 0.75f
    for (i in 0..3) {
        val fingerX = centerX - handW * 0.40f + i * fingerW * 1.08f
        val fingerTL = androidx.compose.ui.geometry.Offset(fingerX, fingerY)
        val fingerSize = androidx.compose.ui.geometry.Size(fingerW, fingerH)
        val radius = androidx.compose.ui.geometry.CornerRadius(fingerW * 0.48f)
        drawRoundRect(bodyColor, topLeft = fingerTL, size = fingerSize, cornerRadius = radius)
        drawRoundRect(
            outlineColor,
            topLeft = fingerTL,
            size = fingerSize,
            cornerRadius = radius,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth)
        )
    }

    val thumbW = handW * 0.28f
    val thumbH = handH * 0.42f
    val thumbX = if (side < 0) centerX - handW * 0.62f else centerX + handW * 0.34f
    val thumbTL = androidx.compose.ui.geometry.Offset(thumbX, topY + handH * 0.18f)
    val thumbSize = androidx.compose.ui.geometry.Size(thumbW, thumbH)
    val thumbRadius = androidx.compose.ui.geometry.CornerRadius(thumbW * 0.48f)
    drawRoundRect(bodyColor, topLeft = thumbTL, size = thumbSize, cornerRadius = thumbRadius)
    drawRoundRect(
        outlineColor,
        topLeft = thumbTL,
        size = thumbSize,
        cornerRadius = thumbRadius,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawReferenceBodyBase(
    cx: Float,
    h: Float,
    headW: Float,
    headH: Float,
    headCY: Float,
    neckTopY: Float,
    neckBottomY: Float,
    neckW: Float,
    shoulderY: Float,
    shoulderW: Float,
    chestY: Float,
    chestW: Float,
    waistY: Float,
    waistW: Float,
    hipY: Float,
    hipW: Float,
    kneeY: Float,
    ankleY: Float,
    bodyColor: Color,
    outlineColor: Color,
    outlineWidth: Float
) {
    val armW = h * 0.045f
    val armLen = h * 0.40f
    val armTopY = shoulderY + h * 0.005f
    val armAngle = 0.16f
    val legTopY = hipY + h * 0.02f
    val legLen = ankleY - legTopY

    fun drawLimb(start: androidx.compose.ui.geometry.Offset, end: androidx.compose.ui.geometry.Offset, width: Float) {
        drawLine(
            outlineColor,
            start,
            end,
            strokeWidth = width + outlineWidth * 2,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        drawLine(
            bodyColor,
            start,
            end,
            strokeWidth = width,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }

    val leftHipX = cx - hipW * 0.28f
    val rightHipX = cx + hipW * 0.28f
    val leftKneeX = leftHipX - legLen * 0.025f
    val rightKneeX = rightHipX + legLen * 0.025f
    val leftAnkleX = leftHipX - legLen * 0.05f
    val rightAnkleX = rightHipX + legLen * 0.05f

    drawLimb(
        androidx.compose.ui.geometry.Offset(leftHipX, legTopY),
        androidx.compose.ui.geometry.Offset(leftKneeX, kneeY),
        hipW * 0.30f
    )
    drawLimb(
        androidx.compose.ui.geometry.Offset(rightHipX, legTopY),
        androidx.compose.ui.geometry.Offset(rightKneeX, kneeY),
        hipW * 0.30f
    )
    drawLimb(
        androidx.compose.ui.geometry.Offset(leftKneeX, kneeY),
        androidx.compose.ui.geometry.Offset(leftAnkleX, ankleY),
        hipW * 0.20f
    )
    drawLimb(
        androidx.compose.ui.geometry.Offset(rightKneeX, kneeY),
        androidx.compose.ui.geometry.Offset(rightAnkleX, ankleY),
        hipW * 0.20f
    )

    val footW = hipW * 0.22f
    val footH = h * 0.035f
    for (ankleX in listOf(leftAnkleX, rightAnkleX)) {
        val footTL = androidx.compose.ui.geometry.Offset(ankleX - footW / 2, ankleY)
        val footSize = androidx.compose.ui.geometry.Size(footW, footH)
        val radius = androidx.compose.ui.geometry.CornerRadius(footH * 0.45f)
        drawRoundRect(bodyColor, topLeft = footTL, size = footSize, cornerRadius = radius)
        drawRoundRect(
            outlineColor,
            topLeft = footTL,
            size = footSize,
            cornerRadius = radius,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth)
        )
    }

    val leftShoulderX = cx - shoulderW / 2
    val rightShoulderX = cx + shoulderW / 2
    val leftElbowX = leftShoulderX - armLen * armAngle * 0.35f
    val rightElbowX = rightShoulderX + armLen * armAngle * 0.35f
    val leftHandX = leftShoulderX - armLen * armAngle
    val rightHandX = rightShoulderX + armLen * armAngle
    val leftHandY = armTopY + armLen

    drawLimb(
        androidx.compose.ui.geometry.Offset(leftShoulderX, armTopY),
        androidx.compose.ui.geometry.Offset(leftElbowX, armTopY + armLen * 0.48f),
        armW
    )
    drawLimb(
        androidx.compose.ui.geometry.Offset(leftElbowX, armTopY + armLen * 0.48f),
        androidx.compose.ui.geometry.Offset(leftHandX, leftHandY),
        armW * 0.82f
    )
    drawLimb(
        androidx.compose.ui.geometry.Offset(rightShoulderX, armTopY),
        androidx.compose.ui.geometry.Offset(rightElbowX, armTopY + armLen * 0.48f),
        armW
    )
    drawLimb(
        androidx.compose.ui.geometry.Offset(rightElbowX, armTopY + armLen * 0.48f),
        androidx.compose.ui.geometry.Offset(rightHandX, leftHandY),
        armW * 0.82f
    )

    drawReferenceHand(leftHandX, leftHandY, armW * 1.35f, h * 0.065f, -1, bodyColor, outlineColor, outlineWidth)
    drawReferenceHand(rightHandX, leftHandY, armW * 1.35f, h * 0.065f, 1, bodyColor, outlineColor, outlineWidth)

    val torso = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx - shoulderW / 2, shoulderY)
        cubicTo(
            cx - shoulderW * 0.48f, shoulderY + h * 0.04f,
            cx - chestW * 0.55f, chestY + h * 0.02f,
            cx - chestW / 2, chestY + h * 0.06f
        )
        cubicTo(
            cx - chestW * 0.48f, chestY + h * 0.12f,
            cx - waistW * 0.65f, waistY - h * 0.04f,
            cx - waistW / 2, waistY
        )
        cubicTo(
            cx - waistW * 0.55f, waistY + h * 0.03f,
            cx - hipW * 0.55f, hipY - h * 0.01f,
            cx - hipW / 2, hipY
        )
        cubicTo(
            cx - hipW * 0.25f, hipY + h * 0.035f,
            cx + hipW * 0.25f, hipY + h * 0.035f,
            cx + hipW / 2, hipY
        )
        cubicTo(
            cx + hipW * 0.55f, hipY - h * 0.01f,
            cx + waistW * 0.55f, waistY + h * 0.03f,
            cx + waistW / 2, waistY
        )
        cubicTo(
            cx + waistW * 0.65f, waistY - h * 0.04f,
            cx + chestW * 0.48f, chestY + h * 0.12f,
            cx + chestW / 2, chestY + h * 0.06f
        )
        cubicTo(
            cx + chestW * 0.55f, chestY + h * 0.02f,
            cx + shoulderW * 0.48f, shoulderY + h * 0.04f,
            cx + shoulderW / 2, shoulderY
        )
        cubicTo(
            cx + shoulderW * 0.35f, shoulderY - h * 0.015f,
            cx - shoulderW * 0.35f, shoulderY - h * 0.015f,
            cx - shoulderW / 2, shoulderY
        )
        close()
    }
    drawPath(torso, bodyColor)
    drawPath(
        torso,
        outlineColor,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth)
    )

    val neck = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx - neckW * 0.40f, neckTopY)
        lineTo(cx + neckW * 0.40f, neckTopY)
        lineTo(cx + neckW * 0.55f, neckBottomY)
        lineTo(cx - neckW * 0.55f, neckBottomY)
        close()
    }
    drawPath(neck, bodyColor)
    drawPath(
        neck,
        outlineColor,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth)
    )

    val headTL = androidx.compose.ui.geometry.Offset(cx - headW / 2, headCY - headH / 2)
    val headSize = androidx.compose.ui.geometry.Size(headW, headH)
    drawOval(bodyColor, topLeft = headTL, size = headSize)
    drawOval(
        outlineColor,
        topLeft = headTL,
        size = headSize,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = outlineWidth)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawUltrarealisticFrontView(
    cx: Float, w: Float, h: Float,
    headW: Float, headH: Float, headCY: Float,
    neckTopY: Float, neckBottomY: Float, neckW: Float,
    shoulderY: Float, shoulderW: Float, chestY: Float, chestW: Float,
    waistY: Float, waistW: Float, hipY: Float, hipW: Float,
    kneeY: Float, ankleY: Float,
    bodyColor: Color, outlineColor: Color, outlineWidth: Float, detailColor: Color,
    muscleStats: Map<MuscleGroup, Int>, selectedMuscleGroup: MuscleGroup?,
    getIntensityColor: (Int) -> Color, getMuscleAlpha: (Int) -> Float,
    drawCount: (String, Float, Float) -> Unit, pulseAlpha: Float
) {
    drawReferenceBodyBase(
        cx, h, headW, headH, headCY, neckTopY, neckBottomY, neckW,
        shoulderY, shoulderW, chestY, chestW, waistY, waistW, hipY, hipW, kneeY, ankleY,
        bodyColor, outlineColor, outlineWidth
    )

    val armW = h * 0.045f
    val armLen = h * 0.40f
    val armTopY = shoulderY + h * 0.005f
    val armAngle = 0.16f
    val legTopY = hipY + h * 0.02f
    val legLen = ankleY - legTopY
    val leftHipX = cx - hipW * 0.28f
    val rightHipX = cx + hipW * 0.28f
    val leftKneeX = leftHipX - legLen * 0.025f
    val rightKneeX = rightHipX + legLen * 0.025f
    val leftAnkleX = leftHipX - legLen * 0.05f
    val rightAnkleX = rightHipX + legLen * 0.05f

    val ruecken = muscleStats[MuscleGroup.RUECKEN] ?: 0
    val leftTrap = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx - neckW * 0.45f, neckBottomY)
        cubicTo(
            cx - shoulderW * 0.18f, shoulderY - h * 0.005f,
            cx - shoulderW * 0.32f, shoulderY + h * 0.005f,
            cx - shoulderW * 0.43f, shoulderY + h * 0.035f
        )
        cubicTo(
            cx - shoulderW * 0.30f, shoulderY + h * 0.055f,
            cx - neckW * 0.75f, neckBottomY + h * 0.025f,
            cx - neckW * 0.45f, neckBottomY
        )
        close()
    }
    val rightTrap = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx + neckW * 0.45f, neckBottomY)
        cubicTo(
            cx + shoulderW * 0.18f, shoulderY - h * 0.005f,
            cx + shoulderW * 0.32f, shoulderY + h * 0.005f,
            cx + shoulderW * 0.43f, shoulderY + h * 0.035f
        )
        cubicTo(
            cx + shoulderW * 0.30f, shoulderY + h * 0.055f,
            cx + neckW * 0.75f, neckBottomY + h * 0.025f,
            cx + neckW * 0.45f, neckBottomY
        )
        close()
    }
    drawReferenceMusclePath(leftTrap, MuscleGroup.RUECKEN, ruecken, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth, 0.85f)
    drawReferenceMusclePath(rightTrap, MuscleGroup.RUECKEN, ruecken, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth, 0.85f)
    if (ruecken > 0) drawCount(ruecken.toString(), cx, shoulderY + h * 0.012f)

    val brust = muscleStats[MuscleGroup.BRUST] ?: 0
    val pecW = chestW * 0.50f
    val pecH = h * 0.11f
    val pecY = chestY + h * 0.005f
    val innerGap = h * 0.006f
    val leftPec = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx - innerGap, pecY)
        cubicTo(
            cx - pecW * 0.35f, pecY - h * 0.006f,
            cx - pecW * 0.85f, pecY + h * 0.002f,
            cx - pecW, pecY + pecH * 0.25f
        )
        cubicTo(
            cx - pecW * 1.03f, pecY + pecH * 0.60f,
            cx - pecW * 0.80f, pecY + pecH * 0.92f,
            cx - pecW * 0.38f, pecY + pecH
        )
        cubicTo(
            cx - pecW * 0.18f, pecY + pecH * 1.02f,
            cx - innerGap, pecY + pecH * 0.82f,
            cx - innerGap, pecY
        )
        close()
    }
    val rightPec = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx + innerGap, pecY)
        cubicTo(
            cx + pecW * 0.35f, pecY - h * 0.006f,
            cx + pecW * 0.85f, pecY + h * 0.002f,
            cx + pecW, pecY + pecH * 0.25f
        )
        cubicTo(
            cx + pecW * 1.03f, pecY + pecH * 0.60f,
            cx + pecW * 0.80f, pecY + pecH * 0.92f,
            cx + pecW * 0.38f, pecY + pecH
        )
        cubicTo(
            cx + pecW * 0.18f, pecY + pecH * 1.02f,
            cx + innerGap, pecY + pecH * 0.82f,
            cx + innerGap, pecY
        )
        close()
    }
    drawReferenceMusclePath(leftPec, MuscleGroup.BRUST, brust, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    drawReferenceMusclePath(rightPec, MuscleGroup.BRUST, brust, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    if (brust > 0) drawCount(brust.toString(), cx, pecY + pecH * 0.45f)

    val bauch = muscleStats[MuscleGroup.BAUCH] ?: 0
    val absW = waistW * 0.27f
    val absGapX = h * 0.008f
    val absGapY = h * 0.005f
    val absH = h * 0.024f
    var absY = pecY + pecH + h * 0.012f
    for (row in 0..3) {
        val currentW = absW * (1f - row * 0.05f)
        val leftAbsX = cx - absGapX / 2 - currentW / 2
        val rightAbsX = cx + absGapX / 2 + currentW / 2
        drawReferenceMuscleRoundRect(leftAbsX, absY, currentW, absH, h * 0.006f, MuscleGroup.BAUCH, bauch, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
        drawReferenceMuscleRoundRect(rightAbsX, absY, currentW, absH, h * 0.006f, MuscleGroup.BAUCH, bauch, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
        absY += absH + absGapY
    }
    if (bauch > 0) drawCount(bauch.toString(), cx, absY + h * 0.006f)

    val schulter = muscleStats[MuscleGroup.SCHULTERN] ?: 0
    val deltoidW = h * 0.065f
    val deltoidH = h * 0.075f
    drawReferenceMuscleOval(cx - shoulderW * 0.47f, shoulderY + h * 0.025f, deltoidW, deltoidH, MuscleGroup.SCHULTERN, schulter, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    drawReferenceMuscleOval(cx + shoulderW * 0.47f, shoulderY + h * 0.025f, deltoidW, deltoidH, MuscleGroup.SCHULTERN, schulter, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    if (schulter > 0) drawCount(schulter.toString(), cx, shoulderY + h * 0.025f)

    val arme = muscleStats[MuscleGroup.ARME] ?: 0
    val leftUpperArmX = cx - shoulderW / 2 - armLen * armAngle * 0.18f
    val rightUpperArmX = cx + shoulderW / 2 + armLen * armAngle * 0.18f
    val leftForearmX = cx - shoulderW / 2 - armLen * armAngle * 0.60f
    val rightForearmX = cx + shoulderW / 2 + armLen * armAngle * 0.60f
    drawReferenceMuscleOval(leftUpperArmX, armTopY + armLen * 0.22f, armW * 0.85f, armLen * 0.30f, MuscleGroup.ARME, arme, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    drawReferenceMuscleOval(rightUpperArmX, armTopY + armLen * 0.22f, armW * 0.85f, armLen * 0.30f, MuscleGroup.ARME, arme, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    drawReferenceMuscleOval(leftForearmX, armTopY + armLen * 0.68f, armW * 0.65f, armLen * 0.25f, MuscleGroup.ARME, arme, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth, 0.80f)
    drawReferenceMuscleOval(rightForearmX, armTopY + armLen * 0.68f, armW * 0.65f, armLen * 0.25f, MuscleGroup.ARME, arme, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth, 0.80f)
    if (arme > 0) drawCount(arme.toString(), leftUpperArmX, armTopY + armLen * 0.22f)

    val beine = muscleStats[MuscleGroup.BEINE] ?: 0
    val leftQuadX = leftHipX + (leftKneeX - leftHipX) * 0.45f
    val rightQuadX = rightHipX + (rightKneeX - rightHipX) * 0.45f
    val quadY = legTopY + (kneeY - legTopY) * 0.45f
    val quadH = (kneeY - legTopY) * 0.70f
    drawReferenceMuscleOval(leftQuadX, quadY, hipW * 0.22f, quadH, MuscleGroup.BEINE, beine, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    drawReferenceMuscleOval(rightQuadX, quadY, hipW * 0.22f, quadH, MuscleGroup.BEINE, beine, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    if (beine > 0) drawCount(beine.toString(), cx, quadY)

    val waden = muscleStats[MuscleGroup.WAENDE] ?: 0
    val leftCalfX = leftKneeX + (leftAnkleX - leftKneeX) * 0.35f
    val rightCalfX = rightKneeX + (rightAnkleX - rightKneeX) * 0.35f
    val calfY = kneeY + (ankleY - kneeY) * 0.35f
    val calfH = (ankleY - kneeY) * 0.50f
    drawReferenceMuscleOval(leftCalfX, calfY, hipW * 0.16f, calfH, MuscleGroup.WAENDE, waden, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    drawReferenceMuscleOval(rightCalfX, calfY, hipW * 0.16f, calfH, MuscleGroup.WAENDE, waden, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    if (waden > 0) drawCount(waden.toString(), cx, calfY)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawUltrarealisticBackView(
    cx: Float, w: Float, h: Float,
    headW: Float, headH: Float, headCY: Float,
    neckTopY: Float, neckBottomY: Float, neckW: Float,
    shoulderY: Float, shoulderW: Float, chestY: Float, chestW: Float,
    waistY: Float, waistW: Float, hipY: Float, hipW: Float,
    kneeY: Float, ankleY: Float,
    bodyColor: Color, outlineColor: Color, outlineWidth: Float, detailColor: Color,
    muscleStats: Map<MuscleGroup, Int>, selectedMuscleGroup: MuscleGroup?,
    getIntensityColor: (Int) -> Color, getMuscleAlpha: (Int) -> Float,
    drawCount: (String, Float, Float) -> Unit, pulseAlpha: Float
) {
    drawReferenceBodyBase(
        cx, h, headW, headH, headCY, neckTopY, neckBottomY, neckW,
        shoulderY, shoulderW, chestY, chestW, waistY, waistW, hipY, hipW, kneeY, ankleY,
        bodyColor, outlineColor, outlineWidth
    )

    val armW = h * 0.045f
    val armLen = h * 0.40f
    val armTopY = shoulderY + h * 0.005f
    val armAngle = 0.16f
    val legTopY = hipY + h * 0.02f
    val legLen = ankleY - legTopY
    val leftHipX = cx - hipW * 0.28f
    val rightHipX = cx + hipW * 0.28f
    val leftKneeX = leftHipX - legLen * 0.025f
    val rightKneeX = rightHipX + legLen * 0.025f
    val leftAnkleX = leftHipX - legLen * 0.05f
    val rightAnkleX = rightHipX + legLen * 0.05f

    drawLine(
        detailColor,
        androidx.compose.ui.geometry.Offset(cx, neckBottomY),
        androidx.compose.ui.geometry.Offset(cx, hipY),
        strokeWidth = outlineWidth
    )

    val ruecken = muscleStats[MuscleGroup.RUECKEN] ?: 0
    val traps = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx - neckW * 0.55f, neckBottomY)
        cubicTo(
            cx - shoulderW * 0.20f, shoulderY - h * 0.005f,
            cx - shoulderW * 0.35f, shoulderY + h * 0.01f,
            cx - shoulderW * 0.42f, shoulderY + h * 0.04f
        )
        cubicTo(
            cx - chestW * 0.35f, chestY + h * 0.08f,
            cx - waistW * 0.35f, waistY - h * 0.02f,
            cx, waistY
        )
        cubicTo(
            cx + waistW * 0.35f, waistY - h * 0.02f,
            cx + chestW * 0.35f, chestY + h * 0.08f,
            cx + shoulderW * 0.42f, shoulderY + h * 0.04f
        )
        cubicTo(
            cx + shoulderW * 0.35f, shoulderY + h * 0.01f,
            cx + shoulderW * 0.20f, shoulderY - h * 0.005f,
            cx + neckW * 0.55f, neckBottomY
        )
        close()
    }
    drawReferenceMusclePath(traps, MuscleGroup.RUECKEN, ruecken, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth, 0.80f)

    val latH = waistY - chestY - h * 0.02f
    val leftLat = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx - shoulderW * 0.30f, chestY)
        cubicTo(
            cx - chestW * 0.60f, chestY + latH * 0.15f,
            cx - chestW * 0.55f, chestY + latH * 0.65f,
            cx - waistW * 0.35f, waistY - h * 0.02f
        )
        lineTo(cx - waistW * 0.15f, waistY)
        cubicTo(
            cx - chestW * 0.20f, chestY + latH * 0.65f,
            cx - chestW * 0.25f, chestY + latH * 0.25f,
            cx - shoulderW * 0.30f, chestY
        )
        close()
    }
    val rightLat = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx + shoulderW * 0.30f, chestY)
        cubicTo(
            cx + chestW * 0.60f, chestY + latH * 0.15f,
            cx + chestW * 0.55f, chestY + latH * 0.65f,
            cx + waistW * 0.35f, waistY - h * 0.02f
        )
        lineTo(cx + waistW * 0.15f, waistY)
        cubicTo(
            cx + chestW * 0.20f, chestY + latH * 0.65f,
            cx + chestW * 0.25f, chestY + latH * 0.25f,
            cx + shoulderW * 0.30f, chestY
        )
        close()
    }
    drawReferenceMusclePath(leftLat, MuscleGroup.RUECKEN, ruecken, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    drawReferenceMusclePath(rightLat, MuscleGroup.RUECKEN, ruecken, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    if (ruecken > 0) drawCount(ruecken.toString(), cx, chestY + h * 0.04f)

    val schulter = muscleStats[MuscleGroup.SCHULTERN] ?: 0
    val deltoidW = h * 0.065f
    val deltoidH = h * 0.075f
    drawReferenceMuscleOval(cx - shoulderW * 0.47f, shoulderY + h * 0.025f, deltoidW, deltoidH, MuscleGroup.SCHULTERN, schulter, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth, 0.85f)
    drawReferenceMuscleOval(cx + shoulderW * 0.47f, shoulderY + h * 0.025f, deltoidW, deltoidH, MuscleGroup.SCHULTERN, schulter, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth, 0.85f)
    if (schulter > 0) drawCount(schulter.toString(), cx, shoulderY + h * 0.025f)

    val arme = muscleStats[MuscleGroup.ARME] ?: 0
    val leftUpperArmX = cx - shoulderW / 2 - armLen * armAngle * 0.18f
    val rightUpperArmX = cx + shoulderW / 2 + armLen * armAngle * 0.18f
    val leftForearmX = cx - shoulderW / 2 - armLen * armAngle * 0.60f
    val rightForearmX = cx + shoulderW / 2 + armLen * armAngle * 0.60f
    drawReferenceMuscleOval(leftUpperArmX, armTopY + armLen * 0.22f, armW * 0.85f, armLen * 0.30f, MuscleGroup.ARME, arme, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth, 0.90f)
    drawReferenceMuscleOval(rightUpperArmX, armTopY + armLen * 0.22f, armW * 0.85f, armLen * 0.30f, MuscleGroup.ARME, arme, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth, 0.90f)
    drawReferenceMuscleOval(leftForearmX, armTopY + armLen * 0.68f, armW * 0.65f, armLen * 0.25f, MuscleGroup.ARME, arme, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth, 0.75f)
    drawReferenceMuscleOval(rightForearmX, armTopY + armLen * 0.68f, armW * 0.65f, armLen * 0.25f, MuscleGroup.ARME, arme, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth, 0.75f)
    if (arme > 0) drawCount(arme.toString(), leftUpperArmX, armTopY + armLen * 0.22f)

    val beine = muscleStats[MuscleGroup.BEINE] ?: 0
    drawReferenceMuscleOval(cx - hipW * 0.22f, hipY + h * 0.025f, hipW * 0.34f, h * 0.085f, MuscleGroup.BEINE, beine, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    drawReferenceMuscleOval(cx + hipW * 0.22f, hipY + h * 0.025f, hipW * 0.34f, h * 0.085f, MuscleGroup.BEINE, beine, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    val leftHamX = leftHipX + (leftKneeX - leftHipX) * 0.35f
    val rightHamX = rightHipX + (rightKneeX - rightHipX) * 0.35f
    val hamY = legTopY + (kneeY - legTopY) * 0.35f
    val hamH = (kneeY - legTopY) * 0.55f
    drawReferenceMuscleOval(leftHamX, hamY, hipW * 0.18f, hamH, MuscleGroup.BEINE, beine, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth, 0.75f)
    drawReferenceMuscleOval(rightHamX, hamY, hipW * 0.18f, hamH, MuscleGroup.BEINE, beine, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth, 0.75f)
    if (beine > 0) drawCount(beine.toString(), cx, hipY + h * 0.025f)

    val waden = muscleStats[MuscleGroup.WAENDE] ?: 0
    val leftCalfX = leftKneeX + (leftAnkleX - leftKneeX) * 0.35f
    val rightCalfX = rightKneeX + (rightAnkleX - rightKneeX) * 0.35f
    val calfY = kneeY + (ankleY - kneeY) * 0.35f
    val calfH = (ankleY - kneeY) * 0.50f
    drawReferenceMuscleOval(leftCalfX, calfY, hipW * 0.16f, calfH, MuscleGroup.WAENDE, waden, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    drawReferenceMuscleOval(rightCalfX, calfY, hipW * 0.16f, calfH, MuscleGroup.WAENDE, waden, selectedMuscleGroup, pulseAlpha, getIntensityColor, getMuscleAlpha, outlineColor, outlineWidth)
    if (waden > 0) drawCount(waden.toString(), cx, calfY)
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
                            val muscleGroup = selectedMuscleGroup
                            if (name.isNotBlank() && muscleGroup != null) {
                                val exercise = Exercise(
                                    id = "custom_${System.currentTimeMillis()}",
                                    name = name,
                                    muscleGroup = muscleGroup,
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

// === WORKOUT TIME HEATMAP (CALENDAR) ===
@Composable
fun WorkoutTimeHeatmap(viewModel: WorkoutViewModel) {
    val heatmapData = remember(viewModel.workoutHistory) {
        viewModel.getWorkoutTimeHeatmap()
    }
    val maxDuration = heatmapData.values.maxOrNull() ?: 1f
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Trainings-Zeit Heatmap",
                style = MaterialTheme.typography.titleMedium,
                color = OrangePrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            // Wochentage Header (So, Mo, Di, Mi, Do, Fr, Sa)
            val days = listOf("So", "Mo", "Di", "Mi", "Do", "Fr", "Sa")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                days.forEach { day ->
                    Text(
                        day,
                        fontSize = 10.sp,
                        color = DarkOnSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            
            // Heatmap Grid (7 Tage × 24 Stunden)
            // Wir zeigen nur Stunden 6-22 (typische Trainingszeiten)
            val hours = (6..22).toList()
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                hours.forEach { hour ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        days.indices.forEach { dayIdx ->
                            val duration = heatmapData[Pair(dayIdx, hour)] ?: 0f
                            val intensity = if (maxDuration > 0) duration / maxDuration else 0f
                            val bubbleSize = if (intensity * 20f < 4f) 4.dp else (intensity * 20).dp
                            val bubbleColor = when {
                                intensity <= 0f -> Color.Gray.copy(alpha = 0.1f)
                                intensity < 0.3f -> Color(0xFF3B82F6).copy(alpha = 0.4f)
                                intensity < 0.6f -> Color(0xFF10B981).copy(alpha = 0.6f)
                                intensity < 0.8f -> Color(0xFFF59E0B).copy(alpha = 0.8f)
                                else -> Color(0xFFEF4444).copy(alpha = 0.9f)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .background(bubbleColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (duration > 0) {
                                    Text(
                                        "${duration.toInt()}",
                                        fontSize = 8.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Legende
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Wenig", fontSize = 9.sp, color = DarkOnSurfaceVariant)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .padding(horizontal = 8.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF3B82F6),
                                    Color(0xFF10B981),
                                    Color(0xFFF59E0B),
                                    Color(0xFFEF4444)
                                )
                            ),
                            RoundedCornerShape(3.dp)
                        )
                )
                Text("Viel", fontSize = 9.sp, color = DarkOnSurfaceVariant)
            }
        }
    }
}
