package com.fitbuddy.phoneapp

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data class Exercise(
    val id: Int,
    var title: String,
    var description: String,
    val user_id: String
)

@Composable
fun Exercises() {
    var exercises by remember { mutableStateOf<List<Exercise>>(listOf()) }
    var showDefault by remember { mutableStateOf(true) }

    LaunchedEffect(showDefault) {
        withContext(Dispatchers.IO) {
            try {
                exercises = supabase.from("exercises").select {
                    if (showDefault) {
                        filter {
                            isIn("user_id", listOf("5d3ab3e6-e980-4df6-af92-e0063728a5fc", "ddfa087e-81cb-4474-bf9f-acb72786f92c"))
                        }
                    } else {
                        filter {
                            eq("user_id", "ddfa087e-81cb-4474-bf9f-acb72786f92c")
                        }
                    }
                }.decodeList<Exercise>()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Default exercises")
            Switch(
                checked = showDefault,
                onCheckedChange = { showDefault = it }
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp)
        ) {
            items(
                exercises,
                key = { exercise -> exercise.id },
            ) { exercise ->
                ExerciseItem(exercise = exercise) { updatedExercise ->
                    exercises = exercises.map {
                        if (it.id == updatedExercise.id) updatedExercise else it
                    }
                }
            }
        }
    }
}

@Composable
fun ExerciseItem(exercise: Exercise, onExerciseUpdated: (Exercise) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }

    var editableTitle by remember { mutableStateOf(exercise.title) }
    var editableDescription by remember { mutableStateOf(exercise.description) }

    val scope = rememberCoroutineScope()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 8.dp)
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if(isEditing) "Editing Exercise" else exercise.title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = !isEditing) { expanded = !expanded }
                )
                if (!isEditing && exercise.user_id != "5d3ab3e6-e980-4df6-af92-e0063728a5fc") {
                    IconButton(onClick = { isEditing = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }
                }
            }

            if (isEditing) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = editableTitle,
                    onValueChange = { editableTitle = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = editableDescription,
                    onValueChange = { editableDescription = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                val updatedExercise = exercise.copy(title = editableTitle, description = editableDescription)
                                try {
                                    supabase.from("exercises").update(mapOf(
                                        "title" to updatedExercise.title,
                                        "description" to updatedExercise.description
                                    )) { 
                                        filter { 
                                            eq("id", updatedExercise.id.toString())
                                        }
                                    }
                                    onExerciseUpdated(updatedExercise)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                                isEditing = false
                            }
                        }
                    ) {
                        Text("Save")
                    }
                }
            } else {
                if (expanded) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = exercise.description, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
