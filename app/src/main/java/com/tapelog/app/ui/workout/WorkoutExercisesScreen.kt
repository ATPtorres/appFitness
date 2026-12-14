package com.tapelog.app.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard

@Composable
fun WorkoutExercisesScreen(
    viewModel: WorkoutViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var showCreate by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<ExerciseEntity?>(null) }

    ScreenScaffold(title = "Ejercicios", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Catálogo") {
                    Text("Crea ejercicios con músculo principal, secundarios y categoría (Gimnasio o Calistenia). La unidad se guarda por ejercicio.", color = TapeTextMuted, fontSize = 12.sp)
                    OutlinedButton(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        Text("Crear ejercicio")
                    }
                }
            }
            if (state.exercises.isEmpty()) {
                item { Text("Todavía no tienes ejercicios.", color = TapeTextMuted, modifier = Modifier.padding(horizontal = 4.dp)) }
            } else {
                items(state.exercises, key = { it.id }) { exercise ->
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(exercise.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                val secondary = exercise.secondaryMuscleGroups.joinToString { it.displayName }
                                Text(
                                    buildString {
                                        append(exercise.muscleGroup.displayName)
                                        if (secondary.isNotBlank()) append(" · Sec: $secondary")
                                        append(" · ${exercise.unit.label}")
                                        append(" · ${exercise.exerciseCategory.displayName}")
                                    },
                                    color = TapeTextMuted,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            TextButton(onClick = { editTarget = exercise }) { Text("Editar") }
                            TextButton(onClick = { viewModel.archiveExercise(exercise) }) { Text("Archivar") }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        ExerciseEditorDialog(
            onDismiss = { showCreate = false },
            onSave = { name, muscle, secondary, unit, category ->
                viewModel.createExercise(name, muscle, secondary, preferredUnit = unit.name, category = category)
                showCreate = false
            },
        )
    }

    editTarget?.let { exercise ->
        ExerciseEditorDialog(
            existing = exercise,
            onDismiss = { editTarget = null },
            onSave = { name, muscle, secondary, unit, category ->
                viewModel.updateExercise(exercise, name, muscle, secondary, unit.name, category)
                editTarget = null
            },
        )
    }

    state.error?.let { error ->
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            title = { Text("No se pudo completar la acción") },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = viewModel::clearError) { Text("Entendido") } },
        )
    }
}
