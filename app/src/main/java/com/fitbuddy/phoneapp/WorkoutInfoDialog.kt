package com.fitbuddy.phoneapp

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

@Composable
fun WorkoutInfoDialog(workout: Workout, onWorkoutUpdated: (Workout) -> Unit, onDismissRequest: () -> Unit) {
    var isEditing by remember { mutableStateOf(false) }
    var editableTitle by remember { mutableStateOf(workout.title) }
    var editableDescription by remember { mutableStateOf(workout.description) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isEditing) "Editing workout" else workout.title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                if (!isEditing) {
                    IconButton(onClick = { isEditing = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }
                }
            }
        },
        text = {
            Column(modifier = Modifier.animateContentSize()) {
                if (isEditing) {
                    OutlinedTextField(
                        value = editableTitle,
                        onValueChange = { editableTitle = it },
                        label = { Text("Title") },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editableDescription,
                        onValueChange = { editableDescription = it },
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(workout.description, style = MaterialTheme.typography.bodyLarge)
                    Spacer(modifier = Modifier.height(16.dp))

                    val groupedExercises = workout.exercises.groupBy { it.exercise_title }
                    Text(if(workout.exercises.isNotEmpty()) "Exercises:" else "No exercises found", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    groupedExercises.forEach { (title, sets) ->
                        Text(text = title, style = MaterialTheme.typography.bodyLarge)
                        Column(modifier = Modifier.padding(start = 8.dp)) {
                            sets.forEachIndexed { index, set ->
                                Text(
                                    text = "Set ${index + 1}: ${set.reps} reps, ${set.breakTime}s break",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                if (isEditing) {
                    Button(
                        onClick = {
                            scope.launch {
                                val updatedWorkout = workout.copy(title = editableTitle, description = editableDescription)
                                try {
                                    supabase.from("training_plans").update(mapOf(
                                        "title" to updatedWorkout.title,
                                        "description" to updatedWorkout.description
                                    )) { filter { eq("id", updatedWorkout.id) } }
                                    onWorkoutUpdated(updatedWorkout)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                                isEditing = false
                            }
                        }
                    ) {
                        Text("Save")
                    }
                } else {
                    TextButton(onClick = onDismissRequest) {
                        Text("Close")
                    }
                }
            }
        },
        dismissButton = {
            if (isEditing) {
                TextButton(onClick = { isEditing = false }) {
                    Text("Cancel")
                }
            }
        }
    )
}
