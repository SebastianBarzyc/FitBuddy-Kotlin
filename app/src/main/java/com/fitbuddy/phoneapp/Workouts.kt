package com.fitbuddy.phoneapp

import android.util.Log
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data class Workout(
    val id: Int,
    var title: String,
    var description: String,
    val user_id: String,
    var exercises: List<ExerciseWorkout> = emptyList()
)

@Serializable
data class ExerciseWorkout(
    val exercise_id: Int,
    val exercise_title: String,
    val order: Int,
    val reps: Int,
    val breakTime: Int
)

@Composable
fun Workouts() {
    var workouts by remember { mutableStateOf<List<Workout>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showDialog by remember { mutableStateOf(false) }
    var selectedWorkout by remember { mutableStateOf<Workout?>(null) }

    LaunchedEffect(Unit) {
        isLoading = true
        errorMessage = null
        withContext(Dispatchers.IO) {
            try {
                val initialWorkouts = supabase.from("training_plans").select {
                    filter {
                        eq("user_id", "ddfa087e-81cb-4474-bf9f-acb72786f92c")
                    }
                }.decodeList<Workout>()

                val updatedWorkouts = initialWorkouts.map { workout ->
                    try {
                        val exercises = supabase.from("plan_exercises")
                            .select(columns = Columns.raw("exercise_id,exercise_title,order,reps,breakTime")) {
                                filter { eq("plan_id", workout.id) }
                                order("order", Order.ASCENDING)
                            }.decodeList<ExerciseWorkout>()
                        
                        workout.copy(exercises = exercises)
                    } catch (e: Exception) {
                        Log.e("Workouts", "Failed to fetch exercises for plan ${workout.id}: ${e.message}")
                        workout
                    }
                }
                workouts = updatedWorkouts
            } catch (e: Exception) {
                Log.e("Workouts", "Failed to fetch training plans: ${e.message}")
                errorMessage = "Error: ${e.localizedMessage}"
            }
        }
        isLoading = false
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when {
            isLoading -> CircularProgressIndicator()
            errorMessage != null -> Text(text = errorMessage!!, color = MaterialTheme.colorScheme.error)
            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 8.dp)
                    ) {
                        items(workouts, key = { it.id }) { workout ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp, horizontal = 8.dp)
                                    .clickable {
                                        selectedWorkout = workout
                                        showDialog = true },
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .padding(16.dp)
                                        .animateContentSize()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text =  workout.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (showDialog) {
                    selectedWorkout?.let {
                        WorkoutInfoDialog(
                            workout = it,
                            onDismissRequest = { showDialog = false },
                            onWorkoutUpdated = { updatedWorkout ->
                                workouts = workouts.map { if (it.id == updatedWorkout.id) updatedWorkout else it }
                                showDialog = false
                            }
                        )
                    }
                }
            }
        }
    }
}