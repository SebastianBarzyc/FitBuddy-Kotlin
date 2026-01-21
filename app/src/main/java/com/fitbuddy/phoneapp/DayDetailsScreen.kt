package com.fitbuddy.phoneapp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data class SessionExercise(
    val session_id: Int,
    val exercise_id: Int,
    val exercise_title: String,
    val reps: Int,
    val weight: Double,
    val breakTime: Int,
    val order: Int,
)

@Composable
fun DayDetailsScreen(session_id: Int, onDismissRequest: () -> Unit, publicData: PublicData = viewModel()) {
    var sessionExercises by remember { mutableStateOf<List<SessionExercise>>(listOf()) }
    var isLoading by remember { mutableStateOf(true) }

    val allSessions by publicData.sessions.collectAsState()

    val currentSession = remember(allSessions, session_id) {
        allSessions.find { it.session_id == session_id }
    }

    LaunchedEffect(session_id) {
        isLoading = true
        withContext(Dispatchers.IO) {
            try {
                sessionExercises = supabase.from("session_exercises").select {
                    filter {
                        eq("session_id", session_id)
                    }
                    order("order", io.github.jan.supabase.postgrest.query.Order.ASCENDING)
                }.decodeList<SessionExercise>()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(currentSession?.title ?: "Workout Details") },
        text = {
            Column {
                if (isLoading) {
                    Text("Loading...")
                } else if (sessionExercises.isEmpty()) {
                    Text("No exercises found for this session.")
                } else {
                    Text("Date: ${currentSession?.date ?: ""}")
                    Text("Description: ${currentSession?.description ?: ""}")
                    Spacer(modifier = Modifier.height(16.dp))

                    val groupedExercises = sessionExercises.groupBy { it.exercise_title }

                    groupedExercises.forEach { (title, sets) ->
                        ExerciseItem(title = title, sets = sets)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Close")
            }
        }
    )
}

@Composable
fun ExerciseItem(title: String, sets: List<SessionExercise>) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Column(modifier = Modifier.padding(start = 8.dp)) {
            sets.sortedBy { it.order }.forEachIndexed { index, set ->
                SetItem(set = set, setNumber = index + 1)
            }
        }
    }
}

@Composable
fun SetItem(set: SessionExercise, setNumber: Int) {
    Text(
        text = "Set $setNumber: ${set.reps} reps, ${set.weight}kg, ${set.breakTime}s break",
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(vertical = 2.dp)
    )
}
