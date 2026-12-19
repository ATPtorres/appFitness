package com.tapelog.app.ui.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.tapelog.app.core.TapeCard
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.domain.model.ExerciseCategory
import com.tapelog.app.domain.model.MuscleGroup
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.StatusChip
import com.tapelog.app.ui.common.TapeChip
import com.tapelog.app.ui.common.TapeTextField
import java.util.Locale

@Composable
fun WorkoutExercisesScreen(
    viewModel: WorkoutViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var showCreate by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<ExerciseEntity?>(null) }
    var archiveTarget by remember { mutableStateOf<ExerciseEntity?>(null) }
    var query by remember { mutableStateOf("") }
    var muscleFilter by remember { mutableStateOf<MuscleGroup?>(null) }
    var categoryFilter by remember { mutableStateOf<ExerciseCategory?>(null) }

    val exercises = state.exercises
    val availableMuscles = remember(exercises) {
        MuscleGroup.entries.filter { group -> exercises.any { it.muscleGroup == group } }
    }
    val filtered = remember(exercises, query, muscleFilter, categoryFilter) {
        val clean = query.trim().lowercase(Locale.ROOT)
        exercises.filter { exercise ->
            (muscleFilter == null || exercise.muscleGroup == muscleFilter) &&
                (categoryFilter == null || exercise.exerciseCategory == categoryFilter) &&
                (
                    clean.isEmpty() ||
                        exercise.name.lowercase(Locale.ROOT).contains(clean) ||
                        exercise.muscleGroup.displayName.lowercase(Locale.ROOT).contains(clean) ||
                        exercise.exerciseCategory.displayName.lowercase(Locale.ROOT).contains(clean) ||
                        exercise.secondaryMuscleGroups.any { it.displayName.lowercase(Locale.ROOT).contains(clean) } ||
                        exercise.description.lowercase(Locale.ROOT).contains(clean)
                    )
        }
    }

    ScreenScaffold(title = "Ejercicios", onBack = onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Catálogo", style = TapeType.SectionTitle, color = TapeText)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${exercises.size} ejercicio${if (exercises.size == 1) "" else "s"} · músculos, categoría y unidad",
                        style = TapeType.Caption,
                        color = TapeTextSecondary,
                    )
                }
                PrimaryButton(
                    text = "Crear",
                    onClick = { showCreate = true },
                    icon = Icons.Default.Add,
                )
            }
            Spacer(Modifier.height(12.dp))
            TapeTextField(
                label = "Buscar",
                value = query,
                onValueChange = { query = it },
                placeholder = "Nombre, músculo o categoría",
                leadingIcon = Icons.Default.Search,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            // Filtro por músculo principal.
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TapeChip(
                    label = "Todos",
                    selected = muscleFilter == null,
                    onClick = { muscleFilter = null },
                )
                availableMuscles.forEach { group ->
                    TapeChip(
                        label = group.displayName,
                        selected = muscleFilter == group,
                        onClick = { muscleFilter = if (muscleFilter == group) null else group },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            // Filtro por categoría GYM / BODYWEIGHT.
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TapeChip(
                    label = "Todas las categorías",
                    selected = categoryFilter == null,
                    onClick = { categoryFilter = null },
                )
                ExerciseCategory.entries.forEach { category ->
                    TapeChip(
                        label = if (category == ExerciseCategory.GYM) "Gimnasio" else "Peso corporal",
                        selected = categoryFilter == category,
                        onClick = { categoryFilter = if (categoryFilter == category) null else category },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "${filtered.size} de ${exercises.size} ejercicios" +
                    (muscleFilter?.let { " · ${it.displayName}" } ?: "") +
                    (categoryFilter?.let { " · ${if (it == ExerciseCategory.GYM) "Gimnasio" else "Peso corporal"}" } ?: ""),
                style = TapeType.Caption,
                color = TapeTextSecondary,
            )

            if (filtered.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.size(56.dp).clip(CircleShape).background(TapeCard),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = TapeTextSecondary, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        if (exercises.isEmpty()) "Todavía no tienes ejercicios." else "No hay ejercicios que coincidan.",
                        style = TapeType.Body,
                        color = TapeTextSecondary,
                    )
                    if (exercises.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = {
                            query = ""
                            muscleFilter = null
                            categoryFilter = null
                        }) { Text("Limpiar filtros", style = TapeType.Label) }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { exercise ->
                        ExerciseCatalogCard(
                            exercise = exercise,
                            onEdit = { editTarget = exercise },
                            onArchive = { archiveTarget = exercise },
                        )
                    }
                }
            }
        }
    }

    if (showCreate) {
        ExerciseEditorDialog(
            onDismiss = { showCreate = false },
            onSave = { name, muscle, secondary, unit, category, description ->
                viewModel.createExercise(name, muscle, secondary, preferredUnit = unit.name, category = category, description = description)
                showCreate = false
            },
        )
    }

    editTarget?.let { exercise ->
        ExerciseEditorDialog(
            existing = exercise,
            onDismiss = { editTarget = null },
            onSave = { name, muscle, secondary, unit, category, description ->
                viewModel.updateExercise(exercise, name, muscle, secondary, unit.name, category, description)
                editTarget = null
            },
        )
    }

    archiveTarget?.let { exercise ->
        ConfirmDeleteDialog(
            title = "¿Archivar «${exercise.name}»?",
            message = "Dejará de aparecer en el catálogo y en el selector de ejercicios. Tus sesiones guardadas no se modifican.",
            confirmLabel = "Archivar",
            onConfirm = {
                viewModel.archiveExercise(exercise)
                archiveTarget = null
            },
            onDismiss = { archiveTarget = null },
        )
    }

    state.error?.let { error ->
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            containerColor = TapeCard,
            shape = RoundedCornerShape(22.dp),
            title = { Text("No se pudo completar la acción", style = TapeType.SectionTitle, color = TapeText) },
            text = { Text(error, style = TapeType.Body, color = TapeTextSecondary) },
            confirmButton = {
                TextButton(onClick = viewModel::clearError) { Text("Entendido", style = TapeType.Label) }
            },
        )
    }
}

@Composable
private fun ExerciseCatalogCard(
    exercise: ExerciseEntity,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = TapeCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TapeOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(exercise.name, style = TapeType.CardTitle, color = TapeText)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusChip(
                    text = if (exercise.exerciseCategory == ExerciseCategory.GYM) "Gimnasio" else "Peso corporal",
                    color = if (exercise.exerciseCategory == ExerciseCategory.GYM) TapeYellow else TapeGreen,
                )
                StatusChip(text = exercise.unit.label, color = TapeTextSecondary)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(TapeYellow))
                Spacer(Modifier.size(7.dp))
                Text("Principal", style = TapeType.Caption, color = TapeTextSecondary)
                Spacer(Modifier.size(6.dp))
                Text(exercise.muscleGroup.displayName, style = TapeType.BodyStrong, color = TapeText)
            }
            val secondary = exercise.secondaryMuscleGroups
            if (secondary.isNotEmpty()) {
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier
                            .padding(top = 5.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(TapeTextSecondary.copy(alpha = 0.6f)),
                    )
                    Spacer(Modifier.size(7.dp))
                    Text("Secundarios", style = TapeType.Caption, color = TapeTextSecondary)
                    Spacer(Modifier.size(6.dp))
                    Text(
                        secondary.joinToString { it.displayName },
                        style = TapeType.Body,
                        color = TapeTextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (exercise.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                ExerciseDescriptionBlock(description = exercise.description)
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onArchive, colors = ButtonDefaults.textButtonColors(contentColor = TapeRed)) {
                    Text("Archivar", style = TapeType.Label)
                }
                TextButton(onClick = onEdit) {
                    Text("Editar", style = TapeType.Label)
                }
            }
        }
    }
}
